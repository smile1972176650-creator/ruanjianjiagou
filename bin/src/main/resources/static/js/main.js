// 全局变量
let currentUserId = 'user001';
let currentUser = null;

// 页面加载完成后初始化
document.addEventListener('DOMContentLoaded', function() {
    initializeUser();
    refreshLogs();
    setupContentItemClickHandlers();
    // 确保首页图片初始显示
    showHeroImage();
});

// 显示首页图片
function showHeroImage() {
    const heroImageContainer = document.getElementById('heroImageContainer');
    if (heroImageContainer) {
        heroImageContainer.classList.remove('hidden');
    }
}

// 隐藏首页图片
function hideHeroImage() {
    const heroImageContainer = document.getElementById('heroImageContainer');
    if (heroImageContainer) {
        heroImageContainer.classList.add('hidden');
    }
}

// 设置内容项点击事件处理
function setupContentItemClickHandlers() {
    // 使用事件委托处理列表项点击
    document.addEventListener('click', function(e) {
        const item = e.target.closest('.content-item');
        if (item) {
            const contentType = item.getAttribute('data-content-type');
            const contentId = item.getAttribute('data-content-id');
            if (contentType && contentId) {
                displayContent(contentType, contentId);
            }
        }
    });
}

// 初始化用户信息
function initializeUser() {
    const formData = new URLSearchParams();
    formData.append('userId', currentUserId);
    
    fetch('/api/switchUser', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: formData
    })
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                currentUser = data.user;
                updateUserInfo();
            }
        })
        .catch(error => {
            console.error('Error:', error);
        });
}

// 更新用户信息显示
function updateUserInfo() {
    if (currentUser) {
        document.getElementById('userName').textContent = currentUser.username;
        const badge = document.getElementById('userBadge');
        badge.className = 'user-badge ' + (currentUser.isVip ? 'vip' : 'normal');
        badge.querySelector('span').textContent = currentUser.isVip ? 'VIP用户' : '普通用户';
        
        const quotaInfo = document.getElementById('quotaInfo');
        if (currentUser.isVip) {
            quotaInfo.innerHTML = '<span>配额：无限制</span>';
        } else {
            quotaInfo.innerHTML = `<span>配额：${currentUser.usedQuota}/${currentUser.dailyQuota}</span>`;
        }
    }
}

// 切换用户
function switchUser() {
    currentUserId = currentUserId === 'user001' ? 'user002' : 'user001';
    
    const formData = new URLSearchParams();
    formData.append('userId', currentUserId);
    
    fetch('/api/switchUser', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: formData
    })
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                currentUser = data.user;
                updateUserInfo();
                document.getElementById('contentDisplay').innerHTML = 
                    '<div class="welcome-message"><p>用户已切换，请重新选择内容...</p></div>';
                // 显示首页图片
                showHeroImage();
                // 清空统计和流程
                document.getElementById('statsContent').innerHTML = '<p style="color: var(--text-muted);">暂无统计数据</p>';
                document.getElementById('flowContent').innerHTML = '<p style="color: var(--text-muted);">暂无流程记录</p>';
            } else {
                alert('切换用户失败: ' + (data.message || '未知错误'));
            }
        })
        .catch(error => {
            console.error('Error:', error);
            alert('切换用户失败: ' + error.message);
        });
}

// 切换标签页
function switchTab(type) {
    document.querySelectorAll('.tab-btn').forEach(btn => btn.classList.remove('active'));
    document.querySelectorAll('.tab-content').forEach(content => content.classList.remove('active'));
    
    if (type === 'books') {
        document.querySelector('.tab-btn:first-child').classList.add('active');
        document.getElementById('booksTab').classList.add('active');
    } else {
        document.querySelector('.tab-btn:last-child').classList.add('active');
        document.getElementById('musicTab').classList.add('active');
    }
}

