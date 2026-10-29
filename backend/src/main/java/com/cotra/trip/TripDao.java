package com.cotra.trip;

import java.sql.Statement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.Optional;

import javax.sql.DataSource;

import org.springframework.stereotype.Repository;

@Repository
public class TripDao {
    private final DataSource dataSource;

    public TripDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    private Trip match(ResultSet resultSet) throws SQLException {
        return new Trip(
                resultSet.getLong("trip_id"),
                resultSet.getLong("creator_id"),
                resultSet.getString("title"),
                resultSet.getObject("start_time", LocalDateTime.class),
                resultSet.getObject("end_time", LocalDateTime.class),
                resultSet.getString("description"),
                resultSet.getObject("created_at", LocalDateTime.class)
        );
    }

    public Optional<Trip> findById(long tripId) throws SQLException {
        String sql = """
            SELECT trip_id, creator_id, title, start_time,
                   end_time, description, created_at
            FROM trips
            WHERE trip_id = ?
            """;

        try (Connection conn = dataSource.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {

            statement.setLong(1, tripId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(match(resultSet));
                }
                return Optional.empty();
            }
        }
    }

    public long insert(long creatorId, 
        String title, 
        LocalDateTime startTime, 
        LocalDateTime endTime, 
        String description) throws SQLException {
        
        String sql = """
            INSERT INTO trips
                (creator_id, title, start_time, end_time, description)
            VALUES (?, ?, ?, ?, ?)
            """;

        try (Connection conn = dataSource.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setLong(1, creatorId);
                statement.setString(2, title);
                statement.setObject(3, startTime);

                if (endTime == null) {
                    statement.setNull(4, Types.TIMESTAMP);
                } else {
                    statement.setObject(4, endTime);
                }
                statement.setString(5, description);

                if (statement.executeUpdate() != 1) {
                    throw new SQLException("创建旅行失败");
                }

                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("未取得旅行编号");
                    }
                    return keys.getLong(1);
                }
        }
    }

    public int update(
        long tripId,
        long creatorId,
        String title,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String description) throws SQLException {

        String sql = """
            UPDATE trips
            SET title = ?,
                start_time = ?,
                end_time = ?,
                description = ?
            WHERE trip_id = ?
            AND creator_id = ?
            """;

        try (Connection conn = dataSource.getConnection();
            PreparedStatement statement = conn.prepareStatement(sql)) {

            statement.setString(1, title);
            statement.setObject(2, startTime);

            if (endTime == null) {
                statement.setNull(3, Types.TIMESTAMP);
            } else {
                statement.setObject(3, endTime);
            }

            statement.setString(4, description);
            statement.setLong(5, tripId);
            statement.setLong(6, creatorId);

            return statement.executeUpdate();
        }
    }

    public int delete(long tripId, long creatorId) throws SQLException {
        String sql = """
            DELETE FROM trips
            WHERE trip_id = ?
            AND creator_id = ?
            """;

        try (Connection conn = dataSource.getConnection();
            PreparedStatement statement = conn.prepareStatement(sql)) {

            statement.setLong(1, tripId);
            statement.setLong(2, creatorId);

            return statement.executeUpdate();
        }
    }
}
