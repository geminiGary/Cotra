package com.cotra.photo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

import org.springframework.stereotype.Repository;

@Repository
public class PhotoDao {

    private static final String PHOTO_SELECT = """
            SELECT
                p.photo_id,
                p.trip_id,
                pl.location_id,
                p.file_path,
                p.uploaded_at
            FROM photos p
            LEFT JOIN photo_locations pl
                ON pl.photo_id = p.photo_id
               AND pl.trip_id = p.trip_id
            """;

    public boolean lockTrip(Connection conn, int tripId)
            throws SQLException {

        String sql = "SELECT trip_id FROM trips "
                   + "WHERE trip_id = ? FOR UPDATE";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean isActiveMember(Connection conn, int tripId, long userId)
            throws SQLException {

        String sql = """
                SELECT 1
                FROM trip_members tm
                JOIN users u ON u.id = tm.user_id
                WHERE tm.trip_id = ?
                  AND tm.user_id = ?
                  AND u.is_deleted = 0
                """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);
            ps.setLong(2, userId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean existsTripLocation(Connection conn, int tripId,
                                      int locationId)
            throws SQLException {

        String sql = """
                SELECT 1
                FROM trip_locations
                WHERE trip_id = ?
                  AND location_id = ?
                """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);
            ps.setInt(2, locationId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int insert(Connection conn, Photo photo) throws SQLException {
        String sql = """
                INSERT INTO photos (trip_id, file_path)
                VALUES (?, ?)
                """;

        try (PreparedStatement ps = conn.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, photo.getTripId());
            ps.setString(2, photo.getFilePath());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        throw new SQLException("插入照片成功但未取回自增主键");
    }

    public Photo findById(Connection conn, int tripId, int photoId)
            throws SQLException {
        String sql = PHOTO_SELECT + """
                WHERE p.trip_id = ?
                  AND p.photo_id = ?
                """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);
            ps.setInt(2, photoId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapPhoto(rs) : null;
            }
        }
    }

    public List<Photo> findByTripId(Connection conn, int tripId)
            throws SQLException {
        String sql = PHOTO_SELECT + """
                WHERE p.trip_id = ?
                ORDER BY p.uploaded_at DESC, p.photo_id DESC
                """;

        List<Photo> photos = new ArrayList<>();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    photos.add(mapPhoto(rs));
                }
            }
        }

        return photos;
    }

    public List<Photo> findByLocationId(Connection conn, int tripId,
                                        int locationId)
            throws SQLException {
        String sql = PHOTO_SELECT + """
                WHERE p.trip_id = ?
                  AND pl.location_id = ?
                ORDER BY p.uploaded_at DESC, p.photo_id DESC
                """;

        List<Photo> photos = new ArrayList<>();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);
            ps.setInt(2, locationId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    photos.add(mapPhoto(rs));
                }
            }
        }

        return photos;
    }

    public List<Photo> findUnclassified(Connection conn, int tripId)
            throws SQLException {
        String sql = PHOTO_SELECT + """
                WHERE p.trip_id = ?
                  AND pl.photo_id IS NULL
                ORDER BY p.uploaded_at DESC, p.photo_id DESC
                """;

        List<Photo> photos = new ArrayList<>();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    photos.add(mapPhoto(rs));
                }
            }
        }

        return photos;
    }

    public List<Photo> findByIds(Connection conn, int tripId,
                                 List<Integer> photoIds)
            throws SQLException {
        if (photoIds.isEmpty()) {
            return new ArrayList<>();
        }

        String sql = PHOTO_SELECT + """
                WHERE p.trip_id = ?
                  AND p.photo_id IN (
                """ + placeholders(photoIds.size()) + """
                )
                ORDER BY p.uploaded_at DESC, p.photo_id DESC
                """;

        List<Photo> photos = new ArrayList<>();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);

            for (int i = 0; i < photoIds.size(); i++) {
                ps.setInt(i + 2, photoIds.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    photos.add(mapPhoto(rs));
                }
            }
        }

        return photos;
    }

    // locationId 为 null 时，将照片转为未分类
    public void movePhotos(Connection conn, int tripId,
                           List<Integer> photoIds, Integer locationId)
            throws SQLException {
        if (photoIds.isEmpty()) {
            return;
        }

        if (locationId == null) {
            removePhotoLocations(conn, tripId, photoIds);
            return;
        }

        String sql = """
                INSERT INTO photo_locations (photo_id, trip_id, location_id)
                VALUES (?, ?, ?)
                ON DUPLICATE KEY UPDATE location_id = ?
                """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int photoId : photoIds) {
                ps.setInt(1, photoId);
                ps.setInt(2, tripId);
                ps.setInt(3, locationId);
                ps.setInt(4, locationId);
                ps.addBatch();
            }

            ps.executeBatch();
        }
    }

    public int removePhotoLocations(Connection conn, int tripId,
                                    List<Integer> photoIds)
            throws SQLException {
        if (photoIds.isEmpty()) {
            return 0;
        }

        String sql = """
                DELETE FROM photo_locations
                WHERE trip_id = ?
                  AND photo_id IN (
                """ + placeholders(photoIds.size()) + ")";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);

            for (int i = 0; i < photoIds.size(); i++) {
                ps.setInt(i + 2, photoIds.get(i));
            }

            return ps.executeUpdate();
        }
    }

    public int deleteByIds(Connection conn, int tripId,
                           List<Integer> photoIds)
            throws SQLException {
        if (photoIds.isEmpty()) {
            return 0;
        }

        String sql = """
                DELETE FROM photos
                WHERE trip_id = ?
                  AND photo_id IN (
                """ + placeholders(photoIds.size()) + ")";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);

            for (int i = 0; i < photoIds.size(); i++) {
                ps.setInt(i + 2, photoIds.get(i));
            }

            return ps.executeUpdate();
        }
    }

    private Photo mapPhoto(ResultSet rs) throws SQLException {
        Timestamp timestamp = rs.getTimestamp("uploaded_at");
        LocalDateTime uploadedAt =
                timestamp == null ? null : timestamp.toLocalDateTime();

        return new Photo(
                rs.getInt("photo_id"),
                rs.getInt("trip_id"),
                rs.getObject("location_id", Integer.class),
                rs.getString("file_path"),
                uploadedAt
        );
    }

    private String placeholders(int count) {
        StringJoiner joiner = new StringJoiner(", ");
        for (int i = 0; i < count; i++) {
            joiner.add("?");
        }
        return joiner.toString();
    }
}
