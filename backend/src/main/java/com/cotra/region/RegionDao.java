package com.cotra.region;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javax.sql.DataSource;

import org.springframework.stereotype.Repository;

import com.cotra.region.dto.RegionResponse;

@Repository
public class RegionDao {
    private final DataSource dataSource;

    public RegionDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public List<RegionResponse> listByParentId(Integer parentId) throws SQLException {
        String condition = parentId == null ? "parent_id IS NULL" : "parent_id = ?";
        String sql = "SELECT region_id, name, level, parent_id FROM regions "
                + "WHERE " + condition + " ORDER BY region_id";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement statement = conn.prepareStatement(sql)) {
            if (parentId != null) {
                statement.setInt(1, parentId);
            }
            List<RegionResponse> regions = new ArrayList<>();
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    regions.add(new RegionResponse(
                            rs.getInt("region_id"),
                            rs.getString("name"),
                            rs.getInt("level"),
                            rs.getObject("parent_id", Integer.class)
                    ));
                }
            }
            return regions;
        }
    }
}
