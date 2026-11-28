package com.petcare.common.controller;

import com.petcare.common.annotation.AuditLog;
import com.petcare.common.result.Result;
import com.petcare.common.util.FileUploadUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/files")
public class FileUploadController {

    @Value("${upload.base.dir:./uploads}")
    private String uploadBaseDir;

    @AuditLog(module = "COMMON", action = "上传图片文件")
    @PostMapping("/upload")
    public Result<Map<String, String>> upload(@RequestParam("file") MultipartFile file) {
        String url = FileUploadUtil.saveImage(file, uploadBaseDir);
        return Result.success(Map.of("url", url));
    }
}
