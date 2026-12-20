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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.cotra.auth.LoginUser;
import com.cotra.photo.PhotoService.PhotoFile;
import com.cotra.photo.dto.MovePhotosRequest;
import com.cotra.photo.dto.PhotoIdsRequest;
import com.cotra.photo.dto.PhotoOrderRequest;
import com.cotra.photo.dto.PhotoResponse;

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
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(name = "visitId", required = false) Integer visitId,
            @RequestParam(name = "locationId", required = false)
            Integer locationId) throws SQLException {

        PhotoResponse response = photoService.upload(
                currentUserId,
                tripId,
                file,
                visitId,
                locationId
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }//上传一张照片，可指定到访记录

    @GetMapping("/api/trips/{tripId}/photos")
    public ResponseEntity<List<PhotoResponse>> listByTrip(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId,
            @RequestParam(name = "visitId", required = false) Integer visitId,
            @RequestParam(name = "locationId", required = false)
            Integer locationId,
            @RequestParam(name = "unclassified", required = false)
            Boolean unclassified) throws SQLException {

        return ResponseEntity.ok(
                photoService.listByTrip(
                        currentUserId,
                        tripId,
                        visitId,
                        locationId,
                        unclassified
                )
        );
    }//查询一个行程的照片，可按到访、地点或未分类筛选

    @GetMapping("/api/trips/{tripId}/photos/{photoId}")
    public ResponseEntity<PhotoResponse> getById(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId,
            @PathVariable("photoId") int photoId) throws SQLException {

        return ResponseEntity.ok(
                photoService.getById(
                        currentUserId,
                        tripId,
                        photoId
                )
        );
    }//查询某张照片信息

    @GetMapping("/api/trips/{tripId}/photos/{photoId}/file")
    public ResponseEntity<Resource> loadFile(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId,
            @PathVariable("photoId") int photoId) throws SQLException {

        PhotoFile photoFile = photoService.loadFile(
                currentUserId,
                tripId,
                photoId
        );

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photoFile.contentType()))
                .body(photoFile.resource());
    }//读取照片文件内容

    @PutMapping("/api/trips/{tripId}/photos/order")
    public ResponseEntity<Void> updateOrder(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId,
            @RequestBody PhotoOrderRequest body) throws SQLException {
        photoService.updateOrder(currentUserId, tripId, body);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/trips/{tripId}/photos/move")
    public ResponseEntity<List<PhotoResponse>> move(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId,
            @RequestBody MovePhotosRequest body) throws SQLException {

        return ResponseEntity.ok(
                photoService.move(
                        currentUserId,
                        tripId,
                        body
                )
        );
    }//批量移动到某次到访或移回旅行相册

    @DeleteMapping("/api/trips/{tripId}/photos/{photoId}")
    public ResponseEntity<Void> delete(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId,
            @PathVariable("photoId") int photoId) throws SQLException {

        photoService.delete(currentUserId, tripId, photoId);

        return ResponseEntity.noContent().build();
    }//删除某张照片

    @PostMapping("/api/trips/{tripId}/photos/delete")
    public ResponseEntity<Void> deleteBatch(
            @LoginUser long currentUserId,
            @PathVariable("tripId") long tripId,
            @RequestBody PhotoIdsRequest body) throws SQLException {

        photoService.deleteBatch(currentUserId, tripId, body);

        return ResponseEntity.noContent().build();
    }//批量删除照片

}
