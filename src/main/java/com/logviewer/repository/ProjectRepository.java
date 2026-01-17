package com.logviewer.repository;

import com.logviewer.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {
    
    /**
     * 根据项目名称查找项目
     */
    Optional<Project> findByProjectName(String projectName);
    
    /**
     * 检查项目名称是否存在
     */
    boolean existsByProjectName(String projectName);
}
