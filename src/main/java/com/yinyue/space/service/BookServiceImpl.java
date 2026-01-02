package com.yinyue.space.service;

import com.yinyue.space.entity.User;
import com.yinyue.space.util.DataManager;

/**
 * 电子书服务实现类（RealSubject）
 * 负责从数据源加载完整的电子书文本
 */
public class BookServiceImpl implements IContentService {
    
    @Override
    public ContentResult displayContent(User user, String contentId) {
        // 模拟从数据库加载完整书籍内容
        String bookData = DataManager.getBookContent(contentId);
        
        if (bookData == null) {
            return new ContentResult(contentId, "未知书籍", "", false, 
                "书籍不存在！");
        }
        
        String[] parts = bookData.split("\\|");
        if (parts.length < 2) {
            return new ContentResult(contentId, "数据格式错误", "", false, 
                "书籍数据格式不正确！");
        }
        String title = parts[0];
        String fullContent = parts[1];
        
        // 真实服务总是返回完整内容
        // 内容过滤由代理层处理
        // 不使用String.format()避免特殊字符导致的格式化错误
        String formattedContent = "【完整内容】\n" + fullContent;
        return new ContentResult(contentId, title, formattedContent, true, 
            "完整内容已加载");
    }
    
    /**
     * 获取完整文本（供代理调用）
     */
    public String getFullText(String contentId) {
        String bookData = DataManager.getBookContent(contentId);
        if (bookData == null) {
            return null;
        }
        String[] parts = bookData.split("\\|");
        return parts.length > 1 ? parts[1] : "";
    }
    
    /**
     * 获取试读内容（前N章或前10%）
     */
    public String getPreviewText(String contentId, int previewLength) {
        String fullText = getFullText(contentId);
        if (fullText == null || fullText.length() <= previewLength) {
            return fullText != null ? "【试读内容】\n" + fullText : null;
        }
        String previewText = fullText.substring(0, previewLength);
        // 尝试在句号或换行处截断，使内容更完整
        int lastPeriod = previewText.lastIndexOf('。');
        int lastNewline = previewText.lastIndexOf('\n');
        int cutPoint = Math.max(lastPeriod, lastNewline);
        if (cutPoint > previewLength * 0.7) { // 如果截断点不太远，使用它
            previewText = previewText.substring(0, cutPoint + 1);
        }
        // 不使用String.format()避免特殊字符导致的格式化错误
        return "【试读内容】\n" + previewText + "\n\n━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n" +
            "⚠️ 提示：以上为试读内容（前10%），完整版请升级VIP会员！\n" +
            "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━";
    }
}

