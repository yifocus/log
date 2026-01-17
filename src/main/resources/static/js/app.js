// API基础URL
const API_BASE_URL = '/api';

// 全局状态
let currentProject = null;
let currentPage = 1;
let pageSize = 100;
let totalPages = 1;
let totalLines = 0;
let isSearchMode = false;
let isTailMode = false; // 是否为tail模式（显示最后N行）
let tailLines = 500; // tail模式显示的行数

// ==================== 工具函数 ====================

/**
 * 发送HTTP请求
 */
async function request(url, options = {}) {
    try {
        const response = await fetch(url, {
            headers: {
                'Content-Type': 'application/json',
                ...options.headers
            },
            ...options
        });
        
        if (!response.ok) {
            throw new Error(`HTTP error! status: ${response.status}`);
        }
        
        return await response.json();
    } catch (error) {
        console.error('Request failed:', error);
        showMessage('网络请求失败: ' + error.message, 'error');
        throw error;
    }
}

/**
 * 显示消息提示
 */
function showMessage(message, type = 'info') {
    // 简单的提示实现
    alert(message);
}

/**
 * 转义HTML
 */
function escapeHtml(text) {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

// ==================== 项目管理 ====================

/**
 * 加载所有项目
 */
async function loadProjects() {
    try {
        const response = await request(`${API_BASE_URL}/projects`);
        
        if (response.success) {
            renderProjects(response.data);
        } else {
            showMessage(response.message, 'error');
        }
    } catch (error) {
        console.error('加载项目失败:', error);
    }
}

/**
 * 渲染项目列表
 */
function renderProjects(projects) {
    const projectList = document.getElementById('projectList');
    
    if (!projects || projects.length === 0) {
        projectList.innerHTML = '<p class="text-muted">暂无项目，请新建项目</p>';
        return;
    }
    
    projectList.innerHTML = projects.map(project => `
        <div class="project-item ${currentProject && currentProject.id === project.id ? 'active' : ''}" 
             data-id="${project.id}">
            <div class="project-info">
                <h4>${escapeHtml(project.projectName)}</h4>
                <p class="text-muted">${escapeHtml(project.logFilePath)}</p>
            </div>
            <div class="project-actions">
                <button class="btn-icon" onclick="editProject(${project.id})" title="编辑">
                    <svg width="16" height="16" viewBox="0 0 20 20" fill="currentColor">
                        <path d="M13.586 3.586a2 2 0 112.828 2.828l-.793.793-2.828-2.828.793-.793zM11.379 5.793L3 14.172V17h2.828l8.38-8.379-2.83-2.828z"/>
                    </svg>
                </button>
                <button class="btn-icon" onclick="deleteProject(${project.id})" title="删除">
                    <svg width="16" height="16" viewBox="0 0 20 20" fill="currentColor">
                        <path fill-rule="evenodd" d="M9 2a1 1 0 00-.894.553L7.382 4H4a1 1 0 000 2v10a2 2 0 002 2h8a2 2 0 002-2V6a1 1 0 100-2h-3.382l-.724-1.447A1 1 0 0011 2H9zM7 8a1 1 0 012 0v6a1 1 0 11-2 0V8zm5-1a1 1 0 00-1 1v6a1 1 0 102 0V8a1 1 0 00-1-1z" clip-rule="evenodd"/>
                    </svg>
                </button>
            </div>
        </div>
    `).join('');
    
    // 绑定点击事件
    document.querySelectorAll('.project-item').forEach(item => {
        item.addEventListener('click', function(e) {
            if (!e.target.closest('.project-actions')) {
                const projectId = parseInt(this.dataset.id);
                selectProject(projectId, projects);
            }
        });
    });
}

/**
 * 选择项目
 */
function selectProject(projectId, projects) {
    currentProject = projects.find(p => p.id === projectId);
    if (currentProject) {
        currentPage = 1;
        isSearchMode = false;
        
        // 打开项目时自动启用tail模式，显示最后500行
        isTailMode = true;
        tailLines = 500;
        
        loadLog();
        
        // 更新UI
        document.getElementById('currentProjectName').textContent = currentProject.projectName;
        document.getElementById('currentFilePath').textContent = currentProject.logFilePath + ' (显示最后500行)';
        document.getElementById('headerActions').style.display = 'flex';
        document.getElementById('searchBar').style.display = 'flex';
        
        // 更新选中状态
        document.querySelectorAll('.project-item').forEach(item => {
            item.classList.toggle('active', parseInt(item.dataset.id) === projectId);
        });
    }
}

/**
 * 显示新建项目表单
 */
function showAddProjectForm() {
    document.getElementById('formTitle').textContent = '新建项目';
    document.getElementById('projectForm').reset();
    document.getElementById('projectId').value = '';
    document.getElementById('projectFormContainer').style.display = 'block';
}

/**
 * 隐藏项目表单
 */
function hideProjectForm() {
    document.getElementById('projectFormContainer').style.display = 'none';
}

/**
 * 提交项目表单
 */
async function submitProjectForm(e) {
    e.preventDefault();
    
    const projectId = document.getElementById('projectId').value;
    const projectData = {
        projectName: document.getElementById('projectName').value.trim(),
        logFilePath: document.getElementById('logFilePath').value.trim(),
        description: document.getElementById('description').value.trim()
    };
    
    try {
        let response;
        if (projectId) {
            // 更新项目
            response = await request(`${API_BASE_URL}/projects/${projectId}`, {
                method: 'PUT',
                body: JSON.stringify(projectData)
            });
        } else {
            // 创建项目
            response = await request(`${API_BASE_URL}/projects`, {
                method: 'POST',
                body: JSON.stringify(projectData)
            });
        }
        
        if (response.success) {
            showMessage(response.message, 'success');
            hideProjectForm();
            loadProjects();
        } else {
            showMessage(response.message, 'error');
        }
    } catch (error) {
        console.error('提交项目失败:', error);
    }
}

/**
 * 编辑项目
 */
async function editProject(projectId) {
    try {
        const response = await request(`${API_BASE_URL}/projects/${projectId}`);
        
        if (response.success) {
            const project = response.data;
            document.getElementById('formTitle').textContent = '编辑项目';
            document.getElementById('projectId').value = project.id;
            document.getElementById('projectName').value = project.projectName;
            document.getElementById('logFilePath').value = project.logFilePath;
            document.getElementById('description').value = project.description || '';
            document.getElementById('projectFormContainer').style.display = 'block';
        } else {
            showMessage(response.message, 'error');
        }
    } catch (error) {
        console.error('加载项目失败:', error);
    }
}

/**
 * 删除项目
 */
async function deleteProject(projectId) {
    if (!confirm('确定要删除这个项目吗？')) {
        return;
    }
    
    try {
        const response = await request(`${API_BASE_URL}/projects/${projectId}`, {
            method: 'DELETE'
        });
        
        if (response.success) {
            showMessage(response.message, 'success');
            
            // 如果删除的是当前选中的项目，清空显示
            if (currentProject && currentProject.id === projectId) {
                currentProject = null;
                clearLogView();
            }
            
            loadProjects();
        } else {
            showMessage(response.message, 'error');
        }
    } catch (error) {
        console.error('删除项目失败:', error);
    }
}

// ==================== 日志查看 ====================

/**
 * 加载日志
 */
async function loadLog(silent = false) {
    if (!currentProject) {
        return;
    }
    
    try {
        let url;
        if (isTailMode) {
            // Tail模式：读取最后N行
            url = `${API_BASE_URL}/logs/${currentProject.id}/tail?lines=${tailLines}`;
        } else {
            // 普通分页模式
            url = `${API_BASE_URL}/logs/${currentProject.id}?page=${currentPage}&size=${pageSize}`;
        }
        
        const response = await request(url);
        
        if (response.success) {
            renderLog(response.data);
        } else {
            if (!silent) {
                showMessage(response.message, 'error');
            }
        }
    } catch (error) {
        if (!silent) {
            console.error('加载日志失败:', error);
        }
    }
}

/**
 * 手动刷新日志
 */
function manualRefresh() {
    if (!currentProject) {
        return;
    }
    console.log('手动刷新日志...');
    
    // 手动刷新时保持tail模式，读取最新内容
    if (!isTailMode) {
        isTailMode = true;
        tailLines = 500;
        document.getElementById('currentFilePath').textContent = currentProject.logFilePath + ' (显示最后500行)';
    }
    
    loadLog();
}

/**
 * 渲染日志内容
 */
function renderLog(logData) {
    const logContent = document.getElementById('logContent');
    
    if (!logData.fileExists) {
        logContent.innerHTML = `
            <div class="error-message">
                <svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <circle cx="12" cy="12" r="10"/>
                    <line x1="12" y1="8" x2="12" y2="12"/>
                    <line x1="12" y1="16" x2="12.01" y2="16"/>
                </svg>
                <p>${escapeHtml(logData.errorMessage || '文件不存在')}</p>
            </div>
        `;
        document.getElementById('pagination').style.display = 'none';
        return;
    }
    
    if (!logData.content || logData.content.length === 0) {
        logContent.innerHTML = `
            <div class="info-message">
                <p>日志文件为空</p>
            </div>
        `;
        document.getElementById('pagination').style.display = 'none';
        return;
    }
    
    // 渲染日志行
    let lines;
    if (isTailMode) {
        // Tail模式：显示实际行号（从总行数倒推）
        const startLineNumber = Math.max(1, logData.totalLines - logData.content.length + 1);
        lines = logData.content.map((line, index) => {
            const lineNumber = startLineNumber + index;
            return `<div class="log-line"><span class="line-number">${lineNumber}</span><span class="line-content">${escapeHtml(line)}</span></div>`;
        }).join('');
    } else {
        // 普通分页模式
        lines = logData.content.map((line, index) => {
            const lineNumber = (currentPage - 1) * pageSize + index + 1;
            return `<div class="log-line"><span class="line-number">${lineNumber}</span><span class="line-content">${escapeHtml(line)}</span></div>`;
        }).join('');
    }
    
    logContent.innerHTML = `<div class="log-lines">${lines}</div>`;
    
    
    // 更新分页信息
    totalPages = logData.totalPages;
    totalLines = logData.totalLines;
    
    if (isTailMode) {
        // Tail模式：隐藏分页控件，显示提示信息
        document.getElementById('pagination').style.display = 'none';
    } else {
        updatePagination();
    }
}

/**
 * 更新分页控件
 */
function updatePagination() {
    document.getElementById('pagination').style.display = 'flex';
    document.getElementById('paginationInfo').textContent = `第 ${currentPage} 页 / 共 ${totalPages} 页`;
    document.getElementById('totalLinesInfo').textContent = `总行数: ${totalLines}`;
    document.getElementById('pageInput').value = currentPage;
    document.getElementById('pageInput').max = totalPages;
    
    // 更新按钮状态
    document.getElementById('btnFirstPage').disabled = currentPage === 1;
    document.getElementById('btnPrevPage').disabled = currentPage === 1;
    document.getElementById('btnNextPage').disabled = currentPage === totalPages;
    document.getElementById('btnLastPage').disabled = currentPage === totalPages;
}

/**
 * 搜索日志
 */
async function searchLog() {
    if (!currentProject) {
        return;
    }
    
    const keyword = document.getElementById('searchKeyword').value.trim();
    if (!keyword) {
        showMessage('请输入搜索关键词', 'warning');
        return;
    }
    
    const caseSensitive = document.getElementById('caseSensitive').checked;
    const useRegex = document.getElementById('useRegex').checked;
    
    try {
        const url = `${API_BASE_URL}/logs/${currentProject.id}/search?keyword=${encodeURIComponent(keyword)}&caseSensitive=${caseSensitive}&regex=${useRegex}`;
        const response = await request(url);
        
        if (response.success) {
            isSearchMode = true;
            isTailMode = false; // 搜索时退出tail模式
            document.getElementById('currentFilePath').textContent = currentProject.logFilePath + ' (搜索结果)';
            renderLog(response.data);
        } else {
            showMessage(response.message, 'error');
        }
    } catch (error) {
        console.error('搜索日志失败:', error);
    }
}

/**
 * 清除搜索
 */
function clearSearch() {
    document.getElementById('searchKeyword').value = '';
    document.getElementById('caseSensitive').checked = false;
    document.getElementById('useRegex').checked = false;
    isSearchMode = false;
    
    // 清除搜索后回到tail模式
    isTailMode = true;
    tailLines = 500;
    currentPage = 1;
    
    if (currentProject) {
        document.getElementById('currentFilePath').textContent = currentProject.logFilePath + ' (显示最后500行)';
    }
    
    loadLog();
}

/**
 * 下载日志
 */
function downloadLog() {
    if (!currentProject) {
        return;
    }
    
    const url = `${API_BASE_URL}/logs/${currentProject.id}/download`;
    window.open(url, '_blank');
}

/**
 * 清空日志视图
 */
function clearLogView() {
    document.getElementById('currentProjectName').textContent = '日志查看器';
    document.getElementById('currentFilePath').textContent = '请选择一个项目查看日志';
    document.getElementById('headerActions').style.display = 'none';
    document.getElementById('searchBar').style.display = 'none';
    document.getElementById('pagination').style.display = 'none';
    
    const logContent = document.getElementById('logContent');
    logContent.innerHTML = `
        <div class="welcome-message">
            <svg width="64" height="64" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/>
                <polyline points="14 2 14 8 20 8"/>
                <line x1="16" y1="13" x2="8" y2="13"/>
                <line x1="16" y1="17" x2="8" y2="17"/>
                <polyline points="10 9 9 9 8 9"/>
            </svg>
            <p>选择左侧项目开始查看日志</p>
        </div>
    `;
}

// ==================== 页面初始化 ====================

document.addEventListener('DOMContentLoaded', function() {
    // 加载项目列表
    loadProjects();
    
    // 项目表单相关
    document.getElementById('btnShowAddProject').addEventListener('click', showAddProjectForm);
    document.getElementById('btnCloseForm').addEventListener('click', hideProjectForm);
    document.getElementById('btnCancelForm').addEventListener('click', hideProjectForm);
    document.getElementById('projectForm').addEventListener('submit', submitProjectForm);
    
    // 日志操作相关
    document.getElementById('btnManualRefresh').addEventListener('click', manualRefresh);
    document.getElementById('btnDownload').addEventListener('click', downloadLog);
    
    // 搜索相关
    document.getElementById('btnSearch').addEventListener('click', searchLog);
    document.getElementById('btnClearSearch').addEventListener('click', clearSearch);
    document.getElementById('searchKeyword').addEventListener('keypress', (e) => {
        if (e.key === 'Enter') {
            searchLog();
        }
    });
    
    // 分页相关（点击分页时退出tail模式）
    document.getElementById('btnFirstPage').addEventListener('click', () => {
        isTailMode = false;
        currentPage = 1;
        if (currentProject) {
            document.getElementById('currentFilePath').textContent = currentProject.logFilePath;
        }
        loadLog();
    });
    document.getElementById('btnPrevPage').addEventListener('click', () => {
        if (currentPage > 1) {
            isTailMode = false;
            currentPage--;
            if (currentProject) {
                document.getElementById('currentFilePath').textContent = currentProject.logFilePath;
            }
            loadLog();
        }
    });
    document.getElementById('btnNextPage').addEventListener('click', () => {
        if (currentPage < totalPages) {
            isTailMode = false;
            currentPage++;
            if (currentProject) {
                document.getElementById('currentFilePath').textContent = currentProject.logFilePath;
            }
            loadLog();
        }
    });
    document.getElementById('btnLastPage').addEventListener('click', () => {
        isTailMode = false;
        currentPage = totalPages;
        if (currentProject) {
            document.getElementById('currentFilePath').textContent = currentProject.logFilePath;
        }
        loadLog();
    });
    document.getElementById('btnGotoPage').addEventListener('click', () => {
        const page = parseInt(document.getElementById('pageInput').value);
        if (page >= 1 && page <= totalPages) {
            isTailMode = false;
            currentPage = page;
            if (currentProject) {
                document.getElementById('currentFilePath').textContent = currentProject.logFilePath;
            }
            loadLog();
        }
    });
    document.getElementById('pageSizeSelect').addEventListener('change', (e) => {
        isTailMode = false;
        pageSize = parseInt(e.target.value);
        currentPage = 1;
        if (currentProject) {
            document.getElementById('currentFilePath').textContent = currentProject.logFilePath;
        }
        loadLog();
    });
});
