package com.yinyue.space.proxy;

import com.yinyue.space.entity.User;
import com.yinyue.space.service.IContentService;
import com.yinyue.space.util.AuditLogger;
import com.yinyue.space.util.ProxyMonitor;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 访问频率限制代理（Rate Limit Proxy）
 * 防止用户过于频繁地访问内容，保护系统资源
 * 这是代理模式的另一个典型应用：访问控制代理
 */
public class RateLimitProxy implements IContentService {
    private IContentService realService;
    
    // 记录每个用户的访问频率：userId -> 访问次数
    private static final Map<String, AccessRecord> accessRecords = new ConcurrentHashMap<>();
    
    // 频率限制配置：单位时间内允许的最大访问次数
    private static final int MAX_ACCESS_PER_MINUTE = 10; // 每分钟最多10次
    private static final long TIME_WINDOW_MS = 60 * 1000; // 时间窗口：60秒
    
    /**
     * 构造函数
     * @param realService 真实服务对象
     */
    public RateLimitProxy(IContentService realService) {
        this.realService = realService;
    }
    
    @Override
    public IContentService.ContentResult displayContent(User user, String contentId) {
        long startTime = System.currentTimeMillis();
        
        // 记录代理步骤
        ProxyMonitor.recordProxyStep("1. 频率限制检查", "RateLimitProxy检查访问频率", startTime);
        
        // 检查访问频率
        String userId = user.getUserId();
        AccessRecord record = accessRecords.get(userId);
        
        long currentTime = System.currentTimeMillis();
        
        if (record == null) {
            // 首次访问，创建记录
            record = new AccessRecord();
            record.firstAccessTime = currentTime;
            record.accessCount = 1;
            accessRecords.put(userId, record);
            
            ProxyMonitor.recordProxyStep("2. 频率检查通过", "首次访问，允许通过", currentTime);
        } else {
            // 检查时间窗口
            long timeSinceFirstAccess = currentTime - record.firstAccessTime;
            
            if (timeSinceFirstAccess < TIME_WINDOW_MS) {
                // 在时间窗口内
                if (record.accessCount >= MAX_ACCESS_PER_MINUTE) {
                    // 超过频率限制
                    long endTime = System.currentTimeMillis();
                    ProxyMonitor.recordProxyStep("3. 频率限制触发", 
                        "访问过于频繁，拒绝访问", endTime);
                    
                    // 记录日志（内容类型未知，使用默认值）
                    AuditLogger.log(user, contentId, "内容", 
                        "拒绝", "访问被拒绝：访问频率过高（" + record.accessCount + "次/分钟）");
                    
                    return new IContentService.ContentResult(
                        contentId,
                        "",
                        "",
                        false,
                        "访问过于频繁，请稍后再试（每分钟最多" + MAX_ACCESS_PER_MINUTE + "次）"
                    );
                } else {
                    // 未超过限制，增加计数
                    record.accessCount++;
                    ProxyMonitor.recordProxyStep("2. 频率检查通过", 
                        "当前访问次数：" + record.accessCount + "/" + MAX_ACCESS_PER_MINUTE, currentTime);
                }
            } else {
                // 超出时间窗口，重置记录
                record.firstAccessTime = currentTime;
                record.accessCount = 1;
                ProxyMonitor.recordProxyStep("2. 频率检查通过", 
                    "时间窗口重置，允许访问", currentTime);
            }
        }
        
        // 频率检查通过，调用真实服务
        long callTime = System.currentTimeMillis();
        ProxyMonitor.recordProxyStep("3. 调用真实服务", 
            "频率检查通过，调用真实服务", callTime);
        
        IContentService.ContentResult result = realService.displayContent(user, contentId);
        
        long endTime = System.currentTimeMillis();
        ProxyMonitor.recordProxyStep("4. 返回结果", 
            "频率限制代理完成，返回结果", endTime);
        
        return result;
    }
    
    /**
     * 访问记录
     */
    private static class AccessRecord {
        long firstAccessTime; // 首次访问时间
        int accessCount;      // 访问次数
    }
    
    /**
     * 清空访问记录（用于测试或重置）
     */
    public static void clearRecords() {
        accessRecords.clear();
    }
    
    /**
     * 获取用户的当前访问次数
     */
    public static int getAccessCount(String userId) {
        AccessRecord record = accessRecords.get(userId);
        return record != null ? record.accessCount : 0;
    }
}

