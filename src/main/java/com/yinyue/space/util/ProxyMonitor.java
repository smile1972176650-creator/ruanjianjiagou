package com.yinyue.space.util;

import com.yinyue.space.entity.User;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 代理监控器
 * 记录代理层的性能数据和访问统计
 */
public class ProxyMonitor {
    private static final Map<String, AccessRecord> accessRecords = new HashMap<>();
    private static final List<ProxyStep> proxySteps = new ArrayList<>();
    private static int totalAccessCount = 0;
    private static long totalResponseTime = 0;
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");
    
    /**
     * 记录访问
     */
    public static void recordAccess(User user, String contentId, String contentType, 
                                   long responseTime, boolean success) {
        totalAccessCount++;
        totalResponseTime += responseTime;
        
        String key = user.getUserId() + "_" + contentId;
        AccessRecord record = accessRecords.getOrDefault(key, 
            new AccessRecord(user.getUsername(), contentId, contentType));
        record.incrementCount();
        record.addResponseTime(responseTime);
        accessRecords.put(key, record);
    }
    
    /**
     * 记录代理步骤
     */
    public static void recordProxyStep(String step, String description, long timestamp) {
        proxySteps.add(new ProxyStep(step, description, timestamp));
        // 只保留最近50条步骤记录
        if (proxySteps.size() > 50) {
            proxySteps.remove(0);
        }
    }
    
    /**
     * 获取统计信息
     */
    public static MonitorStats getStats() {
        double avgResponseTime = totalAccessCount > 0 ? 
            (double) totalResponseTime / totalAccessCount : 0;
        return new MonitorStats(totalAccessCount, avgResponseTime, accessRecords.size());
    }
    
    /**
     * 获取访问记录
     */
    public static List<AccessRecord> getAccessRecords() {
        return new ArrayList<>(accessRecords.values());
    }
    
    /**
     * 获取最近的代理步骤
     */
    public static List<ProxyStep> getRecentProxySteps(int count) {
        int size = proxySteps.size();
        int start = Math.max(0, size - count);
        return new ArrayList<>(proxySteps.subList(start, size));
    }
    
    /**
     * 清空监控数据
     */
    public static void clear() {
        accessRecords.clear();
        proxySteps.clear();
        totalAccessCount = 0;
        totalResponseTime = 0;
    }
    
    /**
     * 访问记录
     */
    public static class AccessRecord {
        private String username;
        private String contentId;
        private String contentType;
        private int accessCount;
        private long totalResponseTime;
        
        public AccessRecord(String username, String contentId, String contentType) {
            this.username = username;
            this.contentId = contentId;
            this.contentType = contentType;
            this.accessCount = 0;
            this.totalResponseTime = 0;
        }
        
        public void incrementCount() { accessCount++; }
        public void addResponseTime(long time) { totalResponseTime += time; }
        
        public String getUsername() { return username; }
        public String getContentId() { return contentId; }
        public String getContentType() { return contentType; }
        public int getAccessCount() { return accessCount; }
        public double getAvgResponseTime() { 
            return accessCount > 0 ? (double) totalResponseTime / accessCount : 0; 
        }
    }
    
    /**
     * 代理步骤
     */
    public static class ProxyStep {
        private String step;
        private String description;
        private long timestamp;
        private String timeString;
        
        public ProxyStep(String step, String description, long timestamp) {
            this.step = step;
            this.description = description;
            this.timestamp = timestamp;
            this.timeString = LocalDateTime.now().format(formatter);
        }
        
        public String getStep() { return step; }
        public String getDescription() { return description; }
        public long getTimestamp() { return timestamp; }
        public String getTimeString() { return timeString; }
    }
    
    /**
     * 监控统计
     */
    public static class MonitorStats {
        private int totalAccess;
        private double avgResponseTime;
        private int uniqueContent;
        
        public MonitorStats(int totalAccess, double avgResponseTime, int uniqueContent) {
            this.totalAccess = totalAccess;
            this.avgResponseTime = avgResponseTime;
            this.uniqueContent = uniqueContent;
        }
        
        public int getTotalAccess() { return totalAccess; }
        public double getAvgResponseTime() { return avgResponseTime; }
        public int getUniqueContent() { return uniqueContent; }
    }
}

