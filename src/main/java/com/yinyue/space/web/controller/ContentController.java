package com.yinyue.space.web.controller;

import com.yinyue.space.entity.User;
import com.yinyue.space.proxy.CacheProxy;
import com.yinyue.space.proxy.ContentProxy;
import com.yinyue.space.proxy.DynamicProxy;
import com.yinyue.space.proxy.RateLimitProxy;
import com.yinyue.space.proxy.PerformanceMonitorProxy;
import com.yinyue.space.service.BookServiceImpl;
import com.yinyue.space.service.IContentService;
import com.yinyue.space.service.MusicServiceImpl;
import com.yinyue.space.util.AuditLogger;
import com.yinyue.space.util.DataManager;
import com.yinyue.space.util.ProxyMonitor;
import com.yinyue.space.util.HistoryManager;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 内容控制器
 */
@Controller
public class ContentController {
    
    private CacheProxy cacheProxy;
    
    @GetMapping("/")
    public String index(Model model) {
        // 初始化数据
        String[] bookIds = DataManager.getAllBookIds();
        String[] musicIds = DataManager.getAllMusicIds();
        
        String[] bookTitles = new String[bookIds.length];
        for (int i = 0; i < bookIds.length; i++) {
            bookTitles[i] = DataManager.getBookTitle(bookIds[i]);
        }
        
        String[] musicTitles = new String[musicIds.length];
        for (int i = 0; i < musicIds.length; i++) {
            musicTitles[i] = DataManager.getMusicTitle(musicIds[i]);
        }
        
        model.addAttribute("bookIds", bookIds);
        model.addAttribute("bookTitles", bookTitles);
        model.addAttribute("musicIds", musicIds);
        model.addAttribute("musicTitles", musicTitles);
        
        // 默认用户
        User defaultUser = DataManager.getUser("user001");
        model.addAttribute("currentUser", defaultUser);
        
        return "index";
    }
    
    @PostMapping(value = "/api/display", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @ResponseBody
    public Map<String, Object> displayContent(
            @RequestParam String userId,
            @RequestParam String contentType,
            @RequestParam String contentId,
            @RequestParam String proxyType) {
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            User user = DataManager.getUser(userId);
            if (user == null) {
                result.put("success", false);
                result.put("message", "用户不存在");
                return result;
            }
            
            long startTime = System.currentTimeMillis();
            IContentService.ContentResult contentResult;
            IContentService realService = "书籍".equals(contentType) ? 
                new BookServiceImpl() : new MusicServiceImpl();
            
            // 根据代理类型创建代理（支持代理链）
            IContentService proxy = null;
            
            if ("static".equals(proxyType)) {
                proxy = new ContentProxy(contentType);
            } else if ("dynamic".equals(proxyType)) {
                proxy = DynamicProxy.createProxy(realService, contentType);
            } else if ("cache".equals(proxyType)) {
                // 缓存代理
                ContentProxy protectionProxy = new ContentProxy(contentType);
                if (cacheProxy == null) {
                    cacheProxy = new CacheProxy(protectionProxy);
                }
                proxy = cacheProxy;
            } else if ("ratelimit".equals(proxyType)) {
                // 频率限制代理
                ContentProxy protectionProxy = new ContentProxy(contentType);
                proxy = new RateLimitProxy(protectionProxy);
            } else if ("performance".equals(proxyType)) {
                // 性能监控代理
                ContentProxy protectionProxy = new ContentProxy(contentType);
                proxy = new PerformanceMonitorProxy(protectionProxy);
            } else if ("combined".equals(proxyType)) {
                // 组合代理：性能监控 -> 频率限制 -> 缓存 -> 保护代理
                ContentProxy protectionProxy = new ContentProxy(contentType);
                CacheProxy cache = cacheProxy == null ? new CacheProxy(protectionProxy) : cacheProxy;
                RateLimitProxy rateLimit = new RateLimitProxy(cache);
                proxy = new PerformanceMonitorProxy(rateLimit);
            } else {
                // 默认使用静态代理
                proxy = new ContentProxy(contentType);
            }
            
            // 调用代理
            if (proxy instanceof ContentProxy && "static".equals(proxyType)) {
                contentResult = ((ContentProxy) proxy).displayContentWithDelay(user, contentId);
            } else {
                contentResult = proxy.displayContent(user, contentId);
            }
            
            long endTime = System.currentTimeMillis();
            
            // 更新用户配额
            user = DataManager.getUser(userId); // 重新获取，因为配额可能已变化
            
            // 提取音乐URL（如果存在）
            String musicUrl = null;
            if ("音乐".equals(contentType)) {
                musicUrl = DataManager.getMusicUrl(contentId);
            }
            
            result.put("success", true);
            result.put("title", contentResult.getTitle());
            result.put("content", contentResult.getContent());
            result.put("contentId", contentResult.getContentId());
            result.put("isFullContent", contentResult.isFullContent());
            result.put("message", contentResult.getMessage());
            result.put("responseTime", endTime - startTime);
            result.put("contentType", contentType);
            if (musicUrl != null) {
                result.put("musicUrl", musicUrl);
            }
            // 使用HashMap替代Map.of()（Java 8兼容）
            Map<String, Object> userMap = new HashMap<>();
            userMap.put("username", user.getUsername());
            userMap.put("level", user.getLevel().toString());
            userMap.put("usedQuota", user.getUsedQuota());
            userMap.put("dailyQuota", user.getDailyQuota());
            userMap.put("isVip", user.isVip());
            result.put("user", userMap);
            
            // 统计信息
            ProxyMonitor.MonitorStats stats = ProxyMonitor.getStats();
            Map<String, Object> statsMap = new HashMap<>();
            statsMap.put("totalAccess", stats.getTotalAccess());
            statsMap.put("avgResponseTime", String.format("%.2f", stats.getAvgResponseTime()));
            statsMap.put("uniqueContent", stats.getUniqueContent());
            result.put("stats", statsMap);
            
            // 缓存统计
            if (cacheProxy != null) {
                CacheProxy.CacheStats cacheStats = cacheProxy.getCacheStats();
                Map<String, Object> cacheStatsMap = new HashMap<>();
                cacheStatsMap.put("cacheSize", cacheStats.getCacheSize());
                cacheStatsMap.put("hits", cacheStats.getHits());
                cacheStatsMap.put("misses", cacheStats.getMisses());
                cacheStatsMap.put("hitRate", String.format("%.1f", cacheStats.getHitRate()));
                result.put("cacheStats", cacheStatsMap);
            }
            
            // 代理流程
            List<ProxyMonitor.ProxyStep> steps = ProxyMonitor.getRecentProxySteps(10);
            result.put("proxySteps", steps);
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "处理失败: " + e.getMessage());
            e.printStackTrace();
        }
        
