package com.maket.common.service;

import cn.hutool.core.date.DateUtil;
import com.maket.common.exception.FileUploadException;
import com.maket.common.vo.FileUploadResult;
import io.minio.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Date;
import java.util.Set;
import java.util.UUID;

/**
 * 文件存储服务
 */
@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

    private final MinioClient minioClient;

    public FileStorageService(MinioClient minioClient) {
        this.minioClient = minioClient;
    }

    @Value("${minio.bucket-name:maket}")
    private String bucketName;

    @Value("${minio.public-url:http://localhost:8080/api/file/view/maket}")
    private String publicUrl;

    // 允许的图片类型
    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
            "image/jpeg", "image/png", "image/gif", "image/webp"
    );

    // 允许的图片扩展名
    private static final Set<String> ALLOWED_IMAGE_EXTENSIONS = Set.of(
            ".jpg", ".jpeg", ".png", ".gif", ".webp"
    );

    // 图片最大大小：2MB
    private static final long MAX_IMAGE_SIZE = 2 * 1024 * 1024;

    // 头像最大大小：500KB
    private static final long MAX_AVATAR_SIZE = 500 * 1024;

    // 商品图片最大大小：5MB
    private static final long MAX_PRODUCT_IMAGE_SIZE = 5 * 1024 * 1024;

    // 文件名最大长度
    private static final int MAX_FILENAME_LENGTH = 100;

    /**
     * 上传文件
     */
    public String uploadFile(MultipartFile file, String folder) throws Exception {
        FileUploadResult result = uploadImage(file, folder, MAX_IMAGE_SIZE);
        return result.getUrl();
    }

    /**
     * 上传图片（带校验）
     */
    public FileUploadResult uploadImage(MultipartFile file) throws Exception {
        return uploadImage(file, "images", MAX_IMAGE_SIZE);
    }

    /**
     * 上传头像（带校验）
     */
    public FileUploadResult uploadAvatar(MultipartFile file) throws Exception {
        return uploadImage(file, "avatar", MAX_AVATAR_SIZE);
    }

    /**
     * 上传商品图片（带校验）
     */
    public FileUploadResult uploadProductImage(MultipartFile file) throws Exception {
        return uploadImage(file, "product", MAX_PRODUCT_IMAGE_SIZE);
    }

    /**
     * 上传图片 - 核心方法
     */
    private FileUploadResult uploadImage(MultipartFile file, String folder, long maxSize) throws Exception {
        // 1. 空文件校验
        if (file == null || file.isEmpty()) {
            throw new FileUploadException("请选择要上传的文件");
        }

        // 2. 文件大小校验
        if (file.getSize() > maxSize) {
            throw new FileUploadException(String.format("文件大小不能超过%s", formatFileSize(maxSize)));
        }

        // 3. 文件类型校验
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType)) {
            throw new FileUploadException("只支持 JPG、PNG、GIF、WEBP 格式的图片");
        }

        // 4. 扩展名校验
        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase();
        }
        if (!ALLOWED_IMAGE_EXTENSIONS.contains(extension)) {
            throw new FileUploadException("文件扩展名不支持");
        }

        // 5. 文件名长度校验
        if (originalFilename != null && originalFilename.length() > MAX_FILENAME_LENGTH) {
            throw new FileUploadException("文件名过长");
        }

        // 6. 恶意文件检测（禁止可执行文件）
        if (isExecutableFile(originalFilename, contentType)) {
            throw new FileUploadException("禁止上传该类型文件");
        }

        // 7. 生成文件名（按日期分目录）
        String fileName = UUID.randomUUID().toString() + extension;
        String objectName = folder + "/" + DateUtil.format(new Date(), "yyyyMMdd") + "/" + fileName;

        // 8. 确保 bucket 存在
        ensureBucketExists();

        // 9. 上传到MinIO
        try (InputStream inputStream = file.getInputStream()) {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .stream(inputStream, file.getSize(), -1)
                            .contentType(contentType)
                            .build()
            );
        } catch (Exception e) {
            log.error("文件上传到MinIO失败, bucket={}, objectName={}", bucketName, objectName, e);
            String cause = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            throw new FileUploadException("文件上传失败[" + e.getClass().getSimpleName() + "]: " + cause);
        }

        // 9. 返回结果
        String url = publicUrl + "/" + objectName;
        log.info("文件上传成功: {}", url);

        FileUploadResult result = new FileUploadResult();
        result.setUrl(url);
        result.setFileName(fileName);
        result.setFileSize(file.getSize());
        result.setContentType(contentType);
        return result;
    }

    /**
     * 获取文件流
     */
    public InputStream getFile(String objectName) throws Exception {
        return minioClient.getObject(
                GetObjectArgs.builder()
                        .bucket(bucketName)
                        .object(objectName)
                        .build()
        );
    }

    /**
     * 删除文件
     */
    public void deleteFile(String objectName) throws Exception {
        minioClient.removeObject(
                RemoveObjectArgs.builder()
                        .bucket(bucketName)
                        .object(objectName)
                        .build()
        );
        log.info("文件删除成功: {}", objectName);
    }

    /**
     * 确保 bucket 存在，不存在则自动创建
     */
    private void ensureBucketExists() throws Exception {
        try {
            boolean exists = minioClient.bucketExists(
                    BucketExistsArgs.builder().bucket(bucketName).build()
            );
            if (!exists) {
                minioClient.makeBucket(
                        MakeBucketArgs.builder().bucket(bucketName).build()
                );
                log.info("MinIO bucket 创建成功: {}", bucketName);
            }
        } catch (Exception e) {
            log.error("检查/创建 MinIO bucket 失败: {}", bucketName, e);
            throw new FileUploadException("存储服务初始化失败: " + e.getMessage());
        }
    }

    /**
     * 格式化文件大小
     */
    private String formatFileSize(long size) {
        if (size < 1024) return size + "B";
        if (size < 1024 * 1024) return (size / 1024) + "KB";
        return (size / 1024 / 1024) + "MB";
    }

    /**
     * 检测是否为可执行文件
     */
    private boolean isExecutableFile(String filename, String contentType) {
        if (filename == null) return false;

        String lowerName = filename.toLowerCase();
        // 禁止的可执行文件扩展名
        Set<String> dangerousExtensions = Set.of(
                ".exe", ".bat", ".cmd", ".sh", ".ps1", ".vbs", ".js", ".jar", ".msi",
                ".dll", ".so", ".dylib", ".app", ".deb", ".rpm", ".dmg"
        );

        return dangerousExtensions.stream().anyMatch(lowerName::endsWith);
    }
}
