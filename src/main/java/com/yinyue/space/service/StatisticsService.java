package com.yinyue.space.service;

import com.yinyue.space.entity.User;
import com.yinyue.space.util.DataManager;
import com.yinyue.space.util.ProxyMonitor;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 统计报表服务
 * 提供各种统计数据和报表生成功能
 */
public class StatisticsService {
    
    /**
     * 获取系统总体统计
     */
    public static SystemStatistics getSystemStatistics() {
        SystemStatistics stats = new SystemStatistics();
        
        // 用户统计
        Map<String, User> allUsers = DataManager.getAllUsers();
        stats.totalUsers = allUsers.size();
        stats.vipUsers = (int) allUsers.values().stream()
            .filter(User::isVip)
            .count();
        stats.normalUsers = stats.totalUsers - stats.vipUsers;
        
        // 内容统计
        stats.totalBooks = DataManager.getAllBookIds().length;
        stats.totalMusic = DataManager.getAllMusicIds().length;
        stats.totalContent = stats.totalBooks + stats.totalMusic;
        
        // 访问统计
        ProxyMonitor.MonitorStats monitorStats = ProxyMonitor.getStats();
        stats.totalAccess = monitorStats.getTotalAccess();
        stats.avgResponseTime = monitorStats.getAvgResponseTime();
        stats.uniqueContent = monitorStats.getUniqueContent();
        
        // 计算总访问次数（所有用户）
        stats.totalUserAccess = allUsers.values().stream()
            .mapToInt(User::getTotalAccessCount)
            .sum();
        
        return stats;
    }
    
    /**
     * 获取用户访问统计
     */
    public static UserAccessStatistics getUserAccessStatistics(String userId) {
        User user = DataManager.getUser(userId);
        if (user == null) {
            return null;
        }
        
        UserAccessStatistics stats = new UserAccessStatistics();
        stats.userId = userId;
        stats.username = user.getUsername();
        stats.level = user.getLevel();
        stats.totalAccess = user.getTotalAccessCount();
        stats.usedQuota = user.getUsedQuota();
        stats.dailyQuota = user.getDailyQuota();
        stats.registerTime = user.getRegisterTime();
        stats.lastLoginTime = user.getLastLoginTime();
        
        // 计算注册天数
        if (stats.registerTime != null) {
            stats.registerDays = (int) java.time.temporal.ChronoUnit.DAYS.between(
                stats.registerTime.toLocalDate(), LocalDate.now());
        }
        
        return stats;
    }
    
    /**
     * 获取内容访问排行
     */
    public static List<ContentRanking> getContentRanking(int limit) {
        List<ContentRanking> rankings = new ArrayList<>();
        
        // 获取所有书籍
        String[] bookIds = DataManager.getAllBookIds();
        for (String bookId : bookIds) {
            rankings.add(new ContentRanking(
                bookId,
                DataManager.getBookTitle(bookId),
                "书籍",
                0  // 这里可以扩展为基于实际访问统计
            ));
        }
        
        // 获取所有音乐
        String[] musicIds = DataManager.getAllMusicIds();
        for (String musicId : musicIds) {
            rankings.add(new ContentRanking(
                musicId,
                DataManager.getMusicTitle(musicId),
                "音乐",
                0
            ));
        }
        
        // 按访问次数排序（目前都是0，可以扩展）
        rankings.sort((a, b) -> Integer.compare(b.accessCount, a.accessCount));
        
        return rankings.subList(0, Math.min(limit, rankings.size()));
    }
    
    /**
     * 系统统计信息
     */
    public static class SystemStatistics {
        public int totalUsers;
        public int vipUsers;
        public int normalUsers;
        public int totalBooks;
        public int totalMusic;
        public int totalContent;
        public int totalAccess;
        public double avgResponseTime;
        public int uniqueContent;
        public int totalUserAccess;
        
        @Override
        public String toString() {
            return String.format(
                "系统统计：总用户%d（VIP%d，普通%d），内容%d（书籍%d，音乐%d），总访问%d次，平均响应时间%.2fms",
                totalUsers, vipUsers, normalUsers, totalContent, totalBooks, totalMusic,
                totalAccess, avgResponseTime
            );
        }
    }
    
    /**
     * 用户访问统计
     */
    public static class UserAccessStatistics {
        public String userId;
        public String username;
        public User.UserLevel level;
        public int totalAccess;
        public int usedQuota;
        public int dailyQuota;
        public LocalDateTime registerTime;
        public LocalDateTime lastLoginTime;
        public int registerDays;
    }
    
    /**
     * 内容排行
     */
    public static class ContentRanking {
        public String contentId;
        public String title;
        public String contentType;
        public int accessCount;
        
        public ContentRanking(String contentId, String title, String contentType, int accessCount) {
            this.contentId = contentId;
            this.title = title;
            this.contentType = contentType;
            this.accessCount = accessCount;
        }
    }
}

