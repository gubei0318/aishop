package com.aishop.module.media;

import com.aishop.common.BusinessException;
import com.aishop.common.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;

@Service
public class MediaService {
    private static final Set<String> ALLOWED_EXT = Set.of("png", "jpg", "jpeg", "webp");

    private final Path localRoot;
    private final String publicPrefix;

    public MediaService(
            @Value("${aishop.storage.local-root:./data/uploads}") String localRoot,
            @Value("${aishop.storage.public-prefix:/api/v1/public/assets}") String publicPrefix) {
        this.localRoot = Paths.get(localRoot).toAbsolutePath().normalize();
        this.publicPrefix = publicPrefix.endsWith("/") ? publicPrefix.substring(0, publicPrefix.length() - 1) : publicPrefix;
    }

    public String saveImage(MultipartFile file, String subDir, long maxBytes) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择要上传的图片文件", 400);
        }
        if (file.getSize() > maxBytes) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "图片文件超过允许的大小限制", 400);
        }
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dot = original.lastIndexOf('.');
        String ext = dot >= 0 ? original.substring(dot + 1).toLowerCase() : "";
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "仅支持 PNG、JPG、JPEG、WebP 格式图片", 400);
        }
        try {
            byte[] bytes = file.getBytes();
            if (!matchesImageMagicBytes(bytes)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的图片文件内容（魔数校验失败）", 400);
            }
            String safeDir = subDir.replaceAll("[^a-zA-Z0-9_-]", "");
            String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
            Path targetDir = localRoot.resolve(safeDir).normalize();
            if (!targetDir.startsWith(localRoot)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "非法目录", 400);
            }
            Files.createDirectories(targetDir);
            Path target = targetDir.resolve(filename).normalize();
            Files.write(target, bytes);
            return publicPrefix + "/" + safeDir + "/" + filename;
        } catch (BusinessException be) {
            throw be;
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "保存上传文件失败", 500);
        }
    }

    public Resource loadAsset(String relativePath) {
        if (relativePath == null || relativePath.isBlank() || relativePath.contains("..") || relativePath.contains("\\")) {
            return null;
        }
        String cleaned = relativePath.startsWith("/") ? relativePath.substring(1) : relativePath;
        Path fsPath = localRoot.resolve(cleaned).normalize();
        if (fsPath.startsWith(localRoot) && Files.isRegularFile(fsPath)) {
            return new FileSystemResource(fsPath);
        }
        ClassPathResource cp = new ClassPathResource("static-assets/" + cleaned);
        if (cp.exists() && cp.isReadable()) {
            return cp;
        }
        return null;
    }

    public MediaType resolveMediaType(String path) {
        String lower = path.toLowerCase();
        if (lower.endsWith(".svg")) return MediaType.valueOf("image/svg+xml");
        if (lower.endsWith(".png")) return MediaType.IMAGE_PNG;
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return MediaType.IMAGE_JPEG;
        if (lower.endsWith(".webp")) return MediaType.valueOf("image/webp");
        return MediaType.APPLICATION_OCTET_STREAM;
    }

    static boolean matchesImageMagicBytes(byte[] bytes) {
        if (bytes == null || bytes.length < 12) return false;
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if ((bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47
                && bytes[4] == 0x0D && bytes[5] == 0x0A && bytes[6] == 0x1A && bytes[7] == 0x0A) {
            return true;
        }
        // JPEG: FF D8 FF
        if ((bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return true;
        }
        // WebP: RIFF....WEBP
        if (bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return true;
        }
        return false;
    }
}
