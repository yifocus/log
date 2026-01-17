package com.logviewer.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LogResponseDTO {
    
    private String projectName;
    private Long totalLines;
    private Integer currentPage;
    private Integer pageSize;
    private Integer totalPages;
    private List<String> content;
    private String filePath;
    private Boolean fileExists;
    private String errorMessage;
}
