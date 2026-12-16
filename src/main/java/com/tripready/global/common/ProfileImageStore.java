package com.tripready.global.common;

import com.tripready.global.exception.CustomException;
import com.tripready.global.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * 프로필 사진을 로컬 폴더에 UUID 파일명으로 저장하고, DB에 넣을 접근 경로(/uploads/profile/xxx.png)를 돌려줍니다.
 * 파일 이름(확장자)은 믿지 않고, 파일 앞부분 내용으로 진짜 이미지 종류를 판단합니다.
 * (예: 이름은 .png 인데 내용은 JPG인 사진도 정상 저장, 이름만 .png 인 텍스트 파일은 거부)
 */
@Slf4j
@Component
public class ProfileImageStore {

    public static final String URL_PREFIX = "/uploads/profile/";
    public static final String DEFAULT_IMAGE = "/images/default-profile.png";

    private final Path baseDir;

    public ProfileImageStore(@Value("${app.upload.profile-dir}") String profileDir) {
        this.baseDir = Path.of(profileDir).toAbsolutePath().normalize();
    }

    public Path getBaseDir() {
        return baseDir;
    }

    /** 파일이 비어 있으면 null(=기본 이미지 사용)을 돌려줍니다. */
    public String save(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        String ext = detectImageType(file);   // 실제 내용 기준: jpg / png / gif / webp
        if (ext == null) {
            throw new CustomException(ErrorCode.INVALID_IMAGE);
        }

        String storedName = UUID.randomUUID() + "." + ext;
        try {
            Files.createDirectories(baseDir);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, baseDir.resolve(storedName), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            log.error("프로필 사진 저장 실패", e);
            throw new CustomException(ErrorCode.FILE_SAVE_FAILED);
        }
        return URL_PREFIX + storedName;
    }

    /** DB 저장 실패 등으로 되돌릴 때, 또는 사진을 바꿀 때 이전 파일 삭제용 */
    public void delete(String imageUrl) {
        if (imageUrl == null || !imageUrl.startsWith(URL_PREFIX)) {
            return;
        }
        Path target = baseDir.resolve(imageUrl.substring(URL_PREFIX.length())).normalize();
        if (!target.startsWith(baseDir)) {
            return; // 경로 조작 방지
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            log.warn("프로필 사진 삭제 실패: {}", target, e);
        }
    }

    /** 파일 앞부분(매직 넘버)으로 이미지 종류를 알아냅니다. 이미지가 아니면 null */
    private String detectImageType(MultipartFile file) {
        byte[] h;
        try (InputStream in = file.getInputStream()) {
            h = in.readNBytes(12);
        } catch (IOException e) {
            return null;
        }
        if (startsWith(h, 0xFF, 0xD8, 0xFF)) return "jpg";
        if (startsWith(h, 0x89, 'P', 'N', 'G')) return "png";
        if (startsWith(h, 'G', 'I', 'F', '8')) return "gif";
        if (startsWith(h, 'R', 'I', 'F', 'F') && h.length >= 12
                && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P') return "webp";
        return null;
    }

    private boolean startsWith(byte[] head, int... signature) {
        if (head.length < signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if ((head[i] & 0xFF) != signature[i]) {
                return false;
            }
        }
        return true;
    }
}