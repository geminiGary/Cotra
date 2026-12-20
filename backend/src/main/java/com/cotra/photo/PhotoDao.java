package com.cotra.photo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

import org.springframework.stereotype.Repository;

@Repository
public class PhotoDao {

    private static final String PHOTO_ORDER =
            " ORDER BY p.display_order ASC, p.uploaded_at DESC, p.photo_id DESC";

    private static final String PHOTO_SELECT = """
            SELECT
                p.photo_id,
                p.trip_id,
                p.visit_id,
                v.location_id,
                p.file_path,
                p.uploaded_at
            FROM photos p
            LEFT JOIN trip_locations v
                ON v.trip_id = p.trip_id
               AND v.visit_id = p.visit_id
            """;

    // 调用方已锁定旅行。只返回本次删除的路径，事务提交之前不能碰磁盘文件。
    public List<String> deleteByTripId(Connection conn, long tripId) throws SQLException {
        List<String> paths = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT file_path FROM photos WHERE trip_id = ?")) {
            ps.setLong(1, tripId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    paths.add(rs.getString("file_path"));
                }
            }
        }
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM photos WHERE trip_id = ?")) {
            ps.setLong(1, tripId);
            if (ps.executeUpdate() != paths.size()) {
                throw new SQLException("删除旅行时照片数量发生变化");
            }
        }
        return paths;
    }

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
                FOR SHARE
                """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);
            ps.setLong(2, userId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // 旧客户端可能只给地点编号，最多读取两条即可判断能否定位唯一一次到访。
    public List<Integer> findVisitIds(Connection conn, int tripId, Integer visitId, Integer locationId)
            throws SQLException {
        String condition = visitId != null ? "visit_id = ?" : "location_id = ?";
        String sql = "SELECT visit_id FROM trip_locations WHERE trip_id = ? AND "
                + condition + " LIMIT 2 FOR SHARE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);
            ps.setInt(2, visitId != null ? visitId : locationId);
            List<Integer> ids = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt("visit_id"));
                }
            }
            return ids;
        }
    }

    public int insert(Connection conn, int tripId, Integer visitId, String filePath) throws SQLException {
        // 上传和排序都已锁定同一趟旅行。首次排序前保留 0，手动排序后接在最大序号之后。
        String sql = """
                INSERT INTO photos (trip_id, visit_id, file_path, display_order)
                SELECT ?, ?, ?, CASE WHEN MAX(display_order) > 0 THEN MAX(display_order) + 1 ELSE 0 END
                FROM photos WHERE trip_id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, tripId);
            ps.setObject(2, visitId, Types.INTEGER);
            ps.setString(3, filePath);
            ps.setInt(4, tripId);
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

    public List<Photo> listByTrip(Connection conn, int tripId, Integer visitId,
                                  Integer locationId, boolean unclassified) throws SQLException {
        String sql = PHOTO_SELECT + "WHERE p.trip_id = ?";
        if (unclassified) {
            sql += " AND p.visit_id IS NULL";
        } else if (visitId != null) {
            sql += " AND p.visit_id = ?";
        } else if (locationId != null) {
            sql += " AND v.location_id = ?";
        }
        sql += PHOTO_ORDER;

        List<Photo> photos = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);
            if (visitId != null || locationId != null) {
                ps.setInt(2, visitId != null ? visitId : locationId);
            }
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

        String sql = PHOTO_SELECT + "WHERE p.trip_id = ? AND p.photo_id IN ("
                + placeholders(photoIds.size()) + ")" + PHOTO_ORDER;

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

    public List<Integer> listOrderedIds(Connection conn, int tripId) throws SQLException {
        String sql = "SELECT p.photo_id FROM photos p WHERE p.trip_id = ?" + PHOTO_ORDER + " FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tripId);
            List<Integer> ids = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt("photo_id"));
                }
            }
            return ids;
        }
    }

    public void updateOrder(Connection conn, int tripId, List<Integer> photoIds) throws SQLException {
        String sql = "UPDATE photos SET display_order = ? WHERE trip_id = ? AND photo_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int order = 1;
            for (int photoId : photoIds) {
                ps.setInt(1, order++);
                ps.setInt(2, tripId);
                ps.setInt(3, photoId);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public void movePhotos(Connection conn, int tripId, List<Integer> photoIds, Integer visitId)
            throws SQLException {
        String sql = "UPDATE photos SET visit_id = ? WHERE trip_id = ? AND photo_id IN ("
                + placeholders(photoIds.size()) + ")";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, visitId, Types.INTEGER);
            ps.setInt(2, tripId);
            for (int i = 0; i < photoIds.size(); i++) {
                ps.setInt(i + 3, photoIds.get(i));
            }
            ps.executeUpdate();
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
        return new Photo(
                rs.getInt("photo_id"),
                rs.getInt("trip_id"),
                rs.getObject("visit_id", Integer.class),
                rs.getObject("location_id", Integer.class),
                rs.getString("file_path"),
                rs.getObject("uploaded_at", LocalDateTime.class)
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