// 显示内容
function displayContent(contentType, contentId) {
    const proxyType = document.querySelector('input[name="proxyType"]:checked').value;
    
    const formData = new URLSearchParams();
    formData.append('userId', currentUserId);
    formData.append('contentType', contentType);
    formData.append('contentId', contentId);
    formData.append('proxyType', proxyType);
    
    // 显示加载状态
    document.getElementById('contentDisplay').innerHTML = 
        '<div class="welcome-message"><p>正在加载内容...</p></div>';
    
    fetch('/api/display', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: formData
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            displayContentResult(data);
            updateStats(data);
            updateProxyFlow(data);
            updateUserInfo();
            refreshLogs();
        } else {
            document.getElementById('contentDisplay').innerHTML = 
                '<div class="welcome-message"><p style="color: red;">错误: ' + data.message + '</p></div>';
        }
    })
    .catch(error => {
        console.error('Error:', error);
        document.getElementById('contentDisplay').innerHTML = 
            '<div class="welcome-message"><p style="color: red;">加载失败: ' + error.message + '</p></div>';
    });
}

// 显示内容结果（已更新，包含收藏功能）

// 格式化内容（保留换行）
function formatContent(content) {
    if (!content) return '';
    return escapeHtml(content).replace(/\n/g, '<br>');
}

// HTML转义
function escapeHtml(text) {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

// 更新统计信息
function updateStats(data) {
    const statsContent = document.getElementById('statsContent');
    let html = `
        <div class="stats-item"><strong>总访问次数：</strong>${data.stats.totalAccess}</div>
        <div class="stats-item"><strong>平均响应时间：</strong>${data.stats.avgResponseTime}ms</div>
        <div class="stats-item"><strong>访问内容数：</strong>${data.stats.uniqueContent}</div>
    `;
    
    if (data.cacheStats) {
        html += `
            <div class="stats-item" style="margin-top: 10px; padding-top: 10px; border-top: 1px solid #ddd;">
                <strong>缓存统计：</strong><br>
                缓存条目数：${data.cacheStats.cacheSize}<br>
                缓存命中：${data.cacheStats.hits}次<br>
                缓存未命中：${data.cacheStats.misses}次<br>
                缓存命中率：${data.cacheStats.hitRate}%
            </div>
        `;
    }
    
    statsContent.innerHTML = html;
}

// 更新代理流程
function updateProxyFlow(data) {
    const flowContent = document.getElementById('flowContent');
    
    if (data.proxySteps && data.proxySteps.length > 0) {
        let html = '';
        data.proxySteps.forEach(step => {
            html += `
                <div class="flow-step">
                    <div><strong>${escapeHtml(step.step)}</strong></div>
                    <div class="flow-step-time">[${escapeHtml(step.timeString)}]</div>
                    <div class="flow-step-desc">└─ ${escapeHtml(step.description)}</div>
                </div>
            `;
        });
        flowContent.innerHTML = html;
    } else {
        flowContent.innerHTML = '<p>暂无流程记录</p>';
    }
}

// 刷新日志
function refreshLogs() {
    fetch('/api/logs')
        .then(response => response.json())
        .then(data => {
            const logContent = document.getElementById('logContent');
            if (data.logs && data.logs.length > 0) {
                let html = '';
                data.logs.forEach(log => {
                    html += `<div class="log-entry">${escapeHtml(log)}</div>`;
                });
                logContent.innerHTML = html;
                logContent.scrollTop = logContent.scrollHeight;
            } else {
                logContent.innerHTML = '<div class="log-entry">暂无日志记录</div>';
            }
        })
        .catch(error => {
            console.error('Error:', error);
        });
}

// 清空缓存
function clearCache() {
    fetch('/api/clearCache', {
        method: 'POST'
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            alert('缓存已清空！');
            // 刷新统计信息
            const statsContent = document.getElementById('statsContent');
            statsContent.innerHTML = '<p>缓存已清空，请重新访问内容以查看新的统计信息</p>';
        } else {
            alert(data.message);
        }
    })
    .catch(error => {
        console.error('Error:', error);
        alert('清空缓存失败: ' + error.message);
    });
}

// 设置试听模式（限制播放时长）
function setupPreviewMode() {
    const audio = document.getElementById('musicPlayer');
    if (!audio) return;
    
    let hasStopped = false;
    const previewDuration = 30; // 试听30秒
    
    audio.addEventListener('timeupdate', function() {
        if (!hasStopped && audio.currentTime >= previewDuration) {
            audio.pause();
            hasStopped = true;
            setTimeout(() => {
                alert('试听时间已到（30秒），完整版请升级VIP会员！');
            }, 100);
        }
    });
    
    audio.addEventListener('play', function() {
        if (hasStopped) {
            audio.pause();
            audio.currentTime = previewDuration;
            setTimeout(() => {
                alert('试听时间已到，完整版请升级VIP会员！');
            }, 100);
        }
    });
}

