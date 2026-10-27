package com.cotra.user;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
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
       String passwordHash = resultSet.getString("password_hash");
       LocalDateTime createAt = resultSet.getObject("create_at", LocalDateTime.class);

       return new User(id, username, passwordHash, createAt);
    }

    public Optional<User> findByUsername(String username) throws SQLException {
        Connection conn = this.dataSource.getConnection();
        PreparedStatement statement = conn.prepareStatement(sql);
        statement.setString(1, username);
        ResultSet resultSet = statement.executeQuery();
        if (resultSet.next()) {
            User user = match(resultSet);
            Optional.of(user);
        } else {
            Optional.empty();
        }
    }

    public Optional<User> findById(long id) throws SQLException {
        Connection conn = this.dataSource.getConnection();
        PreparedStatement statement = conn.prepareStatement(sql);
        statement.setLong(1, id);
        ResultSet resultSet = statement.executeQuery();
        if (resultSet.next()) {
            User user = match(resultSet);
            Optional.of(user);
        } else {
            Optional.empty();
        }
    }
}
