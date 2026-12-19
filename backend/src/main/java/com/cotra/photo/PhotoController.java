package com.cotra.photo;

import java.sql.SQLException;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.cotra.photo.PhotoService.PhotoFile;
import com.cotra.photo.dto.MovePhotosRequest;
import com.cotra.photo.dto.PhotoIdsRequest;
import com.cotra.photo.dto.PhotoResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@RestController
public class PhotoController {

    private final PhotoService photoService;

    public PhotoController(PhotoService photoService) {
        this.photoService = photoService;
    }

    @PostMapping(
            value = "/api/trips/{tripId}/photos",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<PhotoResponse> upload(
            @PathVariable("tripId") long tripId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(name = "locationId", required = false)
            Integer locationId,
            HttpServletRequest request) throws SQLException {

        PhotoResponse response = photoService.upload(
                currentUserId(request),
                tripId,
                file,
                locationId
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }//上传一张旅行照片，locationId 可选

    @GetMapping("/api/trips/{tripId}/photos")
    public ResponseEntity<List<PhotoResponse>> listByTrip(
            @PathVariable("tripId") long tripId,
            @RequestParam(name = "locationId", required = false)
            Integer locationId,
            @RequestParam(name = "unclassified", required = false)
            Boolean unclassified,
            HttpServletRequest request) throws SQLException {

        return ResponseEntity.ok(
                photoService.listByTrip(
                        currentUserId(request),
                        tripId,
                        locationId,
                        unclassified
                )
        );
    }//查询一个行程的照片，可按地点或未分类筛选

    @GetMapping("/api/trips/{tripId}/photos/{photoId}")
    public ResponseEntity<PhotoResponse> getById(
            @PathVariable("tripId") long tripId,
            @PathVariable("photoId") int photoId,
            HttpServletRequest request) throws SQLException {

        return ResponseEntity.ok(
                photoService.getById(
                        currentUserId(request),
                        tripId,
                        photoId
                )
        );
    }//查询某张照片信息

    @GetMapping("/api/trips/{tripId}/photos/{photoId}/file")
    public ResponseEntity<Resource> loadFile(
            @PathVariable("tripId") long tripId,
            @PathVariable("photoId") int photoId,
            HttpServletRequest request) throws SQLException {

        PhotoFile photoFile = photoService.loadFile(
                currentUserId(request),
                tripId,
                photoId
        );

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photoFile.contentType()))
                .body(photoFile.resource());
    }//读取照片文件内容

    @PostMapping("/api/trips/{tripId}/photos/move")
    public ResponseEntity<List<PhotoResponse>> move(
            @PathVariable("tripId") long tripId,
            @RequestBody MovePhotosRequest body,
            HttpServletRequest request) throws SQLException {

        return ResponseEntity.ok(
                photoService.move(
                        currentUserId(request),
                        tripId,
                        body
                )
        );
    }//批量移动照片到某个地点，或转为未分类

    @DeleteMapping("/api/trips/{tripId}/photos/{photoId}")
    public ResponseEntity<Void> delete(
            @PathVariable("tripId") long tripId,
            @PathVariable("photoId") int photoId,
            HttpServletRequest request) throws SQLException {

        photoService.delete(currentUserId(request), tripId, photoId);

        return ResponseEntity.noContent().build();
    }//删除某张照片

    @PostMapping("/api/trips/{tripId}/photos/delete")
    public ResponseEntity<Void> deleteBatch(
            @PathVariable("tripId") long tripId,
            @RequestBody PhotoIdsRequest body,
            HttpServletRequest request) throws SQLException {

        photoService.deleteBatch(currentUserId(request), tripId, body);

        return ResponseEntity.noContent().build();
    }//批量删除照片

    private Long currentUserId(HttpServletRequest request) {

        HttpSession session = request.getSession(false);

        if (session == null) {
            return null;
        }

        Object userId = session.getAttribute("userId");

        if (userId instanceof Long id) {
            return id;
        }

        return null;
    }
}