// ========== 新增功能：用户管理 ==========

// 显示登录模态框
function showLoginModal() {
    document.getElementById('loginModal').style.display = 'block';
    switchModalTab('login');
}

// 关闭登录模态框
function closeLoginModal() {
    document.getElementById('loginModal').style.display = 'none';
    document.getElementById('modalMessage').textContent = '';
}

// 切换模态框标签
function switchModalTab(tab) {
    const loginForm = document.getElementById('loginForm');
    const registerForm = document.getElementById('registerForm');
    const tabs = document.querySelectorAll('.modal-tab-btn');
    
    tabs.forEach(t => t.classList.remove('active'));
    
    if (tab === 'login') {
        loginForm.style.display = 'block';
        registerForm.style.display = 'none';
        tabs[0].classList.add('active');
    } else {
        loginForm.style.display = 'none';
        registerForm.style.display = 'block';
        tabs[1].classList.add('active');
    }
    document.getElementById('modalMessage').textContent = '';
}

// 执行登录
function performLogin() {
    const username = document.getElementById('loginUsername').value;
    const password = document.getElementById('loginPassword').value;
    
    if (!username || !password) {
        document.getElementById('modalMessage').textContent = '请输入用户名和密码';
        document.getElementById('modalMessage').style.color = 'var(--error)';
        return;
    }
    
    const formData = new URLSearchParams();
    formData.append('username', username);
    formData.append('password', password);
    
    fetch('/api/login', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: formData
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            currentUser = data.user;
            currentUserId = data.user.userId;
            updateUserInfo();
            closeLoginModal();
            alert('登录成功！');
        } else {
            document.getElementById('modalMessage').textContent = data.message || '登录失败';
            document.getElementById('modalMessage').style.color = 'var(--error)';
        }
    })
    .catch(error => {
        console.error('Error:', error);
        document.getElementById('modalMessage').textContent = '登录失败: ' + error.message;
        document.getElementById('modalMessage').style.color = 'var(--error)';
    });
}

// 执行注册
function performRegister() {
    const username = document.getElementById('registerUsername').value;
    const password = document.getElementById('registerPassword').value;
    const email = document.getElementById('registerEmail').value;
    
    if (!username || !password || !email) {
        document.getElementById('modalMessage').textContent = '请填写所有字段';
        document.getElementById('modalMessage').style.color = 'var(--error)';
        return;
    }
    
    if (password.length < 6) {
        document.getElementById('modalMessage').textContent = '密码长度至少6位';
        document.getElementById('modalMessage').style.color = 'var(--error)';
        return;
    }
    
    const formData = new URLSearchParams();
    formData.append('username', username);
    formData.append('password', password);
    formData.append('email', email);
    
    fetch('/api/register', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: formData
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            currentUser = data.user;
            currentUserId = data.user.userId;
            updateUserInfo();
            closeLoginModal();
            alert('注册成功！已自动登录');
        } else {
            document.getElementById('modalMessage').textContent = data.message || '注册失败';
            document.getElementById('modalMessage').style.color = 'var(--error)';
        }
    })
    .catch(error => {
        console.error('Error:', error);
        document.getElementById('modalMessage').textContent = '注册失败: ' + error.message;
        document.getElementById('modalMessage').style.color = 'var(--error)';
    });
}

// 显示用户统计
function showUserStats() {
    if (!currentUserId) {
        alert('请先登录');
        return;
    }
    
    document.getElementById('userStatsModal').style.display = 'block';
    document.getElementById('userStatsContent').innerHTML = '<p class="text-muted">加载中...</p>';
    
    fetch('/api/statistics/user?userId=' + currentUserId)
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                const stats = data.statistics;
                let html = `
                    <div class="stats-display-item">
                        <strong>用户名：</strong>${escapeHtml(stats.username)}<br>
                        <strong>用户级别：</strong>${stats.level}<br>
                        <strong>总访问次数：</strong>${stats.totalAccess}次<br>
                        <strong>今日配额：</strong>${stats.usedQuota}/${stats.dailyQuota}<br>
                        <strong>注册天数：</strong>${stats.registerDays}天
                    </div>
                `;
                document.getElementById('userStatsContent').innerHTML = html;
            } else {
                document.getElementById('userStatsContent').innerHTML = 
                    '<p class="text-muted">获取统计信息失败</p>';
            }
        })
        .catch(error => {
            console.error('Error:', error);
            document.getElementById('userStatsContent').innerHTML = 
                '<p class="text-muted">加载失败</p>';
        });
}

