package com.cotra.trip;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import javax.sql.DataSource;

import org.springframework.stereotype.Repository;

import com.cotra.trip.dto.TripVisitResponse;

@Repository
public class TripVisitDao {
    private static final String SELECT_VISIT = """
            SELECT tl.visit_id, tl.trip_id, tl.location_id, l.name AS location_name,
                   r.region_id, r.name AS region_name,
                   p.region_id AS parent_region_id, p.name AS parent_region_name,
                   tl.visited_at
            FROM trip_locations tl
            JOIN locations l ON l.location_id = tl.location_id
            JOIN regions r ON r.region_id = l.region_id
            LEFT JOIN regions p ON p.region_id = r.parent_id
            """;

    private final DataSource dataSource;

    public TripVisitDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public List<TripVisitResponse> listByTripId(long tripId, long currentUserId) throws SQLException {
        String sql = SELECT_VISIT + """
                JOIN trip_members tm ON tm.trip_id = tl.trip_id
                WHERE tl.trip_id = ? AND tm.user_id = ?
                ORDER BY tl.visited_at ASC, tl.visit_id ASC
                """;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, tripId);
            statement.setLong(2, currentUserId);
            List<TripVisitResponse> visits = new ArrayList<>();
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    visits.add(mapVisit(rs));
                }
            }
            return visits;
        }
    }

    // 在新增或修改到访的事务中使用同一连接回读。
    public TripVisitResponse findById(Connection conn, long tripId, int visitId) throws SQLException {
        String sql = SELECT_VISIT + "WHERE tl.trip_id = ? AND tl.visit_id = ?";
        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, tripId);
            statement.setInt(2, visitId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("未查到刚写入的到访记录");
                }
                return mapVisit(rs);
            }
        }
    }

    private TripVisitResponse mapVisit(ResultSet rs) throws SQLException {
        return new TripVisitResponse(
                rs.getInt("visit_id"),
                rs.getLong("trip_id"),
                rs.getInt("location_id"),
                rs.getString("location_name"),
                rs.getInt("region_id"),
                rs.getString("region_name"),
                rs.getObject("parent_region_id", Integer.class),
                rs.getString("parent_region_name"),
                rs.getObject("visited_at", LocalDateTime.class));
    }

    public boolean includesDate(Connection conn, long tripId, LocalDate date) throws SQLException {
        // 只比较日期，包含结束日全天。共享锁防止校验后、提交前行程被缩短。
        String sql = """
                SELECT 1 FROM trips
                WHERE trip_id = ? AND ? BETWEEN DATE(start_time) AND DATE(end_time)
                FOR SHARE
                """;
        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, tripId);
            statement.setObject(2, date);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean lockTrip(Connection conn, long tripId) throws SQLException {
        String sql = "SELECT 1 FROM trips WHERE trip_id = ? FOR UPDATE";
        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, tripId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean isActiveMember(Connection conn, long tripId, long currentUserId) throws SQLException {
        String sql = """
                SELECT 1
                FROM trip_members tm
                JOIN users u ON u.id = tm.user_id
                WHERE tm.trip_id = ? AND tm.user_id = ? AND u.is_deleted = 0
                FOR SHARE
                """;
        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, tripId);
            statement.setLong(2, currentUserId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean lockVisit(Connection conn, long tripId, int visitId) throws SQLException {
        String sql = "SELECT 1 FROM trip_locations WHERE trip_id = ? AND visit_id = ? FOR UPDATE";
        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, tripId);
            statement.setInt(2, visitId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int insert(Connection conn, long tripId, int locationId,
            LocalDateTime visitedAt, long currentUserId) throws SQLException {
        // 写入时再次检查成员身份，已退出或被移除的成员不会插入记录。
        String sql = """
                INSERT INTO trip_locations (trip_id, location_id, visited_at)
                SELECT trip_id, ?, ?
                FROM trip_members
                WHERE trip_id = ? AND user_id = ?
                """;
        try (PreparedStatement statement = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, locationId);
            statement.setObject(2, visitedAt);
            statement.setLong(3, tripId);
            statement.setLong(4, currentUserId);

            if (statement.executeUpdate() == 0) {
                return 0;
            }
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("未取得到访编号");
                }
                return keys.getInt(1);
            }
        }
    }

    public void update(Connection conn, long tripId, int visitId, int locationId,
            LocalDateTime visitedAt) throws SQLException {
        String sql = """
                UPDATE trip_locations
                SET location_id = ?, visited_at = ?
                WHERE trip_id = ? AND visit_id = ?
                """;
        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setInt(1, locationId);
            statement.setObject(2, visitedAt);
            statement.setLong(3, tripId);
            statement.setInt(4, visitId);
            // lockVisit 已确认记录存在，原样保存也算成功。
            statement.executeUpdate();
        }
    }

    public int delete(Connection conn, long tripId, int visitId) throws SQLException {
        String sql = "DELETE FROM trip_locations WHERE trip_id = ? AND visit_id = ?";
        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, tripId);
            statement.setInt(2, visitId);
            return statement.executeUpdate();
        }
    }
}
