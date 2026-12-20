package com.cotra.trip;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.sql.DataSource;

import org.springframework.stereotype.Repository;

import com.cotra.trip.dto.TripMemberResponse;
import com.cotra.trip.dto.TripSummaryResponse;

@Repository
public class TripMemberDao {
    private final DataSource dataSource;

    public TripMemberDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public Optional<String> findUserRole(long tripId, long userId) throws SQLException {
        try (Connection conn = dataSource.getConnection()) {
            return findUserRole(conn, tripId, userId);
        }
    }

    public Optional<String> findUserRole(Connection conn, long tripId, long userId) throws SQLException {
        String sql = """
            SELECT role
            FROM trip_members
            WHERE trip_id = ?
            AND user_id = ?
            """;

        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, tripId);
            statement.setLong(2, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(resultSet.getString("role"));
                }
                return Optional.empty();
            }
        }
    }

    public List<TripSummaryResponse> listTripsByUser(
            long userId, String role, String keyword,
            LocalDate startDate, LocalDate endDate) throws SQLException {
        StringBuilder sql = new StringBuilder("""
            SELECT trip_id, creator_id, creator_nickname, my_role, title,
                   start_time, end_time, description, created_at, member_count
            FROM user_trip_overview
            WHERE user_id = ?
            """);
        List<Object> params = new ArrayList<>();
        params.add(userId);
        if (!"all".equals(role)) {
            sql.append(" AND my_role = ?");
            params.add(role);
        }
        if (keyword != null) {
            sql.append(" AND INSTR(title, ?) > 0");
            params.add(keyword);
        }
        // 旅行与查询区间相交，截止日包含整天。MySQL 最大日期无需再加一天。
        if (startDate != null) {
            sql.append(" AND end_time >= ?");
            params.add(startDate.atStartOfDay());
        }
        if (endDate != null && endDate.isBefore(LocalDate.of(9999, 12, 31))) {
            sql.append(" AND start_time < ?");
            params.add(endDate.plusDays(1).atStartOfDay());
        }
        sql.append(" ORDER BY start_time DESC, trip_id DESC");

        try (Connection conn = dataSource.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            List<TripSummaryResponse> result = new ArrayList<>();
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    result.add(new TripSummaryResponse(
                        resultSet.getLong("trip_id"),
                        resultSet.getLong("creator_id"),
                        resultSet.getString("creator_nickname"),
                        resultSet.getString("my_role"),
                        resultSet.getString("title"),
                        resultSet.getObject("start_time", LocalDateTime.class),
                        resultSet.getObject("end_time", LocalDateTime.class),
                        resultSet.getString("description"),
                        resultSet.getObject("created_at", LocalDateTime.class),
                        resultSet.getInt("member_count")
                    ));
                }
            }
            return result;
        }
    }

    public List<TripMemberResponse> listMembers(long tripId) throws SQLException {
        String sql = """
            SELECT tm.user_id, u.username, u.nickname, tm.role, tm.joined_at
            FROM trip_members tm
            JOIN users u ON u.id = tm.user_id
            WHERE tm.trip_id = ?
              AND u.is_deleted = 0
            ORDER BY (tm.role = 'owner') DESC, tm.joined_at ASC
            """;

        try (Connection conn = dataSource.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, tripId);
            List<TripMemberResponse> result = new ArrayList<>();
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    result.add(new TripMemberResponse(
                            resultSet.getLong("user_id"),
                            resultSet.getString("username"),
                            resultSet.getString("nickname"),
                            resultSet.getString("role"),
                            resultSet.getObject("joined_at", LocalDateTime.class)
                    ));
                }
            }
            return result;
        }
    }

    public int insertMemberByUsername(long tripId, String username) throws SQLException {
        String sql = """
            INSERT INTO trip_members (trip_id, user_id, role)
            SELECT ?, id, 'member'
            FROM users
            WHERE username = ? AND is_deleted = 0
            """;

        try (Connection conn = dataSource.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, tripId);
            statement.setString(2, username);
            return statement.executeUpdate();
        }
    }

    public int deleteMember(Connection conn, long tripId, long userId) throws SQLException {
        String sql = """
            DELETE FROM trip_members
            WHERE trip_id = ?
              AND user_id = ?
              AND role <> 'owner'
            """;

        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, tripId);
            statement.setLong(2, userId);
            return statement.executeUpdate();
        }
    }
}