// 关闭用户统计模态框
function closeUserStatsModal() {
    document.getElementById('userStatsModal').style.display = 'none';
}

// ========== 新增功能：搜索 ==========

// 执行搜索
function performSearch() {
    const keyword = document.getElementById('searchInput').value.trim();
    const type = document.getElementById('searchType').value;
    
    if (!keyword) {
        alert('请输入搜索关键词');
        return;
    }
    
    let url = '/api/search?keyword=' + encodeURIComponent(keyword);
    if (type) {
        url += '&type=' + encodeURIComponent(type);
    }
    
    fetch(url)
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                displaySearchResults(data.results);
            } else {
                alert('搜索失败: ' + data.message);
            }
        })
        .catch(error => {
            console.error('Error:', error);
            alert('搜索失败: ' + error.message);
        });
}

// 显示搜索结果
function displaySearchResults(results) {
    if (!results || results.length === 0) {
        document.getElementById('contentDisplay').innerHTML = 
            '<div class="welcome-message"><p>未找到相关内容</p></div>';
        return;
    }
    
    let html = '<div class="search-results"><h3>内容列表（共' + results.length + '项）</h3><ul class="search-result-list">';
    results.forEach(result => {
        html += `
            <li class="search-result-item" 
                onclick="displayContent('${escapeHtml(result.contentType)}', '${escapeHtml(result.contentId)}')">
                <span class="result-type">[${escapeHtml(result.contentType)}]</span>
                <span class="result-title">${escapeHtml(result.title)}</span>
            </li>
        `;
    });
    html += '</ul></div>';
    
    document.getElementById('contentDisplay').innerHTML = html;
}

// 显示热门内容
function showPopular() {
    fetch('/api/popular?limit=10')
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                document.getElementById('searchInput').value = '';
                if (data.results && data.results.length > 0) {
                    displaySearchResults(data.results);
                } else {
                    document.getElementById('contentDisplay').innerHTML = 
                        '<div class="welcome-message"><p>暂无热门内容</p></div>';
                }
            } else {
                alert('加载热门内容失败: ' + (data.message || '未知错误'));
            }
        })
        .catch(error => {
            console.error('Error:', error);
            alert('加载热门内容失败: ' + error.message);
        });
}

// 显示推荐内容
function showRecommendations() {
    if (!currentUserId) {
        alert('请先登录');
        return;
    }
    
    fetch('/api/recommend?userId=' + currentUserId + '&limit=5')
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                document.getElementById('searchInput').value = '';
                if (data.results && data.results.length > 0) {
                    displaySearchResults(data.results);
                } else {
                    document.getElementById('contentDisplay').innerHTML = 
                        '<div class="welcome-message"><p>暂无推荐内容</p></div>';
                }
            } else {
                alert('加载推荐内容失败: ' + (data.message || '未知错误'));
            }
        })
        .catch(error => {
            console.error('Error:', error);
            alert('加载推荐内容失败: ' + error.message);
        });
}

// 搜索框回车事件
document.addEventListener('DOMContentLoaded', function() {
    const searchInput = document.getElementById('searchInput');
    if (searchInput) {
        searchInput.addEventListener('keypress', function(e) {
            if (e.key === 'Enter') {
                performSearch();
            }
        });
    }
});

// ========== 新增功能：收藏 ==========

let currentContentId = null;
let currentContentType = null;

