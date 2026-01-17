package com.logviewer.service;

import com.logviewer.dto.ProjectDTO;
import com.logviewer.entity.Project;
import com.logviewer.repository.ProjectRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;

    /**
     * 获取所有项目
     */
    public List<ProjectDTO> getAllProjects() {
        log.info("获取所有项目");
        return projectRepository.findAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * 根据ID获取项目
     */
    public ProjectDTO getProjectById(Long id) {
        log.info("获取项目: id={}", id);
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("项目不存在: id=" + id));
        return convertToDTO(project);
    }

    /**
     * 创建项目
     */
    @Transactional
    public ProjectDTO createProject(ProjectDTO projectDTO) {
        log.info("创建项目: {}", projectDTO.getProjectName());
        
        // 检查项目名称是否已存在
        if (projectRepository.existsByProjectName(projectDTO.getProjectName())) {
            throw new RuntimeException("项目名称已存在: " + projectDTO.getProjectName());
        }
        
        Project project = Project.builder()
                .projectName(projectDTO.getProjectName())
                .logFilePath(projectDTO.getLogFilePath())
                .description(projectDTO.getDescription())
                .build();
        
        Project savedProject = projectRepository.save(project);
        log.info("项目创建成功: id={}", savedProject.getId());
        
        return convertToDTO(savedProject);
    }

    /**
     * 更新项目
     */
    @Transactional
    public ProjectDTO updateProject(Long id, ProjectDTO projectDTO) {
        log.info("更新项目: id={}", id);
        
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("项目不存在: id=" + id));
        
        // 如果修改了项目名称，检查新名称是否已被其他项目使用
        if (!project.getProjectName().equals(projectDTO.getProjectName())) {
            if (projectRepository.existsByProjectName(projectDTO.getProjectName())) {
                throw new RuntimeException("项目名称已存在: " + projectDTO.getProjectName());
            }
            project.setProjectName(projectDTO.getProjectName());
        }
        
        project.setLogFilePath(projectDTO.getLogFilePath());
        project.setDescription(projectDTO.getDescription());
        
        Project updatedProject = projectRepository.save(project);
        log.info("项目更新成功: id={}", id);
        
        return convertToDTO(updatedProject);
    }

    /**
     * 删除项目
     */
    @Transactional
    public void deleteProject(Long id) {
        log.info("删除项目: id={}", id);
        
        if (!projectRepository.existsById(id)) {
            throw new RuntimeException("项目不存在: id=" + id);
        }
        
        projectRepository.deleteById(id);
        log.info("项目删除成功: id={}", id);
    }

    /**
     * 实体转DTO
     */
    private ProjectDTO convertToDTO(Project project) {
        return ProjectDTO.builder()
                .id(project.getId())
                .projectName(project.getProjectName())
                .logFilePath(project.getLogFilePath())
                .description(project.getDescription())
                .createTime(project.getCreateTime())
                .updateTime(project.getUpdateTime())
                .build();
    }
}
