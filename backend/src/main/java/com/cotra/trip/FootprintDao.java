package com.cotra.trip;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javax.sql.DataSource;

import org.springframework.stereotype.Repository;

import com.cotra.trip.dto.TravelStatisticsResponse;

@Repository
public class FootprintDao {
    // 两个接口使用相同的成员范围和地区归属。直辖市、港澳没有下级，沿用一级编号标记城市。
    // 只登记到普通省份的到访没有具体城市，city_id 留空。
    private static final String MY_VISITS = """
            WITH my_trips AS (
                SELECT trip_id FROM trip_members WHERE user_id = ?
            ), my_visits AS (
                SELECT tl.trip_id, tl.visit_id, tl.location_id,
                       COALESCE(r.parent_id, r.region_id) AS province_id,
                       CASE WHEN r.parent_id IS NOT NULL OR NOT EXISTS (
                           SELECT 1 FROM regions child WHERE child.parent_id = r.region_id
                       ) THEN r.region_id END AS city_id
                FROM my_trips mt
                JOIN trip_locations tl ON tl.trip_id = mt.trip_id
                JOIN locations l ON l.location_id = tl.location_id
                JOIN regions r ON r.region_id = l.region_id
            )
            """;

    public record RegionCounts(int provinceId, Integer cityId, String regionName,
            long tripCount, long visitCount, long locationCount, long photoCount) {
    }

    private final DataSource dataSource;

    public FootprintDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public List<RegionCounts> listRegionCounts(long currentUserId) throws SQLException {
        // 到访都参与省级统计，有具体城市时再参与该城市统计。照片仅按实际归属计入地图。
        String sql = MY_VISITS + """
                , region_visits AS (
                    SELECT province_id, NULL AS city_id, trip_id, visit_id, location_id FROM my_visits
                    UNION ALL
                    SELECT province_id, city_id, trip_id, visit_id, location_id FROM my_visits
                    WHERE city_id IS NOT NULL
                )
                SELECT v.province_id, v.city_id, r.name AS region_name,
                       COUNT(DISTINCT v.trip_id) AS trip_count,
                       COUNT(DISTINCT v.visit_id) AS visit_count,
                       COUNT(DISTINCT v.location_id) AS location_count,
                       COUNT(p.photo_id) AS photo_count
                FROM region_visits v
                JOIN regions r ON r.region_id = COALESCE(v.city_id, v.province_id)
                LEFT JOIN photos p ON p.trip_id = v.trip_id AND p.visit_id = v.visit_id
                GROUP BY v.province_id, v.city_id, r.name
                ORDER BY v.province_id, v.city_id
                """;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, currentUserId);
            List<RegionCounts> counts = new ArrayList<>();
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    counts.add(new RegionCounts(
                            rs.getInt("province_id"),
                            rs.getObject("city_id", Integer.class),
                            rs.getString("region_name"),
                            rs.getLong("trip_count"),
                            rs.getLong("visit_count"),
                            rs.getLong("location_count"),
                            rs.getLong("photo_count")));
                }
            }
            return counts;
        }
    }

    public TravelStatisticsResponse getStatistics(long currentUserId) throws SQLException {
        // 旅行总数包含尚无到访的旅行，相册总数包含没有关联到访的照片。
        String sql = MY_VISITS + """
                SELECT (SELECT COUNT(*) FROM my_trips) AS trip_count,
                       COUNT(DISTINCT province_id) AS province_count,
                       COUNT(DISTINCT city_id) AS city_count,
                       COUNT(DISTINCT location_id) AS location_count,
                       COUNT(*) AS visit_count,
                       (SELECT COUNT(*) FROM my_trips mt
                        JOIN photos p ON p.trip_id = mt.trip_id) AS photo_count
                FROM my_visits
                """;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, currentUserId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("未取得个人旅行统计");
                }
                return new TravelStatisticsResponse(
                        rs.getLong("trip_count"),
                        rs.getLong("province_count"),
                        rs.getLong("city_count"),
                        rs.getLong("location_count"),
                        rs.getLong("visit_count"),
                        rs.getLong("photo_count"));
            }
        }
    }
}
