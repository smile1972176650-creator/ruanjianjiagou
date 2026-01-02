package com.yinyue.space.service;

import com.yinyue.space.entity.User;
import com.yinyue.space.util.DataManager;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户管理服务
 * 提供用户注册、登录、查询等功能
 */
public class UserService {
    
    /**
     * 用户注册
     */
    public static RegisterResult register(String username, String password, String email) {
        if (username == null || username.trim().isEmpty()) {
            return new RegisterResult(false, "用户名不能为空", null);
        }
        if (password == null || password.length() < 6) {
            return new RegisterResult(false, "密码长度至少6位", null);
        }
        if (email == null || !email.contains("@")) {
            return new RegisterResult(false, "邮箱格式不正确", null);
        }
        
        // 检查用户名是否已存在
        List<User> existingUsers = DataManager.getAllUsers().values().stream()
            .filter(u -> u.getUsername().equals(username))
            .collect(Collectors.toList());
        
        if (!existingUsers.isEmpty()) {
            return new RegisterResult(false, "用户名已存在", null);
        }
        
        // 生成新用户ID
        String userId = "user" + String.format("%03d", DataManager.getAllUsers().size() + 1);
        
        // 创建新用户（默认为普通用户）
        User newUser = new User(userId, username, password, email, User.UserLevel.NORMAL);
        DataManager.addUser(newUser);
        
        return new RegisterResult(true, "注册成功", newUser);
    }
    
    /**
     * 用户登录
     */
    public static LoginResult login(String username, String password) {
        if (username == null || password == null) {
            return new LoginResult(false, "用户名和密码不能为空", null);
        }
        
        List<User> users = DataManager.getAllUsers().values().stream()
            .filter(u -> u.getUsername().equals(username))
            .collect(Collectors.toList());
        
        if (users.isEmpty()) {
            return new LoginResult(false, "用户不存在", null);
        }
        
        User user = users.get(0);
        if (!user.getPassword().equals(password)) {
            return new LoginResult(false, "密码错误", null);
        }
        
        // 更新最后登录时间
        user.setLastLoginTime(LocalDateTime.now());
        
        return new LoginResult(true, "登录成功", user);
    }
    
    /**
     * 升级为VIP
     */
    public static boolean upgradeToVip(String userId) {
        User user = DataManager.getUser(userId);
        if (user == null) {
            return false;
        }
        user.setLevel(User.UserLevel.VIP);
        return true;
    }
    
    /**
     * 获取用户统计信息
     */
    public static UserStatistics getUserStatistics(String userId) {
        User user = DataManager.getUser(userId);
        if (user == null) {
            return null;
        }
        return new UserStatistics(user);
    }
    
    /**
     * 注册结果
     */
    public static class RegisterResult {
        private boolean success;
        private String message;
        private User user;
        
        public RegisterResult(boolean success, String message, User user) {
            this.success = success;
            this.message = message;
            this.user = user;
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public User getUser() { return user; }
    }
    
    /**
     * 登录结果
     */
    public static class LoginResult {
        private boolean success;
        private String message;
        private User user;
        
        public LoginResult(boolean success, String message, User user) {
            this.success = success;
            this.message = message;
            this.user = user;
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public User getUser() { return user; }
    }
    
    /**
     * 用户统计信息
     */
    public static class UserStatistics {
        private String userId;
        private String username;
        private User.UserLevel level;
        private int totalAccessCount;
        private LocalDateTime registerTime;
        private LocalDateTime lastLoginTime;
        
        public UserStatistics(User user) {
            this.userId = user.getUserId();
            this.username = user.getUsername();
            this.level = user.getLevel();
            this.totalAccessCount = user.getTotalAccessCount();
            this.registerTime = user.getRegisterTime();
            this.lastLoginTime = user.getLastLoginTime();
        }
        
        // Getters
        public String getUserId() { return userId; }
        public String getUsername() { return username; }
        public User.UserLevel getLevel() { return level; }
        public int getTotalAccessCount() { return totalAccessCount; }
        public LocalDateTime getRegisterTime() { return registerTime; }
        public LocalDateTime getLastLoginTime() { return lastLoginTime; }
    }
}

