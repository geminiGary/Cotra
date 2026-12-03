package com.cotra.user;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.Optional;

import javax.sql.DataSource;

import org.springframework.stereotype.Repository;

@Repository 
public class UserDao {
    private DataSource dataSource;

    public UserDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    private User match(ResultSet resultSet) throws SQLException{
       long id = resultSet.getLong("id");
       String username = resultSet.getString("username");
       String nickname = resultSet.getString("nickname");
       String passwordHash = resultSet.getString("password_hash");
       LocalDateTime createdAt = resultSet.getObject("created_at", LocalDateTime.class);

       return new User(id, username, nickname, passwordHash, createdAt);
    }

    public Optional<User> findByUsername(String username) throws SQLException {
        String sql = "SELECT id, username, nickname, password_hash, created_at FROM users WHERE username = ?";

        try (Connection conn = this.dataSource.getConnection();
            PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setString(1, username);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    User user = match(resultSet);
                    return Optional.of(user);
                } else {
                    return Optional.empty();
                }
            }
        }
    }

    public Optional<User> findById(long id) throws SQLException {
        String sql = "SELECT id, username, nickname, password_hash, created_at FROM users WHERE id = ?";

        try (Connection conn = this.dataSource.getConnection();
            PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    User user = match(resultSet);
                    return Optional.of(user);
                } else {
                    return Optional.empty();
                }
            }
        }
    }

    public long insert(String username, String passwordHash) throws SQLException{
        String sql = "INSERT INTO users (username, nickname, password_hash) VALUES (?, ?, ?)";

        try (Connection conn = this.dataSource.getConnection();
            PreparedStatement statement = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, username);
            statement.setString(2, username);
            statement.setString(3, passwordHash);

            int line = statement.executeUpdate();
            if (line != 1) {
                throw new SQLException("Expected to insert exactly one user, but affected " + line + " rows.");
            }

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    return generatedKeys.getLong(1);
                }
                throw new SQLException("No generated user ID was returned after insertion.");
            }
        }
    }

    public void updateNickname(long userId, String nickname) throws SQLException {
        String sql = "UPDATE users SET nickname = ? WHERE id = ?";

        try (Connection conn = dataSource.getConnection();
            PreparedStatement statement = conn.prepareStatement(sql)) {
                statement.setString(1, nickname);
                statement.setLong(2, userId);
                statement.executeUpdate();
            }
    }

    public boolean existsActiveById(long id) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE id = ? AND is_deleted = 0";

        try (Connection conn = this.dataSource.getConnection();
            PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }
}
