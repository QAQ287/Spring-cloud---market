package com.maket.product.controller;

import com.maket.common.result.R;
import com.maket.common.service.FileStorageService;
import com.maket.common.vo.FileUploadResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

/**
 * 商家文件上传控制器
 */
@Tag(name = "商家文件管理")
@RestController
@RequestMapping("/file")
@RequiredArgsConstructor
public class FileController {

    private final FileStorageService fileStorageService;

    @Operation(summary = "上传商品图片")
    @PostMapping("/upload/product")
    public R<Map<String, String>> uploadProductImage(@RequestParam("file") MultipartFile file) throws Exception {
        FileUploadResult uploadResult = fileStorageService.uploadProductImage(file);
        Map<String, String> result = new HashMap<>();
        result.put("url", uploadResult.getUrl());
        return R.ok(result);
    }

    @Operation(summary = "上传通用图片")
    @PostMapping("/upload/image")
    public R<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file) throws Exception {
        FileUploadResult uploadResult = fileStorageService.uploadImage(file);
        Map<String, String> result = new HashMap<>();
        result.put("url", uploadResult.getUrl());
        return R.ok(result);
    }
}
