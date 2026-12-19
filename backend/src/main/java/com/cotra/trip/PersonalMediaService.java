package com.cotra.trip;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;

import com.cotra.common.ApiException;
import com.cotra.common.ErrorCode;
import com.cotra.trip.dto.PersonalNoteResponse;
import com.cotra.trip.dto.PersonalPhotoResponse;

@Service
public class PersonalMediaService {
    private final PersonalMediaDao mediaDao;

    public PersonalMediaService(PersonalMediaDao mediaDao) {
        this.mediaDao = mediaDao;
    }

    public List<PersonalPhotoResponse> listPhotos(long currentUserId, PersonalMediaFilter filter)
            throws SQLException {
        validate(filter);
        return mediaDao.listPhotos(currentUserId, filter);
    }

    public List<PersonalNoteResponse> listNotes(long currentUserId, PersonalMediaFilter filter)
            throws SQLException {
        validate(filter);
        return mediaDao.listNotes(currentUserId, filter);
    }

    public PersonalNoteResponse getNote(long currentUserId, int noteId) throws SQLException {
        if (noteId <= 0) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "游记编号必须为正数");
        }
        return mediaDao.findNote(currentUserId, noteId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "游记不存在"));
    }

    private void validate(PersonalMediaFilter filter) {
        if (filter.tripOnly() && filter.hasVisitFilter()) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "未关联到访的图文不能按到访、地点、地区或到访日期筛选");
        }
        for (Integer id : new Integer[] {filter.tripId(), filter.visitId(), filter.locationId(), filter.regionId()}) {
            if (id != null && id <= 0) {
                throw new ApiException(ErrorCode.INVALID_INPUT, "旅行、到访、地点和地区编号必须为正数");
            }
        }
        LocalDate start = filter.startDate();
        LocalDate end = filter.endDate();
        validateDate(start);
        validateDate(end);
        if (start != null && end != null && start.isAfter(end)) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "查询开始日期不能晚于结束日期");
        }
    }

    private void validateDate(LocalDate date) {
        if (date != null && (date.getYear() < 1000 || date.getYear() > 9999)) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "日期年份须在 1000 至 9999 之间");
        }
    }
}
