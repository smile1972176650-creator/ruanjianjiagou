package com.yinyue.space.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户实体类
 * 包含用户级别、每日配额等属性
 */
public class User implements Serializable {
    private static final long serialVersionUID = 1L;
    public enum UserLevel {
        VIP,        // VIP用户
        NORMAL      // 普通用户
    }
    
    private String userId;
    private String username;
    private String password;      // 密码（新增）
    private String email;         // 邮箱（新增）
    private UserLevel level;
    private int dailyQuota;      // 每日试读/试听配额
    private int usedQuota;       // 已使用的配额
    private LocalDateTime registerTime;  // 注册时间（新增）
    private LocalDateTime lastLoginTime; // 最后登录时间（新增）
    private int totalAccessCount; // 总访问次数（新增）
    
    public User(String userId, String username, UserLevel level) {
        this(userId, username, "", "", level);
    }
    
    public User(String userId, String username, String password, String email, UserLevel level) {
        this.userId = userId;
        this.username = username;
        this.password = password;
        this.email = email;
        this.level = level;
        this.dailyQuota = level == UserLevel.VIP ? Integer.MAX_VALUE : 3; // VIP无限制，普通用户每日3次
        this.usedQuota = 0;
        this.registerTime = LocalDateTime.now();
        this.lastLoginTime = LocalDateTime.now();
        this.totalAccessCount = 0;
    }
    
    public String getUserId() {
        return userId;
    }
    
    public void setUserId(String userId) {
        this.userId = userId;
    }
    
    public String getUsername() {
        return username;
    }
    
    public void setUsername(String username) {
        this.username = username;
    }
    
    public UserLevel getLevel() {
        return level;
    }
    
    public void setLevel(UserLevel level) {
        this.level = level;
        // 切换级别时重置配额
        this.dailyQuota = level == UserLevel.VIP ? Integer.MAX_VALUE : 3;
    }
    
    public int getDailyQuota() {
        return dailyQuota;
    }
    
    public void setDailyQuota(int dailyQuota) {
        this.dailyQuota = dailyQuota;
    }
    
    public int getUsedQuota() {
        return usedQuota;
    }
    
    public void setUsedQuota(int usedQuota) {
        this.usedQuota = usedQuota;
    }
    
    public boolean isVip() {
        return level == UserLevel.VIP;
    }
    
    public boolean canAccess() {
        return isVip() || usedQuota < dailyQuota;
    }
    
    public void consumeQuota() {
        if (!isVip()) {
            usedQuota++;
        }
    }
    
    public void resetDailyQuota() {
        usedQuota = 0;
    }
    
    public String getPassword() {
        return password;
    }
    
    public void setPassword(String password) {
        this.password = password;
    }
    
    public String getEmail() {
        return email;
    }
    
    public void setEmail(String email) {
        this.email = email;
    }
    
    public LocalDateTime getRegisterTime() {
        return registerTime;
    }
    
    public void setRegisterTime(LocalDateTime registerTime) {
        this.registerTime = registerTime;
    }
    
    public LocalDateTime getLastLoginTime() {
        return lastLoginTime;
    }
    
    public void setLastLoginTime(LocalDateTime lastLoginTime) {
        this.lastLoginTime = lastLoginTime;
    }
    
    public int getTotalAccessCount() {
        return totalAccessCount;
    }
    
    public void setTotalAccessCount(int totalAccessCount) {
        this.totalAccessCount = totalAccessCount;
    }
    
    public void incrementAccessCount() {
        this.totalAccessCount++;
    }
    
    @Override
    public String toString() {
        return String.format("User{userId='%s', username='%s', level=%s, quota=%d/%d, totalAccess=%d}", 
            userId, username, level, usedQuota, dailyQuota, totalAccessCount);
    }
}

