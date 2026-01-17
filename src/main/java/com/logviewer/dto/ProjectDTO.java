package com.logviewer.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProjectDTO {
    
    private Long id;
    private String projectName;
    private String logFilePath;
    private String description;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