        return result;
    }
    
    @PostMapping(value = "/api/switchUser", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @ResponseBody
    public Map<String, Object> switchUser(@RequestParam String userId) {
        Map<String, Object> result = new HashMap<>();
        User user = DataManager.getUser(userId);
        if (user != null) {
            user.resetDailyQuota();
            result.put("success", true);
            Map<String, Object> userMap = new HashMap<>();
            userMap.put("userId", user.getUserId());
            userMap.put("username", user.getUsername());
            userMap.put("level", user.getLevel().toString());
            userMap.put("usedQuota", user.getUsedQuota());
            userMap.put("dailyQuota", user.getDailyQuota());
            userMap.put("isVip", user.isVip());
            result.put("user", userMap);
        } else {
            result.put("success", false);
            result.put("message", "用户不存在");
        }
        return result;
    }
    
    @GetMapping(value = "/api/logs", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @ResponseBody
    public Map<String, Object> getLogs() {
        Map<String, Object> result = new HashMap<>();
        List<String> logs = AuditLogger.getAllLogs();
        result.put("logs", logs);
        result.put("count", logs.size());
        return result;
    }
    
    @PostMapping(value = "/api/clearCache", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @ResponseBody
    public Map<String, Object> clearCache() {
        Map<String, Object> result = new HashMap<>();
        if (cacheProxy != null) {
            cacheProxy.clearCache();
            result.put("success", true);
            result.put("message", "缓存已清空");
        } else {
            result.put("success", false);
            result.put("message", "当前未使用缓存代理");
        }
        return result;
    }
    
    // ========== 新增API端点 ==========
    
    @PostMapping(value = "/api/register", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @ResponseBody
    public Map<String, Object> register(@RequestParam String username,
                                       @RequestParam String password,
                                       @RequestParam String email) {
        Map<String, Object> result = new HashMap<>();
        try {
            com.yinyue.space.service.UserService.RegisterResult registerResult = 
                com.yinyue.space.service.UserService.register(username, password, email);
            result.put("success", registerResult.isSuccess());
            result.put("message", registerResult.getMessage());
            if (registerResult.isSuccess() && registerResult.getUser() != null) {
                User user = registerResult.getUser();
                Map<String, Object> userMap = new HashMap<>();
                userMap.put("userId", user.getUserId());
                userMap.put("username", user.getUsername());
                userMap.put("level", user.getLevel().toString());
                userMap.put("isVip", user.isVip());
                result.put("user", userMap);
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "注册失败: " + e.getMessage());
        }
        return result;
    }
    
    @PostMapping(value = "/api/login", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @ResponseBody
    public Map<String, Object> login(@RequestParam String username,
                                     @RequestParam String password) {
        Map<String, Object> result = new HashMap<>();
        try {
            com.yinyue.space.service.UserService.LoginResult loginResult = 
                com.yinyue.space.service.UserService.login(username, password);
            result.put("success", loginResult.isSuccess());
            result.put("message", loginResult.getMessage());
            if (loginResult.isSuccess() && loginResult.getUser() != null) {
                User user = loginResult.getUser();
                Map<String, Object> userMap = new HashMap<>();
                userMap.put("userId", user.getUserId());
                userMap.put("username", user.getUsername());
                userMap.put("level", user.getLevel().toString());
                userMap.put("usedQuota", user.getUsedQuota());
                userMap.put("dailyQuota", user.getDailyQuota());
                userMap.put("isVip", user.isVip());
                userMap.put("totalAccessCount", user.getTotalAccessCount());
                result.put("user", userMap);
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "登录失败: " + e.getMessage());
        }
        return result;
    }
    
    @GetMapping(value = "/api/search", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @ResponseBody
    public Map<String, Object> search(@RequestParam(required = false) String keyword,
                                      @RequestParam(required = false) String type) {
        Map<String, Object> result = new HashMap<>();
        try {
            com.yinyue.space.entity.Content.ContentType contentType = null;
            if (type != null) {
                if ("书籍".equals(type) || "book".equalsIgnoreCase(type)) {
                    contentType = com.yinyue.space.entity.Content.ContentType.BOOK;
                } else if ("音乐".equals(type) || "music".equalsIgnoreCase(type)) {
                    contentType = com.yinyue.space.entity.Content.ContentType.MUSIC;
                }
            }
            
            List<com.yinyue.space.service.ContentSearchService.SearchResult> searchResults;
            
            // 如果关键词为空，返回所有内容
            if (keyword == null || keyword.trim().isEmpty()) {
                searchResults = new ArrayList<>();
                if (contentType == null || contentType == com.yinyue.space.entity.Content.ContentType.BOOK) {
                    String[] bookIds = DataManager.getAllBookIds();
                    for (String bookId : bookIds) {
                        searchResults.add(new com.yinyue.space.service.ContentSearchService.SearchResult(
                            bookId, DataManager.getBookTitle(bookId), "书籍", null));
                    }
                }
                if (contentType == null || contentType == com.yinyue.space.entity.Content.ContentType.MUSIC) {
                    String[] musicIds = DataManager.getAllMusicIds();
                    for (String musicId : musicIds) {
                        searchResults.add(new com.yinyue.space.service.ContentSearchService.SearchResult(
                            musicId, DataManager.getMusicTitle(musicId), "音乐", null));
                    }
                }
            } else {
                searchResults = com.yinyue.space.service.ContentSearchService.searchByTitle(keyword, contentType);
            }
            
            result.put("success", true);
            result.put("results", searchResults);
            result.put("count", searchResults.size());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "搜索失败: " + e.getMessage());
        }
        return result;
    }
    
    @GetMapping(value = "/api/popular", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @ResponseBody
    public Map<String, Object> getPopularContent(@RequestParam(defaultValue = "10") int limit) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<com.yinyue.space.service.ContentSearchService.SearchResult> popularResults = 
                com.yinyue.space.service.ContentSearchService.getPopularContent(limit);
            
            result.put("success", true);
            result.put("results", popularResults);
            result.put("count", popularResults.size());
            result.put("message", "热门内容加载成功");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取热门内容失败: " + e.getMessage());
        }
        return result;
    }
    
    @GetMapping(value = "/api/recommend", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @ResponseBody
    public Map<String, Object> getRecommendedContent(@RequestParam(required = false) String userId,
                                                      @RequestParam(defaultValue = "5") int limit) {
        Map<String, Object> result = new HashMap<>();
        try {
            if (userId == null || userId.trim().isEmpty()) {
                userId = "user001"; // 默认用户
            }
            
            List<com.yinyue.space.service.ContentSearchService.SearchResult> recommendResults = 
                com.yinyue.space.service.ContentSearchService.getRecommendedContent(userId, limit);
            
            result.put("success", true);
            result.put("results", recommendResults);
            result.put("count", recommendResults.size());
            result.put("message", "推荐内容加载成功");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取推荐内容失败: " + e.getMessage());
        }
        return result;
    }
    
    @PostMapping(value = "/api/favorite/add", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @ResponseBody
    public Map<String, Object> addFavorite(@RequestParam String userId,
                                           @RequestParam String contentId) {
        Map<String, Object> result = new HashMap<>();
        try {
            boolean success = com.yinyue.space.service.FavoriteService.addFavorite(userId, contentId);
            result.put("success", success);
            result.put("message", success ? "收藏成功" : "收藏失败");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "收藏失败: " + e.getMessage());
        }
        return result;
    }
    
    @PostMapping(value = "/api/favorite/remove", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @ResponseBody
    public Map<String, Object> removeFavorite(@RequestParam String userId,
                                              @RequestParam String contentId) {
        Map<String, Object> result = new HashMap<>();
        try {
            boolean success = com.yinyue.space.service.FavoriteService.removeFavorite(userId, contentId);
            result.put("success", success);
            result.put("message", success ? "取消收藏成功" : "取消收藏失败");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "取消收藏失败: " + e.getMessage());
        }
        return result;
    }
    
    @GetMapping(value = "/api/favorite/list", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @ResponseBody
    public Map<String, Object> getFavorites(@RequestParam String userId) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<com.yinyue.space.service.FavoriteService.FavoriteItem> favorites = 
                com.yinyue.space.service.FavoriteService.getUserFavorites(userId);
            result.put("success", true);
            result.put("favorites", favorites);
            result.put("count", favorites.size());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取收藏列表失败: " + e.getMessage());
        }
        return result;
    }
    
    @GetMapping(value = "/api/statistics/system", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @ResponseBody
    public Map<String, Object> getSystemStatistics() {
        Map<String, Object> result = new HashMap<>();
        try {
            com.yinyue.space.service.StatisticsService.SystemStatistics stats = 
                com.yinyue.space.service.StatisticsService.getSystemStatistics();
            result.put("success", true);
            Map<String, Object> statisticsMap = new HashMap<>();
            statisticsMap.put("totalUsers", stats.totalUsers);
            statisticsMap.put("vipUsers", stats.vipUsers);
            statisticsMap.put("normalUsers", stats.normalUsers);
            statisticsMap.put("totalBooks", stats.totalBooks);
            statisticsMap.put("totalMusic", stats.totalMusic);
            statisticsMap.put("totalContent", stats.totalContent);
            statisticsMap.put("totalAccess", stats.totalAccess);
            statisticsMap.put("avgResponseTime", stats.avgResponseTime);
            statisticsMap.put("uniqueContent", stats.uniqueContent);
            statisticsMap.put("totalUserAccess", stats.totalUserAccess);
            result.put("statistics", statisticsMap);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取统计信息失败: " + e.getMessage());
        }
        return result;
    }
    
    @GetMapping(value = "/api/statistics/user", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @ResponseBody
    public Map<String, Object> getUserStatistics(@RequestParam String userId) {
        Map<String, Object> result = new HashMap<>();
        try {
            com.yinyue.space.service.StatisticsService.UserAccessStatistics stats = 
                com.yinyue.space.service.StatisticsService.getUserAccessStatistics(userId);
            if (stats != null) {
                result.put("success", true);
                Map<String, Object> statisticsMap = new HashMap<>();
                statisticsMap.put("userId", stats.userId);
                statisticsMap.put("username", stats.username);
                statisticsMap.put("level", stats.level.toString());
                statisticsMap.put("totalAccess", stats.totalAccess);
                statisticsMap.put("usedQuota", stats.usedQuota);
                statisticsMap.put("dailyQuota", stats.dailyQuota);
                statisticsMap.put("registerDays", stats.registerDays);
                result.put("statistics", statisticsMap);
            } else {
                result.put("success", false);
                result.put("message", "用户不存在");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取用户统计失败: " + e.getMessage());
        }
        return result;
    }
    
    @PostMapping(value = "/api/export/logs", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @ResponseBody
    public Map<String, Object> exportLogs(@RequestParam(required = false) String filePath) {
        Map<String, Object> result = new HashMap<>();
        try {
            if (filePath == null || filePath.isEmpty()) {
                filePath = "logs_export_" + System.currentTimeMillis() + ".txt";
            }
            boolean success = com.yinyue.space.util.DataPersistenceService.exportLogs(filePath);
            result.put("success", success);
            result.put("message", success ? "日志导出成功: " + filePath : "日志导出失败");
            result.put("filePath", filePath);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "导出日志失败: " + e.getMessage());
        }
        return result;
    }
    
    /**
     * 获取性能监控数据
     */
    @GetMapping(value = "/api/performance", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @ResponseBody
    public Map<String, Object> getPerformanceStats() {
        Map<String, Object> result = new HashMap<>();
        try {
            Map<String, Object> stats = new HashMap<>();
            stats.put("averageResponseTime", PerformanceMonitorProxy.getAverageResponseTime());
            stats.put("maxResponseTime", PerformanceMonitorProxy.getMaxResponseTime());
            stats.put("minResponseTime", PerformanceMonitorProxy.getMinResponseTime());
            stats.put("totalCalls", PerformanceMonitorProxy.getTotalCalls());
            
            // 获取最近的性能记录
            List<Map<String, Object>> recentRecords = new ArrayList<>();
            for (PerformanceMonitorProxy.PerformanceRecord record : 
                    PerformanceMonitorProxy.getRecentRecords(10)) {
                Map<String, Object> recordMap = new HashMap<>();
                recordMap.put("userId", record.userId);
                recordMap.put("contentId", record.contentId);
                recordMap.put("responseTime", record.responseTime);
                recordMap.put("timestamp", record.timestamp);
                recentRecords.add(recordMap);
            }
            stats.put("recentRecords", recentRecords);
            
            result.put("success", true);
            result.put("data", stats);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取性能统计失败: " + e.getMessage());
        }
        return result;
    }
    
    /**
     * 获取频率限制统计
     */
    @GetMapping(value = "/api/ratelimit/{userId}", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @ResponseBody
    public Map<String, Object> getRateLimitStats(@PathVariable String userId) {
        Map<String, Object> result = new HashMap<>();
        try {
            int accessCount = RateLimitProxy.getAccessCount(userId);
            result.put("success", true);
            result.put("userId", userId);
            result.put("accessCount", accessCount);
            result.put("maxAccessPerMinute", 10);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取频率限制统计失败: " + e.getMessage());
        }
        return result;
    }
    
    /**
     * 清空频率限制记录
     */
    @PostMapping(value = "/api/ratelimit/clear", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @ResponseBody
    public Map<String, Object> clearRateLimit() {
        Map<String, Object> result = new HashMap<>();
        try {
            RateLimitProxy.clearRecords();
            result.put("success", true);
            result.put("message", "频率限制记录已清空");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "清空频率限制记录失败: " + e.getMessage());
        }
        return result;
    }
    
    @PostMapping(value = "/api/export/statistics", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @ResponseBody
    public Map<String, Object> exportStatistics(@RequestParam(required = false) String filePath) {
        Map<String, Object> result = new HashMap<>();
        try {
            if (filePath == null || filePath.isEmpty()) {
                filePath = "statistics_" + System.currentTimeMillis() + ".txt";
            }
            boolean success = com.yinyue.space.util.DataPersistenceService.exportStatistics(filePath);
            result.put("success", success);
            result.put("message", success ? "统计报表导出成功: " + filePath : "统计报表导出失败");
            result.put("filePath", filePath);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "导出统计报表失败: " + e.getMessage());
        }
        return result;
    }
    
    /**
     * 获取用户访问历史
     */
    @GetMapping(value = "/api/history/{userId}", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @ResponseBody
    public Map<String, Object> getUserHistory(@PathVariable String userId,
                                               @RequestParam(required = false, defaultValue = "50") int limit) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Map<String, Object>> historyList = new ArrayList<>();
            List<HistoryManager.HistoryRecord> history = HistoryManager.getRecentHistory(userId, limit);
            
            for (HistoryManager.HistoryRecord record : history) {
                Map<String, Object> recordMap = new HashMap<>();
                recordMap.put("contentId", record.getContentId());
                recordMap.put("title", record.getTitle());
                recordMap.put("contentType", record.getContentType());
                recordMap.put("accessTime", record.getFormattedTime());
                recordMap.put("isFullContent", record.isFullContent());
                historyList.add(recordMap);
            }
            
            result.put("success", true);
            result.put("data", historyList);
            result.put("count", historyList.size());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取访问历史失败: " + e.getMessage());
        }
        return result;
    }
    
    /**
     * 清空用户访问历史
     */
    @PostMapping(value = "/api/history/{userId}/clear", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
    @ResponseBody
    public Map<String, Object> clearUserHistory(@PathVariable String userId) {
        Map<String, Object> result = new HashMap<>();
        try {
            HistoryManager.clearHistory(userId);
            result.put("success", true);
            result.put("message", "访问历史已清空");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "清空访问历史失败: " + e.getMessage());
        }
        return result;
    }
}

