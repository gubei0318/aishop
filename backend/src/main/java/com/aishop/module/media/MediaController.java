package com.aishop.module.media;

import com.aishop.common.Result;
import com.aishop.module.system.OperLog;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
public class MediaController {
    private static final long MAX_ADMIN_MEDIA_BYTES = 2 * 1024 * 1024L;

    private final MediaService mediaService;

    public MediaController(MediaService mediaService) {
        this.mediaService = mediaService;
    }

    @GetMapping("/api/v1/public/assets/**")
    public ResponseEntity<Resource> serveAsset(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String prefix = "/api/v1/public/assets/";
        int idx = uri.indexOf(prefix);
        if (idx < 0) return ResponseEntity.notFound().build();
        String relPath = uri.substring(idx + prefix.length());
        Resource res = mediaService.loadAsset(relPath);
        if (res == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok()
                .contentType(mediaService.resolveMediaType(relPath))
                .cacheControl(CacheControl.noCache().cachePublic())
                .header("Cross-Origin-Resource-Policy", "same-origin")
                .header("X-Content-Type-Options", "nosniff")
                .body(res);
    }

    @PostMapping("/api/v1/admin/media/upload")
    @PreAuthorize("@ss.hasPermi('product:edit')")
    @OperLog(title = "媒体上传", businessType = "INSERT")
    public Result<Map<String, String>> uploadAdminMedia(@RequestParam("file") MultipartFile file) {
        String url = mediaService.saveImage(file, "media", MAX_ADMIN_MEDIA_BYTES);
        return Result.success(Map.of("url", url));
    }
}
