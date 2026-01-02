package com.yinyue.space.util;

import com.yinyue.space.entity.User;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * 数据持久化服务
 * 提供数据保存和加载功能
 */
public class DataPersistenceService {
    private static final String DATA_DIR = "data";
    private static final String USERS_FILE = DATA_DIR + "/users.dat";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    /**
     * 初始化数据目录
     */
    public static void initialize() {
        try {
            Files.createDirectories(Paths.get(DATA_DIR));
        } catch (IOException e) {
            System.err.println("创建数据目录失败: " + e.getMessage());
        }
    }
    
    /**
     * 保存用户数据
     */
    public static boolean saveUsers() {
        initialize();
        try (ObjectOutputStream oos = new ObjectOutputStream(
                new FileOutputStream(USERS_FILE))) {
            Map<String, User> allUsers = DataManager.getAllUsers();
            oos.writeObject(allUsers);
            return true;
        } catch (IOException e) {
            System.err.println("保存用户数据失败: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * 加载用户数据
     */
    @SuppressWarnings("unchecked")
    public static boolean loadUsers() {
        File file = new File(USERS_FILE);
        if (!file.exists()) {
            return false;
        }
        
        try (ObjectInputStream ois = new ObjectInputStream(
                new FileInputStream(USERS_FILE))) {
            Map<String, User> loadedUsers = (Map<String, User>) ois.readObject();
            // 将加载的用户添加到DataManager
            for (User user : loadedUsers.values()) {
                DataManager.addUser(user);
            }
            return true;
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("加载用户数据失败: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * 导出日志到文件
     */
    public static boolean exportLogs(String filePath) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(filePath, true))) {
            writer.println("\n========== 日志导出 " + LocalDateTime.now().format(DATE_FORMATTER) + " ==========");
            for (String log : AuditLogger.getAllLogs()) {
                writer.println(log);
            }
            writer.println("========== 导出结束 ==========\n");
            return true;
        } catch (IOException e) {
            System.err.println("导出日志失败: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * 导出统计报表
     */
    public static boolean exportStatistics(String filePath) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(filePath))) {
            writer.println("========== 音阅空间统计报表 ==========");
            writer.println("生成时间: " + LocalDateTime.now().format(DATE_FORMATTER));
            writer.println();
            
            // 系统统计
            com.yinyue.space.service.StatisticsService.SystemStatistics sysStats = 
                com.yinyue.space.service.StatisticsService.getSystemStatistics();
            writer.println("【系统统计】");
            writer.println(sysStats.toString());
            writer.println();
            
            // 用户统计
            writer.println("【用户统计】");
            Map<String, User> allUsers = DataManager.getAllUsers();
            for (User user : allUsers.values()) {
                writer.println(String.format(
                    "用户: %s (%s) - 总访问: %d次, 配额: %d/%d",
                    user.getUsername(), user.getLevel(), 
                    user.getTotalAccessCount(), user.getUsedQuota(), user.getDailyQuota()
                ));
            }
            writer.println();
            
            // 访问日志
            writer.println("【最近访问日志】");
            for (String log : AuditLogger.getRecentLogs(50)) {
                writer.println(log);
            }
            
            writer.println("========== 报表结束 ==========");
            return true;
        } catch (IOException e) {
            System.err.println("导出统计报表失败: " + e.getMessage());
            return false;
        }
    }
}

