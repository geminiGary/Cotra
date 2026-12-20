package com.cotra.photo;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.cotra.common.ApiException;
import com.cotra.common.ErrorCode;
import com.cotra.common.TransactionRunner;
import com.cotra.photo.dto.MovePhotosRequest;
import com.cotra.photo.dto.PhotoIdsRequest;
import com.cotra.photo.dto.PhotoOrderRequest;
import com.cotra.photo.dto.PhotoResponse;

@Service
public class PhotoService {

    private static final int MAX_BATCH_SIZE = 50;

    private final TransactionRunner transactionRunner;
    private final PhotoDao photoDao;
    private final PhotoStorageService photoStorageService;

    public PhotoService(TransactionRunner transactionRunner, PhotoDao photoDao,
                        PhotoStorageService photoStorageService) {
        this.transactionRunner = transactionRunner;
        this.photoDao = photoDao;
        this.photoStorageService = photoStorageService;
    }

    /* ---------------- 上传照片 ---------------- */

    public PhotoResponse upload(long currentUserId, long tripId, MultipartFile file,
                                Integer visitId, Integer locationId) throws SQLException {
        int id = validateTripId(tripId);
        validateTarget(visitId, locationId);

        String filePath = photoStorageService.save(id, file);
        try {
            return transactionRunner.execute(conn -> {
                lockTrip(conn, id);
                checkMember(conn, id, currentUserId);
                Integer target = resolveVisit(conn, id, visitId, locationId);
                int photoId = photoDao.insert(conn, id, target, filePath);
                return toResponse(getPhoto(conn, id, photoId));
            });
        } catch (SQLException | RuntimeException ex) {
            // 包括提交失败在内，写入未成功时清除本次上传的文件。
            try {
                photoStorageService.delete(id, filePath);
            } catch (RuntimeException cleanupError) {
                ex.addSuppressed(cleanupError);
            }
            throw ex;
        }
    }

    /* ---------------- 查询旅行照片 ---------------- */

