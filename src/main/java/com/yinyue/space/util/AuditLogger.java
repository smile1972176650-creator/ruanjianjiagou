package com.yinyue.space.util;

import com.yinyue.space.entity.User;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 审计日志记录器
 * 专门负责打印/存储代理拦截到的日志
 */
public class AuditLogger {
    private static final List<String> logs = new ArrayList<>();
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    /**
     * 记录访问日志
     * @param user 用户
     * @param contentId 内容ID
     * @param contentType 内容类型（书籍/音乐）
     * @param result 访问结果
     * @param message 详细信息
     */
    public static void log(User user, String contentId, String contentType, 
                          String result, String message) {
        String timestamp = LocalDateTime.now().format(formatter);
        String logEntry = String.format("[%s] 用户：%s (%s) | 访问：%s [%s] | 结果：%s | %s",
            timestamp, user.getUsername(), user.getLevel(), contentId, contentType, result, message);
        
        logs.add(logEntry);
        System.out.println("【审计日志】" + logEntry);
    }
    
    /**
     * 记录权限验证日志
     */
    public static void logAuth(User user, boolean authorized, String reason) {
        String timestamp = LocalDateTime.now().format(formatter);
        String logEntry = String.format("[%s] 用户：%s | 权限验证：%s | 原因：%s",
            timestamp, user.getUsername(), authorized ? "通过" : "拒绝", reason);
        
        logs.add(logEntry);
        System.out.println("【审计日志】" + logEntry);
    }
    
    /**
     * 获取所有日志
     */
    public static List<String> getAllLogs() {
        return new ArrayList<>(logs);
    }
    
    /**
     * 清空日志
     */
    public static void clearLogs() {
        logs.clear();
    }
    
    /**
     * 获取日志数量
     */
    public static int getLogCount() {
        return logs.size();
    }
    
    /**
     * 获取最近的日志
     */
    public static List<String> getRecentLogs(int count) {
        int size = logs.size();
        int start = Math.max(0, size - count);
        return new ArrayList<>(logs.subList(start, size));
    }
}

