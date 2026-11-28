package com.petcare.common.util;

import com.petcare.common.constant.BizCode;
import com.petcare.common.exception.BizException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.UUID;

public final class FileUploadUtil {

    private static final long MAX_SIZE = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp");
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyyMM");

    private FileUploadUtil() {
    }

    public static String saveImage(MultipartFile file, String baseDir) {
        if (file == null || file.isEmpty()) {
            throw new BizException(BizCode.PARAM_ERROR, "上传文件不能为空");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BizException(BizCode.PARAM_ERROR, "文件大小不能超过 5MB");
        }
        String original = file.getOriginalFilename();
        String ext = extractExt(original);
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException(BizCode.PARAM_ERROR, "仅支持 jpg/jpeg/png/webp 格式图片");
        }

        String monthFolder = LocalDate.now().format(MONTH_FMT);
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path targetDir = Paths.get(baseDir, monthFolder).toAbsolutePath().normalize();
        try {
            Files.createDirectories(targetDir);
            file.transferTo(targetDir.resolve(filename).toFile());
        } catch (IOException e) {
            throw new BizException(BizCode.SYSTEM_ERROR, "文件保存失败");
        }
        return "/uploads/" + monthFolder + "/" + filename;
    }

    private static String extractExt(String filename) {
        if (filename == null) {
            return "";
        }
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            return "";
        }
        return filename.substring(idx + 1).toLowerCase();
    }
}
