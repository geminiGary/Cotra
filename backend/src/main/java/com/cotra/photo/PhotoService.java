package com.cotra.photo;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.sql.DataSource;

import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.cotra.common.ApiException;
import com.cotra.common.ErrorCode;
import com.cotra.photo.dto.MovePhotosRequest;
import com.cotra.photo.dto.PhotoIdsRequest;
import com.cotra.photo.dto.PhotoResponse;

@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class PhotoService {

    private static final int MAX_BATCH_SIZE = 50;

    private final JdbcTemplate jdbcTemplate;
    private final PhotoDao photoDao;
    private final PhotoStorageService photoStorageService;

    public PhotoService(DataSource dataSource, PhotoDao photoDao,
                        PhotoStorageService photoStorageService) {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
        this.photoDao = photoDao;
        this.photoStorageService = photoStorageService;
    }

    /* ---------------- 上传照片 ---------------- */

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PhotoResponse upload(Long currentUserId, long tripId,
                                MultipartFile file, Integer locationId) {

        checkLogin(currentUserId);

        int id = validateTripId(tripId);
        validateLocationId(locationId);

        // 先落盘，数据库失败时再删掉文件，避免留下无主图片
        String filePath = photoStorageService.save(id, file);

        try {
            return jdbcTemplate.execute((Connection conn) -> {

                lockTrip(conn, id);

                checkMember(conn, id, currentUserId);

                if (locationId != null) {
                    checkTripLocation(conn, id, locationId);
                }

                int photoId = photoDao.insert(
                        conn,
                        new Photo(id, locationId, filePath)
                );

                if (locationId != null) {
                    photoDao.movePhotos(
                            conn, id, List.of(photoId), locationId
                    );
                }

                return toResponse(photoDao.findById(conn, id, photoId));
            });

        } catch (RuntimeException e) {
            photoStorageService.delete(id, filePath);
            throw e;
        }
    }

    /* ---------------- 查询旅行照片 ---------------- */

    public List<PhotoResponse> listByTrip(Long currentUserId, long tripId,
                                          Integer locationId,
                                          Boolean unclassified) {

        checkLogin(currentUserId);

        int id = validateTripId(tripId);
        validateLocationId(locationId);

        boolean onlyUnclassified = Boolean.TRUE.equals(unclassified);

        if (onlyUnclassified && locationId != null) {
            throw new ApiException(
                    ErrorCode.INVALID_INPUT, "不能同时按地点和未分类筛选"
            );
        }

        return jdbcTemplate.execute((Connection conn) -> {

            checkMember(conn, id, currentUserId);

            List<Photo> photos;

            if (onlyUnclassified) {
                photos = photoDao.findUnclassified(conn, id);

            } else if (locationId != null) {
                checkTripLocation(conn, id, locationId);
                photos = photoDao.findByLocationId(conn, id, locationId);

            } else {
                photos = photoDao.findByTripId(conn, id);
            }

            return toResponseList(photos);
        });
    }

    /* ---------------- 查询单张照片 ---------------- */

    public PhotoResponse getById(Long currentUserId, long tripId,
                                 int photoId) {

        checkLogin(currentUserId);

        int id = validateTripId(tripId);
        validatePhotoId(photoId);

        return jdbcTemplate.execute((Connection conn) -> {

            checkMember(conn, id, currentUserId);

            return toResponse(getPhoto(conn, id, photoId));
        });
    }

    /* ---------------- 读取照片文件 ---------------- */

    public PhotoFile loadFile(Long currentUserId, long tripId, int photoId) {

        checkLogin(currentUserId);

        int id = validateTripId(tripId);
        validatePhotoId(photoId);

        Photo photo = jdbcTemplate.execute((Connection conn) -> {

            checkMember(conn, id, currentUserId);

            return getPhoto(conn, id, photoId);
        });

        Resource resource =
                photoStorageService.load(id, photo.getFilePath());

        return new PhotoFile(resource, contentType(photo.getFilePath()));
    }

    /* ---------------- 移动照片分类 ---------------- */

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<PhotoResponse> move(Long currentUserId, long tripId,
                                    MovePhotosRequest request) {

        checkLogin(currentUserId);

        int id = validateTripId(tripId);

        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_INPUT);
        }

        List<Integer> photoIds = normalizePhotoIds(request.getPhotoIds());
        Integer locationId = request.getLocationId();
        validateLocationId(locationId);

        return jdbcTemplate.execute((Connection conn) -> {

            lockTrip(conn, id);

            checkMember(conn, id, currentUserId);

            if (locationId != null) {
                checkTripLocation(conn, id, locationId);
            }

            requirePhotos(conn, id, photoIds);

            photoDao.movePhotos(conn, id, photoIds, locationId);

            return toResponseList(photoDao.findByIds(conn, id, photoIds));
        });
    }

    /* ---------------- 删除单张照片 ---------------- */

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void delete(Long currentUserId, long tripId, int photoId) {

        checkLogin(currentUserId);
        validatePhotoId(photoId);

        PhotoIdsRequest request = new PhotoIdsRequest();
        request.setPhotoIds(List.of(photoId));
        deletePhotos(currentUserId, tripId, request);
    }

    /* ---------------- 批量删除照片 ---------------- */

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteBatch(Long currentUserId, long tripId,
                            PhotoIdsRequest request) {

        checkLogin(currentUserId);
        deletePhotos(currentUserId, tripId, request);
    }

    private void deletePhotos(Long currentUserId, long tripId,
                              PhotoIdsRequest request) {

        int id = validateTripId(tripId);

        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_INPUT);
        }

        List<Integer> photoIds = normalizePhotoIds(request.getPhotoIds());

        List<String> filePaths = jdbcTemplate.execute((Connection conn) -> {

            lockTrip(conn, id);

            checkMember(conn, id, currentUserId);

            List<Photo> photos = requirePhotos(conn, id, photoIds);

            int deleted = photoDao.deleteByIds(conn, id, photoIds);

            if (deleted != photoIds.size()) {
                throw new ApiException(
                        ErrorCode.CONFLICT, "照片状态发生变化，请刷新后重试"
                );
            }

            List<String> paths = new ArrayList<>();

            for (Photo photo : photos) {
                paths.add(photo.getFilePath());
            }

            return paths;
        });

        // 等事务提交成功后再删文件，避免回滚后图片已经丢失
        deleteFilesAfterCommit(id, filePaths);
    }

    private void deleteFilesAfterCommit(int tripId, List<String> filePaths) {

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            deleteStoredFiles(tripId, filePaths);
                        }
                    }
            );
            return;
        }

        deleteStoredFiles(tripId, filePaths);
    }

    private void deleteStoredFiles(int tripId, List<String> filePaths) {

        if (filePaths == null || filePaths.isEmpty()) {
            return;
        }

        for (String filePath : filePaths) {
            photoStorageService.delete(tripId, filePath);
        }
    }

    /* ---------------- 内部辅助方法 ---------------- */

    private void checkLogin(Long currentUserId) {

        if (currentUserId == null) {
            throw new ApiException(ErrorCode.UNAUTHENTICATED);
        }
    }

    private int validateTripId(long tripId) {

        if (tripId <= 0 || tripId > Integer.MAX_VALUE) {
            throw new ApiException(
                    ErrorCode.INVALID_INPUT, "旅行编号不合法"
            );
        }

        return (int) tripId;
    }

    private void validatePhotoId(int photoId) {

        if (photoId <= 0) {
            throw new ApiException(
                    ErrorCode.INVALID_INPUT, "照片编号不合法"
            );
        }
    }

    private void validateLocationId(Integer locationId) {

        if (locationId != null && locationId <= 0) {
            throw new ApiException(
                    ErrorCode.INVALID_INPUT, "地点编号不合法"
            );
        }
    }

    private List<Integer> normalizePhotoIds(List<Integer> photoIds) {

        if (photoIds == null || photoIds.isEmpty()) {
            throw new ApiException(
                    ErrorCode.INVALID_INPUT, "照片编号不能为空"
            );
        }

        if (photoIds.size() > MAX_BATCH_SIZE) {
            throw new ApiException(
                    ErrorCode.INVALID_INPUT, "一次最多处理50张照片"
            );
        }

        Set<Integer> uniqueIds = new HashSet<>();

        for (Integer photoId : photoIds) {

            if (photoId == null || photoId <= 0) {
                throw new ApiException(
                        ErrorCode.INVALID_INPUT, "照片编号不合法"
                );
            }

            if (!uniqueIds.add(photoId)) {
                throw new ApiException(
                        ErrorCode.INVALID_INPUT, "照片编号不能重复"
                );
            }
        }

        return new ArrayList<>(photoIds);
    }

    private void lockTrip(Connection conn, int tripId)
            throws SQLException {

        if (!photoDao.lockTrip(conn, tripId)) {
            throw new ApiException(
                    ErrorCode.NOT_FOUND, "旅行不存在"
            );
        }
    }

    private void checkMember(Connection conn, int tripId,
                             long currentUserId) throws SQLException {

        if (!photoDao.isActiveMember(conn, tripId, currentUserId)) {
            throw new ApiException(
                    ErrorCode.FORBIDDEN, "当前用户不是该旅行的成员"
            );
        }
    }

    private void checkTripLocation(Connection conn, int tripId,
                                   int locationId) throws SQLException {

        if (!photoDao.existsTripLocation(conn, tripId, locationId)) {
            throw new ApiException(
                    ErrorCode.NOT_FOUND, "该地点尚未加入本次旅行"
            );
        }
    }

    private Photo getPhoto(Connection conn, int tripId, int photoId)
            throws SQLException {

        Photo photo = photoDao.findById(conn, tripId, photoId);

        if (photo == null) {
            throw new ApiException(
                    ErrorCode.NOT_FOUND, "照片不存在"
            );
        }

        return photo;
    }

    private List<Photo> requirePhotos(Connection conn, int tripId,
                                      List<Integer> photoIds)
            throws SQLException {

        List<Photo> photos = photoDao.findByIds(conn, tripId, photoIds);

        if (photos.size() != photoIds.size()) {
            throw new ApiException(
                    ErrorCode.NOT_FOUND, "部分照片不存在"
            );
        }

        return photos;
    }

    private List<PhotoResponse> toResponseList(List<Photo> photos) {

        List<PhotoResponse> responses = new ArrayList<>();

        for (Photo photo : photos) {
            responses.add(toResponse(photo));
        }

        return responses;
    }

    private PhotoResponse toResponse(Photo photo) {

        return new PhotoResponse(
                photo.getPhotoId(),
                photo.getTripId(),
                photo.getLocationId(),
                photo.getUploadedAt(),
                "/api/trips/" + photo.getTripId()
                        + "/photos/" + photo.getPhotoId()
                        + "/file"
        );
    }

    private String contentType(String filePath) {

        if (filePath != null && filePath.toLowerCase().endsWith(".png")) {
            return "image/png";
        }

        return "image/jpeg";
    }

    public record PhotoFile(Resource resource, String contentType) {}
}
