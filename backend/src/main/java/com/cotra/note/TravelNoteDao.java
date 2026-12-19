package com.cotra.note;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;

import org.springframework.stereotype.Repository;

import com.cotra.note.dto.TravelNoteResponse;

@Repository
public class TravelNoteDao {
    public int insert(Connection conn, long tripId, Integer visitId, long authorId,
            String title, String content) throws SQLException {
        String sql = """
                INSERT INTO travel_notes (trip_id, visit_id, author_id, title, content)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, tripId);
            statement.setObject(2, visitId, Types.INTEGER);
            statement.setLong(3, authorId);
            statement.setString(4, title);
            statement.setString(5, content);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("未取得游记编号");
                }
                return keys.getInt(1);
            }
        }
    }

    public TravelNoteResponse findById(Connection conn, long tripId, int noteId) throws SQLException {
        String sql = """
                SELECT n.note_id, n.trip_id, n.visit_id, n.author_id,
                       u.nickname AS author_nickname, n.title, n.content, n.created_at, n.updated_at
                FROM travel_notes n
                JOIN users u ON u.id = n.author_id
                WHERE n.trip_id = ? AND n.note_id = ?
                """;
        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, tripId);
            statement.setInt(2, noteId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("未查到刚写入的游记");
                }
                return new TravelNoteResponse(
                        rs.getInt("note_id"),
                        rs.getLong("trip_id"),
                        rs.getObject("visit_id", Integer.class),
                        rs.getLong("author_id"),
                        rs.getString("author_nickname"),
                        rs.getString("title"),
                        rs.getString("content"),
                        rs.getObject("created_at", LocalDateTime.class),
                        rs.getObject("updated_at", LocalDateTime.class));
            }
        }
    }
}
