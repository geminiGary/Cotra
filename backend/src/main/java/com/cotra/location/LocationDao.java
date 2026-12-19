package com.cotra.location;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.springframework.stereotype.Repository;

@Repository
public class LocationDao {
    public record Location(int locationId, String name) {
    }

    public boolean existsRegion(Connection conn, int regionId) throws SQLException {
        String sql = "SELECT 1 FROM regions WHERE region_id = ? FOR SHARE";
        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setInt(1, regionId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Location findOrCreate(Connection conn, int regionId, String name) throws SQLException {
        // 同一个地区重名时，让当前连接记住已有的地点编号。
        String sql = """
                INSERT INTO locations (region_id, name)
                VALUES (?, ?)
                ON DUPLICATE KEY UPDATE location_id = LAST_INSERT_ID(location_id)
                """;
        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setInt(1, regionId);
            statement.setString(2, name);
            statement.executeUpdate();
        }

        // 名称按数据库排序规则匹配，复用地点时返回库中保存的原名。
        String query = "SELECT location_id, name FROM locations WHERE location_id = LAST_INSERT_ID()";
        try (PreparedStatement statement = conn.prepareStatement(query);
             ResultSet rs = statement.executeQuery()) {
            if (!rs.next()) {
                throw new SQLException("未取得地点编号");
            }
            return new Location(rs.getInt("location_id"), rs.getString("name"));
        }
    }
}
