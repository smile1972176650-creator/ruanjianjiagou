package com.yinyue.space.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 阅读历史管理器
 * 记录用户的访问历史，支持历史记录查询
 */
public class HistoryManager {
    private static final Map<String, List<HistoryRecord>> userHistory = new ConcurrentHashMap<>();
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int MAX_HISTORY_PER_USER = 50; // 每个用户最多保存50条历史记录
    
    /**
     * 历史记录
     */
    public static class HistoryRecord {
        private String contentId;
        private String title;
        private String contentType;
        private LocalDateTime accessTime;
        private boolean isFullContent;
        
        public HistoryRecord(String contentId, String title, String contentType, boolean isFullContent) {
            this.contentId = contentId;
            this.title = title;
            this.contentType = contentType;
            this.isFullContent = isFullContent;
            this.accessTime = LocalDateTime.now();
        }
        
        public String getContentId() { return contentId; }
        public String getTitle() { return title; }
        public String getContentType() { return contentType; }
        public LocalDateTime getAccessTime() { return accessTime; }
        public String getFormattedTime() { return accessTime.format(formatter); }
        public boolean isFullContent() { return isFullContent; }
    }
    
    /**
     * 添加历史记录
     */
    public static void addHistory(String userId, String contentId, String title, 
                                 String contentType, boolean isFullContent) {
        List<HistoryRecord> history = userHistory.computeIfAbsent(userId, k -> new ArrayList<>());
        
        // 检查是否已存在相同内容的记录，如果存在则更新访问时间
        HistoryRecord existing = history.stream()
            .filter(r -> r.getContentId().equals(contentId))
            .findFirst()
            .orElse(null);
        
        if (existing != null) {
            // 移除旧记录
            history.remove(existing);
        }
        
        // 添加新记录（最新的在前面）
        history.add(0, new HistoryRecord(contentId, title, contentType, isFullContent));
        
        // 限制历史记录数量
        if (history.size() > MAX_HISTORY_PER_USER) {
            history.remove(history.size() - 1);
        }
    }
    
    /**
     * 获取用户的历史记录
     */
    public static List<HistoryRecord> getUserHistory(String userId) {
        return new ArrayList<>(userHistory.getOrDefault(userId, new ArrayList<>()));
    }
    
    /**
     * 获取用户最近的历史记录
     */
    public static List<HistoryRecord> getRecentHistory(String userId, int count) {
        List<HistoryRecord> history = getUserHistory(userId);
        int size = Math.min(count, history.size());
        return new ArrayList<>(history.subList(0, size));
    }
    
    /**
     * 清空用户历史记录
     */
    public static void clearHistory(String userId) {
        userHistory.remove(userId);
    }
    
    /**
     * 清空所有历史记录
     */
    public static void clearAllHistory() {
        userHistory.clear();
    }
    
    /**
     * 获取历史记录数量
     */
    public static int getHistoryCount(String userId) {
        return userHistory.getOrDefault(userId, new ArrayList<>()).size();
    }
}

