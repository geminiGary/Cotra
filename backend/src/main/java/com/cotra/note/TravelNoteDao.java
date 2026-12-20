package com.cotra.note;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;

import org.springframework.stereotype.Repository;

import com.cotra.note.dto.TravelNoteResponse;

@Repository
public class TravelNoteDao {
    // 旅行级游记没有到访记录，左连接保留这类游记及其空地点字段。
    private static final String SELECT_NOTE = """
            SELECT n.note_id, n.trip_id, n.visit_id, v.location_id, l.name AS location_name, v.visited_at,
                   n.author_id, u.nickname AS author_nickname, n.title, n.content, n.created_at, n.updated_at
            FROM travel_notes n
            JOIN users u ON u.id = n.author_id
            LEFT JOIN trip_locations v ON v.trip_id = n.trip_id AND v.visit_id = n.visit_id
            LEFT JOIN locations l ON l.location_id = v.location_id
            WHERE n.trip_id = ?
            """;

    public boolean visitExists(Connection conn, long tripId, int visitId) throws SQLException {
        String sql = "SELECT 1 FROM trip_locations WHERE trip_id = ? AND visit_id = ?";
        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, tripId);
            statement.setInt(2, visitId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        }
    }

    public List<TravelNoteResponse> listByTrip(Connection conn, long tripId, Integer visitId,
            Long authorId, boolean tripOnly) throws SQLException {
        String sql = SELECT_NOTE;
        if (tripOnly) {
            sql += " AND n.visit_id IS NULL";
        } else if (visitId != null) {
            sql += " AND n.visit_id = ?";
        }
        if (authorId != null) {
            sql += " AND n.author_id = ?";
        }
        sql += " ORDER BY n.created_at DESC, n.note_id DESC";

        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            int index = 1;
            statement.setLong(index++, tripId);
            if (visitId != null) {
                statement.setInt(index++, visitId);
            }
            if (authorId != null) {
                statement.setLong(index, authorId);
            }
            List<TravelNoteResponse> notes = new ArrayList<>();
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    notes.add(mapNote(rs));
                }
            }
            return notes;
        }
    }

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

    public OptionalLong lockAuthorId(Connection conn, long tripId, int noteId) throws SQLException {
        String sql = "SELECT author_id FROM travel_notes WHERE trip_id = ? AND note_id = ? FOR UPDATE";
        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, tripId);
            statement.setInt(2, noteId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? OptionalLong.of(rs.getLong("author_id")) : OptionalLong.empty();
            }
        }
    }

    public void update(Connection conn, long tripId, int noteId, long authorId,
            Integer visitId, String title, String content) throws SQLException {
        String sql = """
                UPDATE travel_notes
                SET visit_id = ?, title = ?, content = ?
                WHERE trip_id = ? AND note_id = ? AND author_id = ?
                """;
        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setObject(1, visitId, Types.INTEGER);
            statement.setString(2, title);
            statement.setString(3, content);
            statement.setLong(4, tripId);
            statement.setInt(5, noteId);
            statement.setLong(6, authorId);
            // 已锁定并核对作者，原样保存时即使没有字段变化也应成功。
            statement.executeUpdate();
        }
    }

    public int delete(Connection conn, long tripId, int noteId, long authorId) throws SQLException {
        String sql = "DELETE FROM travel_notes WHERE trip_id = ? AND note_id = ? AND author_id = ?";
        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, tripId);
            statement.setInt(2, noteId);
            statement.setLong(3, authorId);
            return statement.executeUpdate();
        }
    }

    // 删除到访时仅解除已离队作者的关联。显式保留 updated_at，避免 MySQL 将归档视为作者编辑。
    public int detachDepartedNotes(Connection conn, long tripId, int visitId) throws SQLException {
        String sql = """
                UPDATE travel_notes n
                SET visit_id = NULL, updated_at = updated_at
                WHERE n.trip_id = ? AND n.visit_id = ?
                  AND NOT EXISTS (
                      SELECT 1 FROM trip_members tm
                      WHERE tm.trip_id = n.trip_id AND tm.user_id = n.author_id
                  )
                """;
        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, tripId);
            statement.setInt(2, visitId);
            return statement.executeUpdate();
        }
    }

    public int deleteByTripId(Connection conn, long tripId) throws SQLException {
        String sql = "DELETE FROM travel_notes WHERE trip_id = ?";
        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, tripId);
            return statement.executeUpdate();
        }
    }

    public TravelNoteResponse findById(Connection conn, long tripId, int noteId) throws SQLException {
        String sql = SELECT_NOTE + " AND n.note_id = ?";
        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, tripId);
            statement.setInt(2, noteId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("未查到刚写入的游记");
                }
                return mapNote(rs);
            }
        }
    }

    private TravelNoteResponse mapNote(ResultSet rs) throws SQLException {
        return new TravelNoteResponse(
                rs.getInt("note_id"),
                rs.getLong("trip_id"),
                rs.getObject("visit_id", Integer.class),
                rs.getObject("location_id", Integer.class),
                rs.getString("location_name"),
                rs.getObject("visited_at", LocalDateTime.class),
                rs.getLong("author_id"),
                rs.getString("author_nickname"),
                rs.getString("title"),
                rs.getString("content"),
                rs.getObject("created_at", LocalDateTime.class),
                rs.getObject("updated_at", LocalDateTime.class));
    }
}