// 显示内容结果（包含收藏功能）
function displayContentResult(data) {
    currentContentId = data.contentId;
    currentContentType = data.contentType;
    
    const contentDisplay = document.getElementById('contentDisplay');
    const statusIcon = data.isFullContent ? '✅' : '🔒';
    const statusText = data.isFullContent ? '完整内容' : '试读/试听内容';
    
    // 显示收藏按钮（如果已登录）
    if (currentUserId) {
        document.getElementById('contentActions').style.display = 'block';
        updateFavoriteButton();
    } else {
        document.getElementById('contentActions').style.display = 'none';
    }
    
    let html = `
        <div class="content-item">
            <div class="content-title">${escapeHtml(data.title)}</div>
            <div class="content-meta">
                <strong>内容ID：</strong>${escapeHtml(data.contentId)}<br>
                <strong>状态：</strong>${statusIcon} ${statusText}<br>
                <strong>响应时间：</strong>${data.responseTime}ms<br>
                <strong>提示：</strong>${escapeHtml(data.message)}
            </div>
    `;
    
    // 如果是音乐且有URL，添加播放器
    if (data.contentType === '音乐' && data.musicUrl) {
        const musicUrl = escapeHtml(data.musicUrl);
        let mimeType = 'audio/mpeg';
        if (musicUrl.endsWith('.mgg')) {
            mimeType = 'audio/mpeg';
        } else if (musicUrl.endsWith('.mp3')) {
            mimeType = 'audio/mpeg';
        } else if (musicUrl.endsWith('.wav')) {
            mimeType = 'audio/wav';
        } else if (musicUrl.endsWith('.ogg')) {
            mimeType = 'audio/ogg';
        }
        
        html += `
            <div class="music-player-container">
                <audio id="musicPlayer" controls preload="metadata" style="width: 100%; margin: 20px 0;">
                    <source src="${musicUrl}" type="${mimeType}">
                    <source src="${musicUrl}" type="audio/mpeg">
                    <source src="${musicUrl}" type="audio/wav">
                    <p style="color: var(--error); padding: 20px; text-align: center;">
                        您的浏览器不支持此音频格式。如果文件是.mgg格式，可能需要转换为mp3格式才能播放。
                        <br><br>
                        <a href="${musicUrl}" download style="color: var(--primary); text-decoration: underline;">点击下载音频文件</a>
                    </p>
                </audio>
                <div class="player-info">
                    <p>
                        ${data.isFullContent ? '🎵 完整播放模式' : '🔒 试听模式（前30秒）'}
                    </p>
                    ${musicUrl.endsWith('.mgg') ? '<p style="font-size: 12px; color: var(--warning); margin-top: 8px;">提示：.mgg格式可能不被所有浏览器支持，如无法播放请转换为mp3格式</p>' : ''}
                </div>
            </div>
        `;
    }
    
    html += `
            <div class="content-text">${formatContent(data.content)}</div>
        </div>
    `;
    
    contentDisplay.innerHTML = html;
    
    // 如果是试听模式，限制播放时长
    if (data.contentType === '音乐' && !data.isFullContent && data.musicUrl) {
        setupPreviewMode();
    }
}

// 更新收藏按钮状态
function updateFavoriteButton() {
    if (!currentUserId || !currentContentId) {
        document.getElementById('contentActions').style.display = 'none';
        return;
    }
    
    fetch('/api/favorite/list?userId=' + currentUserId)
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                const isFavorite = data.favorites.some(f => f.contentId === currentContentId);
                const favoriteIcon = document.getElementById('favoriteIcon');
                const favoriteText = document.getElementById('favoriteText');
                
                if (isFavorite) {
                    favoriteIcon.textContent = '⭐';
                    favoriteText.textContent = '已收藏';
                } else {
                    favoriteIcon.textContent = '☆';
                    favoriteText.textContent = '收藏';
                }
            }
        })
        .catch(error => {
            console.error('Error:', error);
        });
}

// 切换收藏状态
function toggleFavorite() {
    if (!currentUserId || !currentContentId) {
        alert('请先登录并选择内容');
        return;
    }
    
    // 先检查是否已收藏
    fetch('/api/favorite/list?userId=' + currentUserId)
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                const isFavorite = data.favorites.some(f => f.contentId === currentContentId);
                
                const formData = new URLSearchParams();
                formData.append('userId', currentUserId);
                formData.append('contentId', currentContentId);
                
                const url = isFavorite ? '/api/favorite/remove' : '/api/favorite/add';
                
                fetch(url, {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/x-www-form-urlencoded',
                    },
                    body: formData
                })
                .then(response => response.json())
                .then(result => {
                    if (result.success) {
                        updateFavoriteButton();
                        alert(isFavorite ? '已取消收藏' : '收藏成功');
                    } else {
                        alert(result.message || '操作失败');
                    }
                })
                .catch(error => {
                    console.error('Error:', error);
                    alert('操作失败: ' + error.message);
                });
            }
        })
        .catch(error => {
            console.error('Error:', error);
            alert('检查收藏状态失败');
        });
}

