package com.maket.admin.controller;

import com.maket.common.result.R;
import com.maket.common.service.FileStorageService;
import com.maket.common.vo.FileUploadResult;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.HandlerMapping;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * 文件管理控制器
 */
@Tag(name = "文件管理")
@RestController
@RequestMapping("/file")
@RequiredArgsConstructor
public class FileController {

    private final FileStorageService fileStorageService;
    private final MinioClient minioClient;

    @Value("${minio.bucket-name:maket}")
    private String bucketName;

    @Operation(summary = "上传图片")
    @PostMapping("/upload/image")
    public R<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file) throws Exception {
        FileUploadResult uploadResult = fileStorageService.uploadImage(file);
        Map<String, String> result = new HashMap<>();
        result.put("url", uploadResult.getUrl());
        return R.ok(result);
    }

    @Operation(summary = "上传商品图片")
    @PostMapping("/upload/product")
    public R<Map<String, String>> uploadProductImage(@RequestParam("file") MultipartFile file) throws Exception {
        FileUploadResult uploadResult = fileStorageService.uploadProductImage(file);
        Map<String, String> result = new HashMap<>();
        result.put("url", uploadResult.getUrl());
        return R.ok(result);
    }

    @Operation(summary = "上传头像")
    @PostMapping("/upload/avatar")
    public R<Map<String, String>> uploadAvatar(@RequestParam("file") MultipartFile file) throws Exception {
        FileUploadResult uploadResult = fileStorageService.uploadAvatar(file);
        Map<String, String> result = new HashMap<>();
        result.put("url", uploadResult.getUrl());
        return R.ok(result);
    }

    /**
     * 文件访问代理：从 MinIO 读取文件并返回给浏览器
     * 路径示例：/file/view/maket/avatar/20260625/xxx.png
     */
    @Operation(summary = "查看文件")
    @GetMapping("/view/{bucket}/**")
    public void viewFile(@PathVariable("bucket") String bucket,
                         HttpServletRequest request,
                         HttpServletResponse response) throws Exception {
        // 获取通配路径 /**
        String path = (String) request.getAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE);
        String bestMatchPattern = (String) request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        String objectName = new AntPathMatcher().extractPathWithinPattern(bestMatchPattern, path);

        if (objectName.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        // 设置 CORS 头，允许浏览器跨域/直接显示
        response.setHeader("Access-Control-Allow-Origin", "*");
        response.setHeader("Access-Control-Allow-Methods", "GET, HEAD, OPTIONS");
        response.setHeader("Access-Control-Allow-Headers", "*");

        // 根据扩展名设置 Content-Type
        String contentType = getContentType(objectName);
        response.setContentType(contentType);

        // 尝试从 MinIO 读取文件
        try (InputStream inputStream = minioClient.getObject(
                GetObjectArgs.builder()
                        .bucket(bucket)
                        .object(objectName)
                        .build())) {
            inputStream.transferTo(response.getOutputStream());
            response.flushBuffer();
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private String getContentType(String objectName) {
        String lower = objectName.toLowerCase();
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".svg")) return "image/svg+xml";
        return "application/octet-stream";
    }
}
