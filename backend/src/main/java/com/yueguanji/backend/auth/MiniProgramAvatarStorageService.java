package com.yueguanji.backend.auth;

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
public class MiniProgramAvatarStorageService {
    private static final long MAX_AVATAR_SIZE = 2L * 1024 * 1024;
    private final Path avatarDirectory;

    public MiniProgramAvatarStorageService(
            @Value("${app.mini-program.avatar-directory:data/mini-program-avatars}") String avatarDirectory) {
        this.avatarDirectory = Path.of(avatarDirectory).toAbsolutePath().normalize();
    }

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("AVATAR_REQUIRED", "请选择一张头像图片。");
        }
        if (file.getSize() > MAX_AVATAR_SIZE) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "AVATAR_TOO_LARGE", "头像图片不能超过 2 MB。");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "AVATAR_READ_FAILED", "头像文件读取失败，请重新选择。");
        }

        String extension = detectExtension(bytes);
        if (extension == null) {
            throw ApiException.badRequest("AVATAR_FORMAT_INVALID", "头像仅支持 PNG、JPEG 或 WebP 图片。");
        }

        String fileName = UUID.randomUUID() + "." + extension;
        Path target = avatarDirectory.resolve(fileName).normalize();
        if (!target.startsWith(avatarDirectory)) {
            throw ApiException.badRequest("AVATAR_PATH_INVALID", "头像文件路径无效。");
        }

        try {
            Files.createDirectories(avatarDirectory);
            Files.write(target, bytes, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "AVATAR_SAVE_FAILED", "头像保存失败，请稍后重试。");
        }
        return fileName;
    }

    public Resource load(String fileName) {
        if (fileName == null || !fileName.matches("[0-9a-fA-F-]{36}\\.(png|jpg|webp)")) {
            throw ApiException.notFound("AVATAR_NOT_FOUND", "未找到该头像。");
        }
        Path file = avatarDirectory.resolve(fileName).normalize();
        if (!file.startsWith(avatarDirectory) || !Files.isRegularFile(file)) {
            throw ApiException.notFound("AVATAR_NOT_FOUND", "未找到该头像。");
        }
        return new FileSystemResource(file);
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
