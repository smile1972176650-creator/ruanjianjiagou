package com.yinyue.space.util;

import com.yinyue.space.entity.User;

/**
 * 权限验证服务
 * 负责验证用户身份和访问权限
 */
public class AuthService {
    
    /**
     * 验证用户是否有权限访问内容
     * @param user 用户对象
     * @return 验证结果
     */
    public static AuthResult verifyAccess(User user) {
        if (user == null) {
            return new AuthResult(false, "用户未登录");
        }
        
        if (user.isVip()) {
            return new AuthResult(true, "VIP用户，拥有完整访问权限");
        }
        
        if (user.canAccess()) {
            return new AuthResult(true, 
                String.format("普通用户，剩余配额：%d/%d", 
                    user.getDailyQuota() - user.getUsedQuota(), user.getDailyQuota()));
        }
        
        return new AuthResult(false, 
            String.format("配额已用完（%d/%d），请升级VIP", 
                user.getUsedQuota(), user.getDailyQuota()));
    }
    
    /**
     * 权限验证结果
     */
    public static class AuthResult {
        private boolean authorized;
        private String message;
        
        public AuthResult(boolean authorized, String message) {
            this.authorized = authorized;
            this.message = message;
        }
        
        public boolean isAuthorized() {
            return authorized;
        }
        
        public String getMessage() {
            return message;
        }
    }
}

