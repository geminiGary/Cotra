package com.cotra.trip;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.stereotype.Repository;

@Repository
public class TripVisitDao {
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
}
