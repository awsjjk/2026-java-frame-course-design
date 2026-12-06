package com.cms.common.controller;

import com.cms.common.result.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 系统健康检查接口（便于快速验证 SSM 环境与 JSON 序列化配置）
 */
@RestController
@RequestMapping("/api")
public class HealthApiController {

    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "UP");
        data.put("service", "enterprise-cms");
        data.put("timestamp", LocalDateTime.now());
        return Result.ok("服务运行正常", data);
    }
}
