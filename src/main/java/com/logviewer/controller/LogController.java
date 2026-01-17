package com.logviewer.controller;

import com.logviewer.dto.ApiResponse;
import com.logviewer.dto.LogResponseDTO;
import com.logviewer.service.LogReaderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.InputStream;

@Slf4j
@RestController
@RequestMapping("/api/logs")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class LogController {

    private final LogReaderService logReaderService;

    /**
     * 读取日志（分页）
     */
    @GetMapping("/{projectId}")
    public ApiResponse<LogResponseDTO> readLog(
            @PathVariable Long projectId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "100") Integer size) {
        try {
            // 验证参数
            if (page < 1) {
                page = 1;
            }
            if (size < 1 || size > 1000) {
                size = 100;
            }
            
            LogResponseDTO response = logReaderService.readLog(projectId, page, size);
            return ApiResponse.success(response);
        } catch (Exception e) {
            log.error("读取日志失败: projectId={}", projectId, e);
            return ApiResponse.error("读取日志失败: " + e.getMessage());
        }
    }

    /**
     * 搜索日志
     */
    @GetMapping("/{projectId}/search")
    public ApiResponse<LogResponseDTO> searchLog(
            @PathVariable Long projectId,
            @RequestParam String keyword,
            @RequestParam(defaultValue = "false") Boolean caseSensitive,
            @RequestParam(defaultValue = "false") Boolean regex) {
        try {
            if (keyword == null || keyword.trim().isEmpty()) {
                return ApiResponse.error("搜索关键词不能为空");
            }
            
            LogResponseDTO response = logReaderService.searchLog(
                    projectId, keyword, caseSensitive, regex);
            return ApiResponse.success(response);
        } catch (Exception e) {
            log.error("搜索日志失败: projectId={}, keyword={}", projectId, keyword, e);
            return ApiResponse.error("搜索日志失败: " + e.getMessage());
        }
    }

    /**
     * 下载日志文件
     */
    @GetMapping("/{projectId}/download")
    public ResponseEntity<InputStreamResource> downloadLog(@PathVariable Long projectId) {
        try {
            InputStream inputStream = logReaderService.getLogFileStream(projectId);
            String fileName = logReaderService.getLogFileName(projectId);
            
            HttpHeaders headers = new HttpHeaders();
            headers.add(HttpHeaders.CONTENT_DISPOSITION, 
                    "attachment; filename=\"" + fileName + "\"");
            headers.add(HttpHeaders.CONTENT_TYPE, "text/plain; charset=UTF-8");
            
            return ResponseEntity.ok()
                    .headers(headers)
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(new InputStreamResource(inputStream));
                    
        } catch (Exception e) {
            log.error("下载日志失败: projectId={}", projectId, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 读取日志文件的最后N行（实时监控模式）
     */
    @GetMapping("/{projectId}/tail")
    public ApiResponse<LogResponseDTO> readLastLines(
            @PathVariable Long projectId,
            @RequestParam(defaultValue = "500") Integer lines) {
        try {
            // 验证参数
            if (lines < 1 || lines > 1000) {
                lines = 500;
            }
            
            LogResponseDTO response = logReaderService.readLastLines(projectId, lines);
            return ApiResponse.success(response);
        } catch (Exception e) {
            log.error("读取最后N行失败: projectId={}", projectId, e);
            return ApiResponse.error("读取最后N行失败: " + e.getMessage());
        }
    }

    /**
     * 清除缓存
     */
    @PostMapping("/cache/clear")
    public ApiResponse<Void> clearCache() {
        try {
            logReaderService.clearLineCache();
            return ApiResponse.success("缓存清除成功", null);
        } catch (Exception e) {
            log.error("清除缓存失败", e);
            return ApiResponse.error("清除缓存失败: " + e.getMessage());
        }
    }
}
