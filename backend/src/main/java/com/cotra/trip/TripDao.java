package com.cotra.trip;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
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
}
