package com.yinyue.space.proxy;

import com.yinyue.space.entity.User;
import com.yinyue.space.service.IContentService;
import com.yinyue.space.service.MusicServiceImpl;
import com.yinyue.space.util.AuditLogger;
import com.yinyue.space.util.AuthService;
import com.yinyue.space.util.DataManager;
import com.yinyue.space.util.ProxyMonitor;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * 动态代理实现
 * 使用Java的java.lang.reflect.Proxy实现
 * 电子书和音乐可以共用同一个代理逻辑，代码更优雅
 */
public class DynamicProxy {
    
    /**
     * 创建动态代理对象
     * @param target 目标对象（真实主题）
     * @param contentType 内容类型
     * @return 代理对象
     */
    public static IContentService createProxy(IContentService target, String contentType) {
        // Proxy.newProxyInstance返回Object，需要强制转换为IContentService
        // 这是动态代理的标准用法，类型安全由接口保证
        return (IContentService) Proxy.newProxyInstance(
            target.getClass().getClassLoader(),
            target.getClass().getInterfaces(),
            new ContentInvocationHandler(target, contentType)
        );
    }
    
    /**
     * 调用处理器
     */
    private static class ContentInvocationHandler implements InvocationHandler {
        private final IContentService target;
        private final String contentType;
        
        public ContentInvocationHandler(IContentService target, String contentType) {
            this.target = target;
            this.contentType = contentType;
        }
        
        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            // 只拦截displayContent方法
            if ("displayContent".equals(method.getName()) && args.length == 2) {
                long startTime = System.currentTimeMillis();
                User user = (User) args[0];
                String contentId = (String) args[1];
                
                // 记录代理步骤
                ProxyMonitor.recordProxyStep("1. 动态代理拦截", "DynamicProxy拦截到方法调用", startTime);
                
                // 1. 权限验证
                ProxyMonitor.recordProxyStep("2. 权限验证", "调用AuthService验证用户权限", System.currentTimeMillis());
                AuthService.AuthResult authResult = AuthService.verifyAccess(user);
                AuditLogger.logAuth(user, authResult.isAuthorized(), authResult.getMessage());
                
                if (!authResult.isAuthorized()) {
                    long endTime = System.currentTimeMillis();
                    ProxyMonitor.recordProxyStep("3. 访问拒绝", "权限验证失败，拒绝访问", endTime);
                    ProxyMonitor.recordAccess(user, contentId, contentType, endTime - startTime, false);
                    AuditLogger.log(user, contentId, contentType, "拒绝访问", 
                        "权限不足：" + authResult.getMessage());
                    return new IContentService.ContentResult(contentId, "访问被拒绝", "", false, 
                        authResult.getMessage());
                }
                
                // 2. 调用目标方法
                ProxyMonitor.recordProxyStep("3. 调用真实服务", "调用RealSubject的displayContent方法", System.currentTimeMillis());
                IContentService.ContentResult result = (IContentService.ContentResult) 
                    method.invoke(target, args);
                
                // 3. 根据用户身份进行内容过滤
                ProxyMonitor.recordProxyStep("4. 内容过滤", user.isVip() ? "VIP用户，获取完整内容" : "普通用户，获取试读/试听内容", 
                    System.currentTimeMillis());
                long endTime = System.currentTimeMillis();
                
                if (user.isVip()) {
                    ProxyMonitor.recordProxyStep("5. 返回结果", "代理处理完成，返回完整内容", endTime);
                    ProxyMonitor.recordAccess(user, contentId, contentType, endTime - startTime, true);
                    AuditLogger.log(user, contentId, contentType, "放行", "VIP用户获取完整内容");
                    return new IContentService.ContentResult(
                        result.getContentId(), result.getTitle(), 
                        result.getContent(), true, "VIP用户，已获取完整内容");
                } else {
                    // 普通用户：返回试读/试听内容
                    IContentService.ContentResult previewResult = getPreviewResult(result, contentId);
                    user.consumeQuota();
                    ProxyMonitor.recordProxyStep("5. 返回结果", "代理处理完成，返回试读/试听内容", endTime);
                    ProxyMonitor.recordAccess(user, contentId, contentType, endTime - startTime, true);
                    AuditLogger.log(user, contentId, contentType, "试读/试听", 
                        "普通用户，剩余配额：" + (user.getDailyQuota() - user.getUsedQuota()) + "/" + user.getDailyQuota());
                    return previewResult;
                }
            }
            
            // 其他方法直接调用
            return method.invoke(target, args);
        }
        
        /**
         * 获取试读/试听结果
         */
        private IContentService.ContentResult getPreviewResult(
                IContentService.ContentResult originalResult, String contentId) {
            
            if ("书籍".equals(contentType)) {
                // 从DataManager获取完整文本
                String bookData = DataManager.getBookContent(contentId);
                if (bookData == null) {
                    return originalResult;
                }
                String[] parts = bookData.split("\\|");
                if (parts.length < 2) {
                    return originalResult;
                }
                String fullText = parts[1];
                
                // 试读前10%（约前500字符）
                int previewLength = Math.min(500, fullText.length() / 10);
                String previewText = fullText.substring(0, previewLength);
                // 尝试在句号或换行处截断
                int lastPeriod = previewText.lastIndexOf('。');
                int lastNewline = previewText.lastIndexOf('\n');
                int cutPoint = Math.max(lastPeriod, lastNewline);
                if (cutPoint > previewLength * 0.7) {
                    previewText = previewText.substring(0, cutPoint + 1);
                }
                // 使用字符串拼接避免String.format()对特殊字符的处理问题
                String formattedPreview = "【试读内容】\n" + previewText + "\n\n" +
                    "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n" +
                    "⚠️ 提示：以上为试读内容（前10%），完整版请升级VIP会员！\n" +
                    "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━";
                return new IContentService.ContentResult(
                    originalResult.getContentId(), originalResult.getTitle(), 
                    formattedPreview, false, "试读内容（前10%），完整版请升级VIP");
            } else if ("音乐".equals(contentType)) {
                // 使用MusicServiceImpl获取试听内容
                MusicServiceImpl musicService = new MusicServiceImpl();
                String fullLyrics = musicService.getFullLyrics(contentId);
                int totalDuration = musicService.getDuration(contentId);
                
                if (fullLyrics == null || totalDuration == 0) {
                    return originalResult;
                }
                
                // 试听前30秒
                int previewSeconds = Math.min(30, totalDuration / 3);
                String previewContent = musicService.getPreviewContent(contentId, previewSeconds);
                
                // 使用字符串拼接避免String.format()对特殊字符的处理问题
                String message = "试听内容（前" + previewSeconds + "秒），完整版请升级VIP";
                return new IContentService.ContentResult(
                    originalResult.getContentId(), originalResult.getTitle(), 
                    previewContent, false, message);
            }
            
            return originalResult;
        }
    }
}

