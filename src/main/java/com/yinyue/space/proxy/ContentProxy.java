package com.yinyue.space.proxy;

import com.yinyue.space.entity.User;
import com.yinyue.space.service.BookServiceImpl;
import com.yinyue.space.service.IContentService;
import com.yinyue.space.service.MusicServiceImpl;
import com.yinyue.space.util.AuditLogger;
import com.yinyue.space.util.AuthService;
import com.yinyue.space.util.DataManager;
import com.yinyue.space.util.ProxyMonitor;

/**
 * 内容代理类（Proxy）
 * 在客户端与真实业务逻辑之间架起桥梁
 * 负责权限鉴权、内容过滤、审计日志
 */
public class ContentProxy implements IContentService {
    private IContentService realService;
    private String contentType; // "书籍" 或 "音乐"
    
    /**
     * 构造函数
     * @param contentType 内容类型
     */
    public ContentProxy(String contentType) {
        this.contentType = contentType;
        // 根据类型创建对应的真实服务
        if ("书籍".equals(contentType)) {
            this.realService = new BookServiceImpl();
        } else if ("音乐".equals(contentType)) {
            this.realService = new MusicServiceImpl();
        }
    }
    
    @Override
    public ContentResult displayContent(User user, String contentId) {
        long startTime = System.currentTimeMillis();
        
        // 记录代理步骤
        ProxyMonitor.recordProxyStep("1. 代理拦截", "ContentProxy拦截到访问请求", startTime);
        
        // 1. 权限验证
        ProxyMonitor.recordProxyStep("2. 权限验证", "调用AuthService验证用户权限", System.currentTimeMillis());
        AuthService.AuthResult authResult = AuthService.verifyAccess(user);
        AuditLogger.logAuth(user, authResult.isAuthorized(), authResult.getMessage());
        
        if (!authResult.isAuthorized()) {
            // 权限验证失败，记录日志并返回拒绝结果
            long endTime = System.currentTimeMillis();
            ProxyMonitor.recordProxyStep("3. 访问拒绝", "权限验证失败，拒绝访问", endTime);
            ProxyMonitor.recordAccess(user, contentId, contentType, endTime - startTime, false);
            AuditLogger.log(user, contentId, contentType, "拒绝访问", 
                "权限不足：" + authResult.getMessage());
            return new ContentResult(contentId, "访问被拒绝", "", false, 
                authResult.getMessage());
        }
        
        // 2. 根据用户身份进行内容过滤
        ProxyMonitor.recordProxyStep("3. 内容过滤", user.isVip() ? "VIP用户，获取完整内容" : "普通用户，获取试读/试听内容", 
            System.currentTimeMillis());
        ContentResult result;
        if (user.isVip()) {
            // VIP用户：获取完整内容
            result = realService.displayContent(user, contentId);
            result = new ContentResult(result.getContentId(), result.getTitle(), 
                result.getContent(), true, "VIP用户，已获取完整内容");
            AuditLogger.log(user, contentId, contentType, "放行", "VIP用户获取完整内容");
        } else {
            // 普通用户：获取试读/试听内容
            result = getPreviewContent(user, contentId);
            user.consumeQuota(); // 消耗配额
            AuditLogger.log(user, contentId, contentType, "试读/试听", 
                String.format("普通用户，剩余配额：%d/%d", 
                    user.getDailyQuota() - user.getUsedQuota(), user.getDailyQuota()));
        }
        
        long endTime = System.currentTimeMillis();
        ProxyMonitor.recordProxyStep("4. 返回结果", "代理处理完成，返回内容", endTime);
        ProxyMonitor.recordAccess(user, contentId, contentType, endTime - startTime, true);
        
        // 更新用户访问计数
        user.incrementAccessCount();
        
        return result;
    }
    
    /**
     * 获取试读/试听内容
     */
    private ContentResult getPreviewContent(User user, String contentId) {
        if ("书籍".equals(contentType)) {
            BookServiceImpl bookService = (BookServiceImpl) realService;
            String fullText = bookService.getFullText(contentId);
            if (fullText == null) {
                return new ContentResult(contentId, "未知书籍", "", false, "书籍不存在！");
            }
            
            // 试读前10%（约前500字符）
            int previewLength = Math.min(500, fullText.length() / 10);
            String previewText = bookService.getPreviewText(contentId, previewLength);
            String title = DataManager.getBookTitle(contentId);
            
            return new ContentResult(contentId, title, previewText, false, 
                "试读内容（前10%），完整版请升级VIP");
        } else if ("音乐".equals(contentType)) {
            MusicServiceImpl musicService = (MusicServiceImpl) realService;
            String fullLyrics = musicService.getFullLyrics(contentId);
            int totalDuration = musicService.getDuration(contentId);
            
            if (fullLyrics == null) {
                return new ContentResult(contentId, "未知音乐", "", false, "音乐不存在！");
            }
            
            // 试听前30秒
            int previewSeconds = Math.min(30, totalDuration / 3);
            String previewContent = musicService.getPreviewContent(contentId, previewSeconds);
            String title = DataManager.getMusicTitle(contentId);
            
            return new ContentResult(contentId, title, previewContent, false, 
                String.format("试听内容（前%d秒），完整版请升级VIP", previewSeconds));
        }
        
        return new ContentResult(contentId, "未知内容", "", false, "内容类型错误");
    }
    
    /**
     * 虚拟代理：模拟资源加载延迟
     */
    public ContentResult displayContentWithDelay(User user, String contentId) {
        ProxyMonitor.recordProxyStep("0. 虚拟代理", "模拟资源加载延迟...", System.currentTimeMillis());
        System.out.println("【虚拟代理】资源加载中...");
        
        try {
            // 模拟加载延迟
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        System.out.println("【虚拟代理】资源加载完成！");
        ProxyMonitor.recordProxyStep("0. 虚拟代理", "资源加载完成", System.currentTimeMillis());
        return displayContent(user, contentId);
    }
}

