package com.cotra.photo;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Iterator;
import java.util.UUID;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.cotra.common.ApiException;
import com.cotra.common.ErrorCode;

@Service
public class PhotoStorageService {

    private static final int MAX_FILE_SIZE = 10 * 1024 * 1024;
    private static final long MAX_PIXELS = 25_000_000L;

    private final Path rootPath;

    public PhotoStorageService(
            @Value("${photo.storage-path:uploads}") String storagePath) {

        this.rootPath = Path.of(storagePath)
                .toAbsolutePath()
                .normalize();
    }



    /* ---------------- 保存 ---------------- */
    public String save(int tripId, MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new ApiException(
                    ErrorCode.INVALID_INPUT, "上传图片不能为空"
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ApiException(
                    ErrorCode.PAYLOAD_TOO_LARGE, "单张图片不能超过10MB"
            );
        }

        try {
            byte[] bytes;

            try (InputStream input = file.getInputStream()) {
                bytes = input.readNBytes(MAX_FILE_SIZE + 1);
            }

            if (bytes.length > MAX_FILE_SIZE) {
                throw new ApiException(
                        ErrorCode.PAYLOAD_TOO_LARGE, "单张图片不能超过10MB"
                );
            }

            String extension = validateImage(bytes);
            String fileName = UUID.randomUUID() + extension;

            String relativePath = "photos/" + tripId + "/" + fileName;

            Path targetPath = resolvePath(tripId, relativePath);

            Files.createDirectories(targetPath.getParent());

            //先写入临时文件，避免保存不完整的图片
            Path tempPath = Files.createTempFile(
                    targetPath.getParent(), "upload-", ".tmp"
            );

            try {
                Files.write(tempPath, bytes);
                Files.move(tempPath, targetPath);
            } finally {
                Files.deleteIfExists(tempPath);
            }

            return relativePath;

        } catch (IOException e) {
            throw new UncheckedIOException("图片保存失败", e);
        }
    }



    /* ---------------- 读取 ---------------- */
    public Resource load(int tripId, String filePath) {

        Path path = resolvePath(tripId, filePath);

        try {
            BasicFileAttributes attrs = Files.readAttributes(
                    path,
                    BasicFileAttributes.class,
                    LinkOption.NOFOLLOW_LINKS
            );

            if (!attrs.isRegularFile()) {
                throw new ApiException(
                        ErrorCode.NOT_FOUND, "图片不存在"
                );
            }

            return new FileSystemResource(path);

        } catch (NoSuchFileException e) {
            throw new ApiException(
                    ErrorCode.NOT_FOUND, "图片不存在"
            );
        } catch (IOException e) {
            throw new UncheckedIOException("图片读取失败", e);
        }
    }





    /* ---------------- 删除 ---------------- */
    public boolean delete(int tripId, String filePath) {

        Path path = resolvePath(tripId, filePath);

        try {
            return Files.deleteIfExists(path);

        } catch (IOException e) {
            throw new UncheckedIOException("图片删除失败", e);
        }
    }





    /* ---------------- 校验 ---------------- */

    // 根据图片实际内容判断格式
    private String validateImage(byte[] bytes) {

        try (ImageInputStream input = new MemoryCacheImageInputStream(
                new ByteArrayInputStream(bytes))) {

            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);

            if (!readers.hasNext()) {
                throw new ApiException(
                        ErrorCode.INVALID_INPUT, "无效的图片文件"
                );
            }

            ImageReader reader = readers.next();

            try {
                reader.setInput(input, true, true);

                String format = reader.getFormatName();

                String extension;

                if ("JPEG".equalsIgnoreCase(format)) {
                    extension = ".jpg";
                } else if ("PNG".equalsIgnoreCase(format)) {
                    extension = ".png";
                } else {
                    throw new ApiException(
                            ErrorCode.INVALID_INPUT,
                            "仅支持JPG、JPEG和PNG格式的图片"
                    );
                }

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if ((long) width * height > MAX_PIXELS) {
                    throw new ApiException(
                            ErrorCode.INVALID_INPUT, "图片分辨率过大"
                    );
                }

                reader.read(0).flush();

                return extension;

            } finally {
                reader.dispose();
            }

        } catch (IOException e) {
            throw new ApiException(
                    ErrorCode.INVALID_INPUT, "图片已损坏或格式不正确"
            );
        }
    }

    //限制文件操作范围为当前旅行的图片目录
    private Path resolvePath(int tripId, String filePath) {

        if (tripId <= 0 || filePath == null || filePath.isBlank()) {
            throw new ApiException(
                    ErrorCode.INVALID_INPUT, "无效的图片路径"
            );
        }

        Path photosPath = rootPath.resolve("photos");

        Path tripPath = photosPath.resolve(String.valueOf(tripId));

        Path relativePath = Path.of(filePath);

        if (relativePath.isAbsolute()) {
            throw new ApiException(
                    ErrorCode.INVALID_INPUT, "非法的图片路径"
            );
        }

        Path targetPath = rootPath.resolve(relativePath).normalize();

        if (!tripPath.equals(targetPath.getParent())
                || Files.isSymbolicLink(photosPath)
                || Files.isSymbolicLink(tripPath)
                || Files.isSymbolicLink(targetPath)) {

            throw new ApiException(
                    ErrorCode.INVALID_INPUT, "非法的图片路径"
            );
        }

        return targetPath;
    }
}