    public List<PhotoResponse> listByTrip(long currentUserId, long tripId, Integer visitId,
                                          Integer locationId, Boolean unclassified) throws SQLException {
        int id = validateTripId(tripId);
        validateTarget(visitId, locationId);
        boolean onlyUnclassified = Boolean.TRUE.equals(unclassified);
        if (onlyUnclassified && (visitId != null || locationId != null)) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "未分类筛选不能同时指定到访或地点");
        }

        return transactionRunner.execute(conn -> {
            checkMember(conn, id, currentUserId);
            if (visitId != null || locationId != null) {
                requireVisits(conn, id, visitId, locationId);
            }
            return toResponseList(photoDao.listByTrip(conn, id, visitId, locationId, onlyUnclassified));
        });
    }

    /* ---------------- 查询单张照片 ---------------- */

    public PhotoResponse getById(long currentUserId, long tripId,
                                 int photoId) throws SQLException {
        int id = validateTripId(tripId);
        validatePhotoId(photoId);

        return transactionRunner.execute(conn -> {

            checkMember(conn, id, currentUserId);

            return toResponse(getPhoto(conn, id, photoId));
        });
    }

    /* ---------------- 读取照片文件 ---------------- */

    public PhotoFile loadFile(long currentUserId, long tripId, int photoId) throws SQLException {
        int id = validateTripId(tripId);
        validatePhotoId(photoId);

        Photo photo = transactionRunner.execute(conn -> {

            checkMember(conn, id, currentUserId);

            return getPhoto(conn, id, photoId);
        });

        Resource resource =
                photoStorageService.load(id, photo.getFilePath());

        return new PhotoFile(resource, contentType(photo.getFilePath()));
    }

    /* ---------------- 保存整趟旅行的照片顺序 ---------------- */

    public void updateOrder(long currentUserId, long tripId, PhotoOrderRequest request) throws SQLException {
        int id = validateTripId(tripId);
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_INPUT);
        }
        List<Integer> original = request.getOriginalPhotoIds();
        List<Integer> ordered = request.getPhotoIds();
        // 排序需要全量编号，不受移动或删除时的 50 张上限影响。
        Set<Integer> originalIds = validatePhotoIds(original);
        if (!originalIds.equals(validatePhotoIds(ordered))) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "排序前后必须包含相同的照片");
        }

        transactionRunner.executeWithoutResult(conn -> {
            lockTrip(conn, id);
            checkMember(conn, id, currentUserId);
            if (!original.equals(photoDao.listOrderedIds(conn, id))) {
                throw new ApiException(ErrorCode.CONFLICT, "照片或顺序已发生变化，请刷新后重新排序");
            }
            photoDao.updateOrder(conn, id, ordered);
        });
    }

    /* ---------------- 移动照片分类 ---------------- */

    public List<PhotoResponse> move(long currentUserId, long tripId,
                                    MovePhotosRequest request) throws SQLException {
        int id = validateTripId(tripId);

        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_INPUT);
        }

        List<Integer> photoIds = normalizePhotoIds(request.getPhotoIds());
        Integer visitId = request.getVisitId();
        Integer locationId = request.getLocationId();
        validateTarget(visitId, locationId);

        return transactionRunner.execute(conn -> {

            lockTrip(conn, id);

            checkMember(conn, id, currentUserId);

            Integer target = resolveVisit(conn, id, visitId, locationId);
            requirePhotos(conn, id, photoIds);
            photoDao.movePhotos(conn, id, photoIds, target);

            return toResponseList(photoDao.findByIds(conn, id, photoIds));
        });
    }

    /* ---------------- 删除单张照片 ---------------- */

    public void delete(long currentUserId, long tripId, int photoId) throws SQLException {

        validatePhotoId(photoId);

        deletePhotos(currentUserId, tripId, new PhotoIdsRequest(List.of(photoId)));
    }

    /* ---------------- 批量删除照片 ---------------- */

    public void deleteBatch(long currentUserId, long tripId,
                            PhotoIdsRequest request) throws SQLException {

        deletePhotos(currentUserId, tripId, request);
    }

    private void deletePhotos(long currentUserId, long tripId,
                              PhotoIdsRequest request) throws SQLException {

        int id = validateTripId(tripId);

        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_INPUT);
        }

        List<Integer> photoIds = normalizePhotoIds(request.getPhotoIds());

        List<String> filePaths = transactionRunner.execute(conn -> {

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

        // TransactionRunner 返回时数据库已提交，此时再删除文件。
        for (String filePath : filePaths) {
            photoStorageService.delete(id, filePath);
        }
    }

    /* ---------------- 内部辅助方法 ---------------- */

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

    private void validateTarget(Integer visitId, Integer locationId) {
        if (visitId != null && locationId != null) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "到访编号和地点编号只能指定一个");
        }
        if (visitId != null && visitId <= 0) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "到访编号不合法");
        }

        if (locationId != null && locationId <= 0) {
            throw new ApiException(
                    ErrorCode.INVALID_INPUT, "地点编号不合法"
            );
        }
    }

    private List<Integer> normalizePhotoIds(List<Integer> photoIds) {
        if (photoIds != null && photoIds.size() > MAX_BATCH_SIZE) {
            throw new ApiException(
                    ErrorCode.INVALID_INPUT, "一次最多处理50张照片"
            );
        }
        validatePhotoIds(photoIds);
        return new ArrayList<>(photoIds);
    }

    private Set<Integer> validatePhotoIds(List<Integer> photoIds) {
        if (photoIds == null || photoIds.isEmpty()) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "照片编号不能为空");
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

        return uniqueIds;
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

    private List<Integer> requireVisits(Connection conn, int tripId, Integer visitId, Integer locationId)
            throws SQLException {
        List<Integer> ids = photoDao.findVisitIds(conn, tripId, visitId, locationId);
        if (ids.isEmpty()) {
            throw new ApiException(ErrorCode.NOT_FOUND, "该旅行中没有对应的到访记录");
        }
        return ids;
    }

    private Integer resolveVisit(Connection conn, int tripId, Integer visitId, Integer locationId)
            throws SQLException {
        if (visitId == null && locationId == null) {
            return null;
        }
        List<Integer> ids = requireVisits(conn, tripId, visitId, locationId);
        if (ids.size() > 1) {
            throw new ApiException(ErrorCode.CONFLICT, "该地点有多次到访，请指定 visitId");
        }
        return ids.get(0);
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
                photo.getVisitId(),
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