// 显示收藏列表
function showFavorites() {
    if (!currentUserId) {
        alert('请先登录');
        return;
    }
    
    document.getElementById('favoritesModal').style.display = 'block';
    document.getElementById('favoritesList').innerHTML = '<p class="text-muted">加载中...</p>';
    
    fetch('/api/favorite/list?userId=' + currentUserId)
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                if (data.favorites.length === 0) {
                    document.getElementById('favoritesList').innerHTML = 
                        '<p class="text-muted">暂无收藏内容</p>';
                } else {
                    let html = '<ul class="favorites-list-items">';
                    data.favorites.forEach(item => {
                        html += `
                            <li class="favorite-item" 
                                onclick="displayContent('${escapeHtml(item.contentType)}', '${escapeHtml(item.contentId)}'); closeFavoritesModal();">
                                <span class="favorite-type">[${escapeHtml(item.contentType)}]</span>
                                <span class="favorite-title">${escapeHtml(item.title)}</span>
                            </li>
                        `;
                    });
                    html += '</ul>';
                    document.getElementById('favoritesList').innerHTML = html;
                }
            } else {
                document.getElementById('favoritesList').innerHTML = 
                    '<p class="text-muted">加载失败</p>';
            }
        })
        .catch(error => {
            console.error('Error:', error);
            document.getElementById('favoritesList').innerHTML = 
                '<p class="text-muted">加载失败</p>';
        });
}

// 关闭收藏列表模态框
function closeFavoritesModal() {
    document.getElementById('favoritesModal').style.display = 'none';
}

// ========== 新增功能：导出 ==========

// 导出日志
function exportLogs() {
    fetch('/api/export/logs', {
        method: 'POST'
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            alert('日志导出成功！文件：' + data.filePath);
        } else {
            alert('导出失败: ' + data.message);
        }
    })
    .catch(error => {
        console.error('Error:', error);
        alert('导出失败: ' + error.message);
    });
}

// 导出统计报表
function exportStatistics() {
    fetch('/api/export/statistics', {
        method: 'POST'
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            alert('统计报表导出成功！文件：' + data.filePath);
        } else {
            alert('导出失败: ' + data.message);
        }
    })
    .catch(error => {
        console.error('Error:', error);
        alert('导出失败: ' + error.message);
    });
}

// 点击模态框外部关闭
window.onclick = function(event) {
    const loginModal = document.getElementById('loginModal');
    const favoritesModal = document.getElementById('favoritesModal');
    const userStatsModal = document.getElementById('userStatsModal');
    const performanceModal = document.getElementById('performanceModal');
    const proxyComparisonModal = document.getElementById('proxyComparisonModal');
    const historyModal = document.getElementById('historyModal');
    
    if (event.target === loginModal) {
        closeLoginModal();
    }
    if (event.target === favoritesModal) {
        closeFavoritesModal();
    }
    if (event.target === userStatsModal) {
        closeUserStatsModal();
    }
    if (event.target === performanceModal) {
        closePerformanceModal();
    }
    if (event.target === proxyComparisonModal) {
        closeProxyComparisonModal();
    }
    if (event.target === historyModal) {
        closeHistoryModal();
    }
}

// ========== 新增功能：性能监控 ==========

