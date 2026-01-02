package com.yinyue.space.util;

import java.io.*;
import java.util.Properties;

/**
 * 配置管理器
 * 管理应用程序的配置信息
 */
public class ConfigManager {
    private static final String CONFIG_FILE = "config.properties";
    private static Properties properties = new Properties();
    
    static {
        loadConfig();
    }
    
    /**
     * 加载配置
     */
    private static void loadConfig() {
        File configFile = new File(CONFIG_FILE);
        if (configFile.exists()) {
            try (FileInputStream fis = new FileInputStream(configFile)) {
                properties.load(fis);
            } catch (IOException e) {
                System.err.println("加载配置文件失败: " + e.getMessage());
            }
        }
        // 设置默认值
        setDefaultValues();
    }
    
    /**
     * 设置默认值
     */
    private static void setDefaultValues() {
        if (!properties.containsKey("normal.user.daily.quota")) {
            properties.setProperty("normal.user.daily.quota", "3");
        }
        if (!properties.containsKey("book.preview.length")) {
            properties.setProperty("book.preview.length", "500");
        }
        if (!properties.containsKey("music.preview.duration")) {
            properties.setProperty("music.preview.duration", "30");
        }
        if (!properties.containsKey("cache.enabled")) {
            properties.setProperty("cache.enabled", "true");
        }
        if (!properties.containsKey("audit.log.enabled")) {
            properties.setProperty("audit.log.enabled", "true");
        }
        if (!properties.containsKey("max.log.size")) {
            properties.setProperty("max.log.size", "1000");
        }
    }
    
    /**
     * 保存配置
     */
    public static void saveConfig() {
        try (FileOutputStream fos = new FileOutputStream(CONFIG_FILE)) {
            properties.store(fos, "音阅空间配置文件");
        } catch (IOException e) {
            System.err.println("保存配置文件失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取配置值
     */
    public static String getProperty(String key) {
        return properties.getProperty(key);
    }
    
    /**
     * 获取配置值（带默认值）
     */
    public static String getProperty(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }
    
    /**
     * 设置配置值
     */
    public static void setProperty(String key, String value) {
        properties.setProperty(key, value);
    }
    
    /**
     * 获取整数配置
     */
    public static int getIntProperty(String key, int defaultValue) {
        try {
            return Integer.parseInt(properties.getProperty(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
    
    /**
     * 获取布尔配置
     */
    public static boolean getBooleanProperty(String key, boolean defaultValue) {
        String value = properties.getProperty(key);
        if (value == null) {
            return defaultValue;
        }
        return Boolean.parseBoolean(value);
    }
    
    // 便捷方法
    public static int getNormalUserDailyQuota() {
        return getIntProperty("normal.user.daily.quota", 3);
    }
    
    public static int getBookPreviewLength() {
        return getIntProperty("book.preview.length", 500);
    }
    
    public static int getMusicPreviewDuration() {
        return getIntProperty("music.preview.duration", 30);
    }
    
    public static boolean isCacheEnabled() {
        return getBooleanProperty("cache.enabled", true);
    }
    
    public static boolean isAuditLogEnabled() {
        return getBooleanProperty("audit.log.enabled", true);
    }
    
    public static int getMaxLogSize() {
        return getIntProperty("max.log.size", 1000);
    }
}

