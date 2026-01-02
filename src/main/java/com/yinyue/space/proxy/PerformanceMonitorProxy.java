package com.yinyue.space.proxy;

import com.yinyue.space.entity.User;
import com.yinyue.space.service.IContentService;
import com.yinyue.space.util.ProxyMonitor;
import java.util.ArrayList;
import java.util.List;

/**
 * 性能监控代理（Performance Monitor Proxy）
 * 监控方法调用的性能指标，如响应时间、调用次数等
 * 这是代理模式的另一个典型应用：监控代理
 */
public class PerformanceMonitorProxy implements IContentService {
    private IContentService realService;
    
    // 性能统计
    private static long totalCalls = 0;
    private static long totalResponseTime = 0;
    private static long maxResponseTime = 0;
    private static long minResponseTime = Long.MAX_VALUE;
    private static final List<PerformanceRecord> recentRecords = new ArrayList<>();
    private static final int MAX_RECORDS = 100; // 最多保存100条记录
    
    /**
     * 构造函数
     * @param realService 真实服务对象
     */
    public PerformanceMonitorProxy(IContentService realService) {
        this.realService = realService;
    }
    
    @Override
    public IContentService.ContentResult displayContent(User user, String contentId) {
        long startTime = System.currentTimeMillis();
        
        // 记录代理步骤
        ProxyMonitor.recordProxyStep("1. 性能监控开始", 
            "PerformanceMonitorProxy开始监控", startTime);
        
        // 调用真实服务
        IContentService.ContentResult result = realService.displayContent(user, contentId);
        
        // 计算响应时间
        long endTime = System.currentTimeMillis();
        long responseTime = endTime - startTime;
        
        // 更新统计信息
        synchronized (PerformanceMonitorProxy.class) {
            totalCalls++;
            totalResponseTime += responseTime;
            
            if (responseTime > maxResponseTime) {
                maxResponseTime = responseTime;
            }
            if (responseTime < minResponseTime) {
                minResponseTime = responseTime;
            }
            
            // 记录本次调用
            PerformanceRecord record = new PerformanceRecord(
                user.getUserId(),
                contentId,
                responseTime,
                startTime
            );
            
            recentRecords.add(record);
            if (recentRecords.size() > MAX_RECORDS) {
                recentRecords.remove(0); // 移除最旧的记录
            }
        }
        
        ProxyMonitor.recordProxyStep("2. 性能监控完成", 
            "响应时间：" + responseTime + "ms", endTime);
        
        return result;
    }
    
    /**
     * 获取平均响应时间
     */
    public static double getAverageResponseTime() {
        synchronized (PerformanceMonitorProxy.class) {
            return totalCalls > 0 ? (double) totalResponseTime / totalCalls : 0;
        }
    }
    
    /**
     * 获取最大响应时间
     */
    public static long getMaxResponseTime() {
        return maxResponseTime;
    }
    
    /**
     * 获取最小响应时间
     */
    public static long getMinResponseTime() {
        return minResponseTime == Long.MAX_VALUE ? 0 : minResponseTime;
    }
    
    /**
     * 获取总调用次数
     */
    public static long getTotalCalls() {
        return totalCalls;
    }
    
    /**
     * 获取最近的性能记录
     */
    public static List<PerformanceRecord> getRecentRecords(int count) {
        synchronized (PerformanceMonitorProxy.class) {
            int size = recentRecords.size();
            int start = Math.max(0, size - count);
            return new ArrayList<>(recentRecords.subList(start, size));
        }
    }
    
    /**
     * 重置统计信息
     */
    public static void reset() {
        synchronized (PerformanceMonitorProxy.class) {
            totalCalls = 0;
            totalResponseTime = 0;
            maxResponseTime = 0;
            minResponseTime = Long.MAX_VALUE;
            recentRecords.clear();
        }
    }
    
    /**
     * 性能记录
     */
    public static class PerformanceRecord {
        public final String userId;
        public final String contentId;
        public final long responseTime;
        public final long timestamp;
        
        public PerformanceRecord(String userId, String contentId, long responseTime, long timestamp) {
            this.userId = userId;
            this.contentId = contentId;
            this.responseTime = responseTime;
            this.timestamp = timestamp;
        }
    }
}

