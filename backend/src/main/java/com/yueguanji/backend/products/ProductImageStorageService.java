package com.yueguanji.backend.products;

import com.yueguanji.backend.common.ApiException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ProductImageStorageService {
    private static final long MAX_IMAGE_SIZE = 2L * 1024 * 1024;
    private final Path imageDirectory;

    public ProductImageStorageService(
            @Value("${app.products.image-directory:data/product-images}") String imageDirectory) {
        this.imageDirectory = Path.of(imageDirectory).toAbsolutePath().normalize();
    }

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("PRODUCT_IMAGE_REQUIRED", "请选择一张菜品主图。");
        }
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "PRODUCT_IMAGE_TOO_LARGE", "菜品图片不能超过 2 MB。");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PRODUCT_IMAGE_READ_FAILED", "菜品图片读取失败，请重新选择。");
        }

        String extension = detectExtension(bytes);
        if (extension == null) {
            throw ApiException.badRequest("PRODUCT_IMAGE_FORMAT_INVALID", "菜品图片仅支持 PNG、JPEG 或 WebP 格式。");
        }

        String fileName = UUID.randomUUID() + "." + extension;
        Path target = imageDirectory.resolve(fileName).normalize();
        if (!target.startsWith(imageDirectory)) {
            throw ApiException.badRequest("PRODUCT_IMAGE_PATH_INVALID", "菜品图片路径无效。");
        }

        try {
            Files.createDirectories(imageDirectory);
            Files.write(target, bytes, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "PRODUCT_IMAGE_SAVE_FAILED", "菜品图片保存失败，请稍后重试。");
        }
        return fileName;
    }

    public Resource load(String fileName) {
        if (fileName == null || !fileName.matches("[0-9a-fA-F-]{36}\\.(png|jpg|webp)")) {
            throw ApiException.notFound("PRODUCT_IMAGE_NOT_FOUND", "未找到该菜品图片。");
        }
        Path file = imageDirectory.resolve(fileName).normalize();
        if (!file.startsWith(imageDirectory) || !Files.isRegularFile(file)) {
            throw ApiException.notFound("PRODUCT_IMAGE_NOT_FOUND", "未找到该菜品图片。");
        }
        return new FileSystemResource(file);
    }

    public void delete(String fileName) {
        if (fileName == null || !fileName.matches("[0-9a-fA-F-]{36}\\.(png|jpg|webp)")) {
            throw ApiException.notFound("PRODUCT_IMAGE_NOT_FOUND", "未找到该菜品图片。");
        }
        Path file = imageDirectory.resolve(fileName).normalize();
        if (!file.startsWith(imageDirectory)) throw ApiException.notFound("PRODUCT_IMAGE_NOT_FOUND", "未找到该菜品图片。");
        try {
            Files.deleteIfExists(file);
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "PRODUCT_IMAGE_DELETE_FAILED", "菜品图片清理失败，请稍后重试。");
        }
    }

    public MediaType mediaType(String fileName) {
        if (fileName.endsWith(".png")) return MediaType.IMAGE_PNG;
        if (fileName.endsWith(".webp")) return MediaType.parseMediaType("image/webp");
        return MediaType.IMAGE_JPEG;
    }

    private String detectExtension(byte[] bytes) {
        if (bytes.length >= 8
                && (bytes[0] & 0xff) == 0x89
                && bytes[1] == 0x50 && bytes[2] == 0x4e && bytes[3] == 0x47
                && bytes[4] == 0x0d && bytes[5] == 0x0a && bytes[6] == 0x1a && bytes[7] == 0x0a) {
            return "png";
        }
        if (bytes.length >= 3
                && (bytes[0] & 0xff) == 0xff && (bytes[1] & 0xff) == 0xd8 && (bytes[2] & 0xff) == 0xff) {
            return "jpg";
        }
        if (bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "webp";
        }
        return null;
    }
}
