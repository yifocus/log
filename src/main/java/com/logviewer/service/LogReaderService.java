package com.logviewer.service;

import com.logviewer.dto.LogResponseDTO;
import com.logviewer.entity.Project;
import com.logviewer.repository.ProjectRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class LogReaderService {

    private final ProjectRepository projectRepository;
    
    // 缓存文件行数，避免重复计算
    private final ConcurrentHashMap<String, Long> lineCacheMap = new ConcurrentHashMap<>();

    /**
     * 读取日志文件（分页）
     */
    public LogResponseDTO readLog(Long projectId, Integer page, Integer size) {
        log.info("读取日志: projectId={}, page={}, size={}", projectId, page, size);
        
        try {
            Project project = projectRepository.findById(projectId)
                    .orElseThrow(() -> new RuntimeException("项目不存在"));
            
            String filePath = project.getLogFilePath();
            File file = new File(filePath);
            
            if (!file.exists()) {
                return LogResponseDTO.builder()
                        .projectName(project.getProjectName())
                        .filePath(filePath)
                        .fileExists(false)
                        .errorMessage("日志文件不存在: " + filePath)
                        .content(new ArrayList<>())
                        .build();
            }
            
            if (!file.canRead()) {
                return LogResponseDTO.builder()
                        .projectName(project.getProjectName())
                        .filePath(filePath)
                        .fileExists(true)
                        .errorMessage("无权限读取文件: " + filePath)
                        .content(new ArrayList<>())
                        .build();
            }
            
            // 获取总行数
            long totalLines = countLines(filePath);
            
            // 计算分页参数
            int totalPages = (int) Math.ceil((double) totalLines / size);
            int startLine = (page - 1) * size;
            int endLine = Math.min(startLine + size, (int) totalLines);
            
            // 读取指定范围的行
            List<String> content = readLines(filePath, startLine, endLine);
            
            return LogResponseDTO.builder()
                    .projectName(project.getProjectName())
                    .totalLines(totalLines)
                    .currentPage(page)
                    .pageSize(size)
                    .totalPages(totalPages)
                    .content(content)
                    .filePath(filePath)
                    .fileExists(true)
                    .build();
                    
        } catch (Exception e) {
            log.error("读取日志失败", e);
            throw new RuntimeException("读取日志失败: " + e.getMessage());
        }
    }

    /**
     * 搜索日志
     */
    public LogResponseDTO searchLog(Long projectId, String keyword, 
                                   Boolean caseSensitive, Boolean regex) {
        log.info("搜索日志: projectId={}, keyword={}, caseSensitive={}, regex={}", 
                projectId, keyword, caseSensitive, regex);
        
        try {
            Project project = projectRepository.findById(projectId)
                    .orElseThrow(() -> new RuntimeException("项目不存在"));
            
            String filePath = project.getLogFilePath();
            File file = new File(filePath);
            
            if (!file.exists()) {
                return LogResponseDTO.builder()
                        .projectName(project.getProjectName())
                        .filePath(filePath)
                        .fileExists(false)
                        .errorMessage("日志文件不存在: " + filePath)
                        .content(new ArrayList<>())
                        .build();
            }
            
            List<String> matchedLines = new ArrayList<>();
            Pattern pattern = null;
            
            if (regex) {
                int flags = caseSensitive ? 0 : Pattern.CASE_INSENSITIVE;
                pattern = Pattern.compile(keyword, flags);
            }
            
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
                
                String line;
                int lineNumber = 0;
                
                while ((line = reader.readLine()) != null) {
                    lineNumber++;
                    boolean matched = false;
                    
                    if (regex && pattern != null) {
                        matched = pattern.matcher(line).find();
                    } else {
                        String searchIn = caseSensitive ? line : line.toLowerCase();
                        String searchFor = caseSensitive ? keyword : keyword.toLowerCase();
                        matched = searchIn.contains(searchFor);
                    }
                    
                    if (matched) {
                        matchedLines.add(String.format("[%d] %s", lineNumber, line));
                    }
                    
                    // 限制结果数量，避免内存溢出
                    if (matchedLines.size() >= 1000) {
                        break;
                    }
                }
            }
            
            return LogResponseDTO.builder()
                    .projectName(project.getProjectName())
                    .totalLines((long) matchedLines.size())
                    .currentPage(1)
                    .pageSize(matchedLines.size())
                    .totalPages(1)
                    .content(matchedLines)
                    .filePath(filePath)
                    .fileExists(true)
                    .build();
                    
        } catch (Exception e) {
            log.error("搜索日志失败", e);
            throw new RuntimeException("搜索日志失败: " + e.getMessage());
        }
    }

    /**
     * 获取文件输入流用于下载
     */
    public InputStream getLogFileStream(Long projectId) throws IOException {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("项目不存在"));
        
        String filePath = project.getLogFilePath();
        File file = new File(filePath);
        
        if (!file.exists()) {
            throw new FileNotFoundException("日志文件不存在: " + filePath);
        }
        
        if (!file.canRead()) {
            throw new IOException("无权限读取文件: " + filePath);
        }
        
        return new FileInputStream(file);
    }

    /**
     * 获取文件名
     */
    public String getLogFileName(Long projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("项目不存在"));
        
        Path path = Paths.get(project.getLogFilePath());
        return path.getFileName().toString();
    }

    /**
     * 统计文件总行数（带缓存）
     */
    private long countLines(String filePath) throws IOException {
        // 先检查缓存
        File file = new File(filePath);
        String cacheKey = filePath + "_" + file.lastModified();
        
        if (lineCacheMap.containsKey(cacheKey)) {
            return lineCacheMap.get(cacheKey);
        }
        
        // 清理旧的缓存
        lineCacheMap.entrySet().removeIf(entry -> !entry.getKey().startsWith(filePath + "_"));
        
        // 计算行数
        long lines = 0;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            while (reader.readLine() != null) {
                lines++;
            }
        }
        
        // 缓存结果
        lineCacheMap.put(cacheKey, lines);
        
        return lines;
    }

    /**
     * 读取指定范围的行
     */
    private List<String> readLines(String filePath, int startLine, int endLine) throws IOException {
        List<String> lines = new ArrayList<>();
        
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(filePath), StandardCharsets.UTF_8))) {
            
            String line;
            int currentLine = 0;
            
            while ((line = reader.readLine()) != null) {
                if (currentLine >= startLine && currentLine < endLine) {
                    lines.add(line);
                }
                currentLine++;
                
                if (currentLine >= endLine) {
                    break;
                }
            }
        }
        
        return lines;
    }

    /**
     * 读取日志文件的最后N行（用于实时监控）
     */
    public LogResponseDTO readLastLines(Long projectId, Integer lines) {
        log.info("读取最后N行: projectId={}, lines={}", projectId, lines);
        
        try {
            Project project = projectRepository.findById(projectId)
                    .orElseThrow(() -> new RuntimeException("项目不存在"));
            
            String filePath = project.getLogFilePath();
            File file = new File(filePath);
            
            if (!file.exists()) {
                return LogResponseDTO.builder()
                        .projectName(project.getProjectName())
                        .filePath(filePath)
                        .fileExists(false)
                        .errorMessage("日志文件不存在: " + filePath)
                        .content(new ArrayList<>())
                        .build();
            }
            
            if (!file.canRead()) {
                return LogResponseDTO.builder()
                        .projectName(project.getProjectName())
                        .filePath(filePath)
                        .fileExists(true)
                        .errorMessage("无权限读取文件: " + filePath)
                        .content(new ArrayList<>())
                        .build();
            }
            
            // 读取最后N行
            List<String> content = readLastLinesFromFile(filePath, lines);
            
            // 获取总行数（可选）
            long totalLines = countLines(filePath);
            
            return LogResponseDTO.builder()
                    .projectName(project.getProjectName())
                    .totalLines(totalLines)
                    .currentPage(1)
                    .pageSize(content.size())
                    .totalPages(1)
                    .content(content)
                    .filePath(filePath)
                    .fileExists(true)
                    .build();
                    
        } catch (Exception e) {
            log.error("读取最后N行失败", e);
            throw new RuntimeException("读取最后N行失败: " + e.getMessage());
        }
    }

    /**
     * 高效读取文件的最后N行
     * 使用RandomAccessFile从文件末尾反向读取
     */
    private List<String> readLastLinesFromFile(String filePath, int numLines) throws IOException {
        List<String> lines = new ArrayList<>();
        File file = new File(filePath);
        
        if (file.length() == 0) {
            return lines;
        }
        
        try (RandomAccessFile randomAccessFile = new RandomAccessFile(file, "r")) {
            long fileLength = randomAccessFile.length();
            long filePointer = fileLength - 1;
            StringBuilder sb = new StringBuilder();
            int lineCount = 0;
            
            // 从文件末尾开始向前读取
            while (filePointer >= 0 && lineCount < numLines) {
                randomAccessFile.seek(filePointer);
                int readByte = randomAccessFile.read();
                
                if (readByte == '\n') {
                    if (sb.length() > 0) {
                        lines.add(0, sb.reverse().toString());
                        sb.setLength(0);
                        lineCount++;
                    }
                } else if (readByte == '\r') {
                    // 跳过\r字符
                } else if (readByte >= 0) {
                    sb.append((char) readByte);
                }
                
                filePointer--;
            }
            
            // 添加第一行（如果有剩余内容）
            if (sb.length() > 0 && lineCount < numLines) {
                lines.add(0, sb.reverse().toString());
            }
        }
        
        return lines;
    }

    /**
     * 清除行数缓存
     */
    public void clearLineCache() {
        lineCacheMap.clear();
        log.info("行数缓存已清除");
    }
}
