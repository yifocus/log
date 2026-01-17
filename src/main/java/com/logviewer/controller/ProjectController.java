package com.logviewer.controller;

import com.logviewer.dto.ApiResponse;
import com.logviewer.dto.ProjectDTO;
import com.logviewer.service.ProjectService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ProjectController {

    private final ProjectService projectService;

    /**
     * 获取所有项目
     */
    @GetMapping
    public ApiResponse<List<ProjectDTO>> getAllProjects() {
        try {
            List<ProjectDTO> projects = projectService.getAllProjects();
            return ApiResponse.success(projects);
        } catch (Exception e) {
            log.error("获取项目列表失败", e);
            return ApiResponse.error("获取项目列表失败: " + e.getMessage());
        }
    }

    /**
     * 根据ID获取项目
     */
    @GetMapping("/{id}")
    public ApiResponse<ProjectDTO> getProjectById(@PathVariable Long id) {
        try {
            ProjectDTO project = projectService.getProjectById(id);
            return ApiResponse.success(project);
        } catch (Exception e) {
            log.error("获取项目失败: id={}", id, e);
            return ApiResponse.error("获取项目失败: " + e.getMessage());
        }
    }

    /**
     * 创建项目
     */
    @PostMapping
    public ApiResponse<ProjectDTO> createProject(@RequestBody ProjectDTO projectDTO) {
        try {
            ProjectDTO createdProject = projectService.createProject(projectDTO);
            return ApiResponse.success("项目创建成功", createdProject);
        } catch (Exception e) {
            log.error("创建项目失败", e);
            return ApiResponse.error("创建项目失败: " + e.getMessage());
        }
    }

    /**
     * 更新项目
     */
    @PutMapping("/{id}")
    public ApiResponse<ProjectDTO> updateProject(
            @PathVariable Long id,
            @RequestBody ProjectDTO projectDTO) {
        try {
            ProjectDTO updatedProject = projectService.updateProject(id, projectDTO);
            return ApiResponse.success("项目更新成功", updatedProject);
        } catch (Exception e) {
            log.error("更新项目失败: id={}", id, e);
            return ApiResponse.error("更新项目失败: " + e.getMessage());
        }
    }

    /**
     * 删除项目
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteProject(@PathVariable Long id) {
        try {
            projectService.deleteProject(id);
            return ApiResponse.success("项目删除成功", null);
        } catch (Exception e) {
            log.error("删除项目失败: id={}", id, e);
            return ApiResponse.error("删除项目失败: " + e.getMessage());
        }
    }
}
