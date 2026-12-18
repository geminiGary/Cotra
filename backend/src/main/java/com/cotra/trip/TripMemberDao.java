package com.cotra.trip;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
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
        String sql = """
            SELECT role 
            FROM trip_members
            WHERE trip_id = ?
            AND user_id = ?
            """;

        try (Connection conn = dataSource.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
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

    public List<TripSummaryResponse> listTripsByUser(long userId, String role) throws SQLException {
        boolean roleFilter = "owner".equals(role) || "member".equals(role);
        String sql = roleFilter 
                ?  """
                  SELECT trip_id, creator_id, creator_nickname, my_role, title,
                         start_time, end_time, description, created_at, member_count
                  FROM user_trip_overview
                  WHERE user_id = ?
                    AND my_role = ?
                  ORDER BY start_time DESC, trip_id DESC
                  """
                : """
                  SELECT trip_id, creator_id, creator_nickname, my_role, title,
                         start_time, end_time, description, created_at, member_count
                  FROM user_trip_overview
                  WHERE user_id = ?
                  ORDER BY start_time DESC, trip_id DESC
                  """;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
                statement.setLong(1, userId);
                if (roleFilter) {
                    statement.setString(2, role);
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

    public void insertMember(long tripId, long userId, String role) throws SQLException {
        String sql = """
            INSERT INTO trip_members (trip_id, user_id, role)
            VALUES (?, ?, ?)
            """;

        try (Connection conn = dataSource.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, tripId);
            statement.setLong(2, userId);
            statement.setString(3, role);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("添加旅行成员失败");
            }
        }
    }

    public int deleteMember(long tripId, long userId) throws SQLException {
        String sql = """
            DELETE FROM trip_members
            WHERE trip_id = ?
              AND user_id = ?
              AND role <> 'owner'
            """;

        try (Connection conn = dataSource.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, tripId);
            statement.setLong(2, userId);
            return statement.executeUpdate();
        }
    }
}