// 显示性能监控
function showPerformanceStats() {
    fetch('/api/performance')
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                const stats = data.data;
                let html = `
                    <div class="performance-stats">
                        <h3>性能统计</h3>
                        <div class="stat-item">
                            <strong>总调用次数：</strong> ${stats.totalCalls}
                        </div>
                        <div class="stat-item">
                            <strong>平均响应时间：</strong> ${stats.averageResponseTime.toFixed(2)} ms
                        </div>
                        <div class="stat-item">
                            <strong>最大响应时间：</strong> ${stats.maxResponseTime} ms
                        </div>
                        <div class="stat-item">
                            <strong>最小响应时间：</strong> ${stats.minResponseTime} ms
                        </div>
                        <h4>最近10次调用记录</h4>
                        <div class="recent-records">
                `;
                
                if (stats.recentRecords && stats.recentRecords.length > 0) {
                    html += '<table class="records-table"><tr><th>用户ID</th><th>内容ID</th><th>响应时间(ms)</th><th>时间戳</th></tr>';
                    stats.recentRecords.forEach(record => {
                        const date = new Date(record.timestamp);
                        html += `<tr>
                            <td>${escapeHtml(record.userId)}</td>
                            <td>${escapeHtml(record.contentId)}</td>
                            <td>${record.responseTime}</td>
                            <td>${date.toLocaleString()}</td>
                        </tr>`;
                    });
                    html += '</table>';
                } else {
                    html += '<p class="text-muted">暂无记录</p>';
                }
                
                html += `
                        </div>
                        <button type="button" class="btn btn-secondary" onclick="PerformanceMonitorProxy.reset && PerformanceMonitorProxy.reset()">重置统计</button>
                    </div>
                `;
                
                // 创建或更新模态框
                let modal = document.getElementById('performanceModal');
                if (!modal) {
                    modal = document.createElement('div');
                    modal.id = 'performanceModal';
                    modal.className = 'modal';
                    modal.innerHTML = `
                        <div class="modal-content">
                            <span class="close" onclick="closePerformanceModal()">&times;</span>
                            <div id="performanceContent"></div>
                        </div>
                    `;
                    document.body.appendChild(modal);
                }
                
                document.getElementById('performanceContent').innerHTML = html;
                modal.style.display = 'block';
            } else {
                alert('获取性能统计失败: ' + data.message);
            }
        })
        .catch(error => {
            console.error('Error:', error);
            alert('获取性能统计失败: ' + error.message);
        });
}

// 关闭性能监控模态框
function closePerformanceModal() {
    const modal = document.getElementById('performanceModal');
    if (modal) {
        modal.style.display = 'none';
    }
}

// ========== 新增功能：代理模式对比 ==========

// 显示代理模式对比
function showProxyComparison() {
    const comparison = {
        '静态代理': {
            '实现方式': '手动创建代理类',
            '优点': '类型安全、代码清晰、编译时确定',
            '缺点': '需要为每个真实主题创建代理类',
            '适用场景': '代理类数量少、需要强类型检查',
            '性能': '高（直接调用）'
        },
        '动态代理': {
            '实现方式': 'Java反射机制',
            '优点': '一个代理类可代理多个真实主题、代码复用性高',
            '缺点': '性能略低（反射调用有开销）、代码相对复杂',
            '适用场景': '代理类数量多、需要通用代理逻辑',
            '性能': '中（反射调用）'
        },
        '缓存代理': {
            '实现方式': '在代理层添加缓存',
            '优点': '显著提高性能、减少对真实服务的调用',
            '缺点': '需要注意缓存一致性问题',
            '适用场景': '重复访问频繁、性能要求高',
            '性能': '极高（缓存命中时）'
        },
        '频率限制代理': {
            '实现方式': '在代理层添加访问频率控制',
            '优点': '保护系统资源、防止恶意访问',
            '缺点': '可能影响正常用户的高频访问',
            '适用场景': '需要防止恶意刷取、保护系统资源',
            '性能': '高（增加少量检查开销）'
        },
        '性能监控代理': {
            '实现方式': '在代理层添加性能监控',
            '优点': '实时监控系统性能、便于优化',
            '缺点': '增加少量性能开销',
            '适用场景': '需要性能监控和分析',
            '性能': '高（增加少量统计开销）'
        },
        '组合代理': {
            '实现方式': '多个代理组合使用',
            '优点': '功能全面、可以同时实现多种功能',
            '缺点': '调用链较长、可能影响性能',
            '适用场景': '需要多种代理功能',
            '性能': '中（取决于组合的代理数量）'
        }
    };
    
    let html = `
        <div class="proxy-comparison">
            <h3>代理模式对比</h3>
            <table class="comparison-table">
                <tr>
                    <th>代理类型</th>
                    <th>实现方式</th>
                    <th>优点</th>
                    <th>缺点</th>
                    <th>适用场景</th>
                    <th>性能</th>
                </tr>
    `;
    
    for (const [type, info] of Object.entries(comparison)) {
        html += `<tr>
            <td><strong>${type}</strong></td>
            <td>${escapeHtml(info['实现方式'])}</td>
            <td>${escapeHtml(info['优点'])}</td>
            <td>${escapeHtml(info['缺点'])}</td>
            <td>${escapeHtml(info['适用场景'])}</td>
            <td>${escapeHtml(info['性能'])}</td>
        </tr>`;
    }
    
    html += `
            </table>
            <div class="comparison-note">
                <p><strong>说明：</strong></p>
                <ul>
                    <li>代理模式可以在不修改业务代码的情况下，添加权限控制、性能优化、监控等功能</li>
                    <li>不同的代理模式适用于不同的场景，可以根据实际需求选择合适的代理类型</li>
                    <li>多个代理可以组合使用，形成代理链，实现更复杂的功能</li>
                </ul>
            </div>
        </div>
    `;
    
    // 创建或更新模态框
    let modal = document.getElementById('proxyComparisonModal');
    if (!modal) {
        modal = document.createElement('div');
        modal.id = 'proxyComparisonModal';
        modal.className = 'modal';
        modal.innerHTML = `
            <div class="modal-content" style="max-width: 90%; max-height: 90%; overflow: auto;">
                <span class="close" onclick="closeProxyComparisonModal()">&times;</span>
                <div id="proxyComparisonContent"></div>
            </div>
        `;
        document.body.appendChild(modal);
    }
    
    document.getElementById('proxyComparisonContent').innerHTML = html;
    modal.style.display = 'block';
}

