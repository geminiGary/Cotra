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

import com.cotra.trip.dto.MediaVisitResponse;
import com.cotra.trip.dto.PersonalNoteResponse;
import com.cotra.trip.dto.PersonalPhotoResponse;

@Repository
public class PersonalMediaDao {
    // m 分别代表照片或游记。旅行级图文没有 visit_id，左连接保留它们。
    private static final String VISIT_COLUMNS = """
            t.trip_id, t.title AS trip_title, m.visit_id, v.visited_at,
            l.location_id, l.name AS location_name, r.region_id, r.name AS region_name,
            p.region_id AS parent_region_id, p.name AS parent_region_name
            """;
    private static final String VISIBLE_TRIPS = """
            JOIN trip_members tm ON tm.trip_id = m.trip_id
            JOIN trips t ON t.trip_id = m.trip_id
            LEFT JOIN trip_locations v ON v.trip_id = m.trip_id AND v.visit_id = m.visit_id
            LEFT JOIN locations l ON l.location_id = v.location_id
            LEFT JOIN regions r ON r.region_id = l.region_id
            LEFT JOIN regions p ON p.region_id = r.parent_id
            WHERE tm.user_id = ?
            """;
    private static final String SELECT_PHOTOS = """
            SELECT m.photo_id, m.caption, m.shot_time, m.display_order, m.uploaded_at,
            """ + VISIT_COLUMNS + "FROM photos m\n" + VISIBLE_TRIPS;
    // 个人游记的列表和详情都要求用户是当前成员且是原作者。
    private static final String SELECT_MY_NOTES = """
            SELECT m.note_id, m.author_id, u.nickname AS author_nickname, m.title,
                   m.created_at, m.updated_at, %s AS note_text,
            """ + VISIT_COLUMNS + """
            FROM travel_notes m
            JOIN users u ON u.id = m.author_id
            """ + VISIBLE_TRIPS + " AND m.author_id = tm.user_id";

    private final DataSource dataSource;

    public PersonalMediaDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public List<PersonalPhotoResponse> listPhotos(long currentUserId, PersonalMediaFilter filter)
            throws SQLException {
        List<Object> params = new ArrayList<>();
        params.add(currentUserId);
        String sql = SELECT_PHOTOS + conditions(filter, params)
                + " ORDER BY m.uploaded_at DESC, m.photo_id DESC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            bind(statement, params);
            List<PersonalPhotoResponse> photos = new ArrayList<>();
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    int photoId = rs.getInt("photo_id");
                    MediaVisitResponse visit = mapVisit(rs);
                    String url = "/api/trips/" + visit.tripId() + "/photos/" + photoId + "/file";
                    photos.add(new PersonalPhotoResponse(photoId, visit, rs.getString("caption"),
                            rs.getObject("shot_time", LocalDateTime.class), rs.getInt("display_order"),
                            rs.getObject("uploaded_at", LocalDateTime.class), url));
                }
            }
            return photos;
        }
    }

    public List<PersonalNoteResponse> listNotes(long currentUserId, PersonalMediaFilter filter)
            throws SQLException {
        List<Object> params = new ArrayList<>();
        params.add(currentUserId);
        // 列表只取摘要，避免一次性读取多篇 MEDIUMTEXT 正文。
        String sql = SELECT_MY_NOTES.formatted("LEFT(m.content, 200)") + conditions(filter, params)
                + " ORDER BY m.created_at DESC, m.note_id DESC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            bind(statement, params);
            List<PersonalNoteResponse> notes = new ArrayList<>();
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    notes.add(mapNote(rs, false));
                }
            }
            return notes;
        }
    }

    public Optional<PersonalNoteResponse> findNote(long currentUserId, int noteId)
            throws SQLException {
        String sql = SELECT_MY_NOTES.formatted("m.content") + " AND m.note_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, currentUserId);
            statement.setInt(2, noteId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapNote(rs, true)) : Optional.empty();
            }
        }
    }

    private String conditions(PersonalMediaFilter filter, List<Object> params) {
        StringBuilder sql = new StringBuilder();
        if (filter.tripId() != null) {
            sql.append(" AND m.trip_id = ?");
            params.add(filter.tripId());
        }
        if (filter.tripOnly()) {
            sql.append(" AND m.visit_id IS NULL");
        }
        if (filter.visitId() != null) {
            sql.append(" AND m.visit_id = ?");
            params.add(filter.visitId());
        }
        if (filter.locationId() != null) {
            sql.append(" AND v.location_id = ?");
            params.add(filter.locationId());
        }
        if (filter.regionId() != null) {
            sql.append(" AND (r.region_id = ? OR r.parent_id = ?)");
            params.add(filter.regionId());
            params.add(filter.regionId());
        }
        if (filter.startDate() != null) {
            sql.append(" AND v.visited_at >= ?");
            params.add(filter.startDate().atStartOfDay());
        }
        if (filter.endDate() != null) {
            if (filter.endDate().isBefore(LocalDate.of(9999, 12, 31))) {
                sql.append(" AND v.visited_at < ?");
                params.add(filter.endDate().plusDays(1).atStartOfDay());
            } else {
                // 最大日期没有次日零点，但按到访日期筛选时仍要排除旅行级图文。
                sql.append(" AND v.visited_at IS NOT NULL");
            }
        }
        return sql.toString();
    }

    private void bind(PreparedStatement statement, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            statement.setObject(i + 1, params.get(i));
        }
    }

    private MediaVisitResponse mapVisit(ResultSet rs) throws SQLException {
        return new MediaVisitResponse(
                rs.getLong("trip_id"),
                rs.getString("trip_title"),
                rs.getObject("visit_id", Integer.class),
                rs.getObject("location_id", Integer.class),
                rs.getString("location_name"),
                rs.getObject("visited_at", LocalDateTime.class),
                rs.getObject("region_id", Integer.class),
                rs.getString("region_name"),
                rs.getObject("parent_region_id", Integer.class),
                rs.getString("parent_region_name"));
    }

    private PersonalNoteResponse mapNote(ResultSet rs, boolean detail) throws SQLException {
        String text = rs.getString("note_text");
        return new PersonalNoteResponse(
                rs.getInt("note_id"), mapVisit(rs),
                rs.getLong("author_id"), rs.getString("author_nickname"), rs.getString("title"),
                detail ? null : text, detail ? text : null,
                rs.getObject("created_at", LocalDateTime.class),
                rs.getObject("updated_at", LocalDateTime.class));
    }
}
