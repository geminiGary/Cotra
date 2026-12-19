package com.cotra.region;

import java.sql.SQLException;
import java.util.List;

import org.springframework.stereotype.Service;

import com.cotra.common.ApiException;
import com.cotra.common.ErrorCode;
import com.cotra.region.dto.RegionResponse;

@Service
public class RegionService {
    private final RegionDao regionDao;

    public RegionService(RegionDao regionDao) {
        this.regionDao = regionDao;
    }

    public List<RegionResponse> listRegions(Integer parentId) throws SQLException {
        if (parentId != null && parentId <= 0) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "地区编号必须为正数");
        }
        return regionDao.listByParentId(parentId);
    }
}