// 关闭代理对比模态框
function closeProxyComparisonModal() {
    const modal = document.getElementById('proxyComparisonModal');
    if (modal) {
        modal.style.display = 'none';
    }
}

// ========== 新增功能：访问历史 ==========

// 显示访问历史
function showHistory() {
    if (!currentUserId) {
        alert('请先登录');
        return;
    }
    
    fetch(`/api/history/${currentUserId}`)
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                let html = `
                    <div class="history-list">
                        <h3>访问历史</h3>
                        <div class="history-actions">
                            <button type="button" class="btn btn-small btn-secondary" onclick="clearHistory()">清空历史</button>
                        </div>
                `;
                
                if (data.data && data.data.length > 0) {
                    html += '<ul class="history-items">';
                    data.data.forEach(record => {
                        html += `
                            <li class="history-item" 
                                onclick="displayContent('${escapeHtml(record.contentType)}', '${escapeHtml(record.contentId)}'); closeHistoryModal();">
                                <div class="history-item-header">
                                    <span class="history-type">[${escapeHtml(record.contentType)}]</span>
                                    <span class="history-title">${escapeHtml(record.title)}</span>
                                    ${record.isFullContent ? '<span class="history-badge">完整</span>' : '<span class="history-badge preview">试读</span>'}
                                </div>
                                <div class="history-item-time">${escapeHtml(record.accessTime)}</div>
                            </li>
                        `;
                    });
                    html += '</ul>';
                } else {
                    html += '<p class="text-muted">暂无访问历史</p>';
                }
                
                html += '</div>';
                
                // 创建或更新模态框
                let modal = document.getElementById('historyModal');
                if (!modal) {
                    modal = document.createElement('div');
                    modal.id = 'historyModal';
                    modal.className = 'modal';
                    modal.innerHTML = `
                        <div class="modal-content">
                            <span class="close" onclick="closeHistoryModal()">&times;</span>
                            <div id="historyContent"></div>
                        </div>
                    `;
                    document.body.appendChild(modal);
                }
                
                document.getElementById('historyContent').innerHTML = html;
                modal.style.display = 'block';
            } else {
                alert('获取访问历史失败: ' + data.message);
            }
        })
        .catch(error => {
            console.error('Error:', error);
            alert('获取访问历史失败: ' + error.message);
        });
}

// 关闭访问历史模态框
function closeHistoryModal() {
    const modal = document.getElementById('historyModal');
    if (modal) {
        modal.style.display = 'none';
    }
}

// 清空访问历史
function clearHistory() {
    if (!confirm('确定要清空访问历史吗？')) {
        return;
    }
    
    if (!currentUserId) {
        alert('请先登录');
        return;
    }
    
    fetch(`/api/history/${currentUserId}/clear`, {
        method: 'POST'
    })
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                alert('访问历史已清空');
                closeHistoryModal();
                showHistory(); // 刷新显示
            } else {
                alert('清空失败: ' + data.message);
            }
        })
        .catch(error => {
            console.error('Error:', error);
            alert('清空失败: ' + error.message);
        });
}

