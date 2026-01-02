package com.yinyue.space.service;

import com.yinyue.space.entity.User;
import com.yinyue.space.util.DataManager;

/**
 * 音乐服务实现类（RealSubject）
 * 负责加载并播放完整的音轨数据
 */
public class MusicServiceImpl implements IContentService {
    
    @Override
    public ContentResult displayContent(User user, String contentId) {
        // 模拟从数据库加载完整音乐内容
        String musicData = DataManager.getMusicContent(contentId);
        
        if (musicData == null) {
            return new ContentResult(contentId, "未知音乐", "", false, 
                "音乐不存在！");
        }
        
        String[] parts = musicData.split("\\|");
        String title = parts[0];
        String fullLyrics = parts[1];
        int duration = Integer.parseInt(parts[2]); // 总时长（秒）
        
        // 真实服务总是返回完整内容
        // 使用字符串拼接避免String.format()对特殊字符的处理问题
        int minutes = duration / 60;
        int seconds = duration % 60;
        String formattedContent = "【完整歌词】\n" + fullLyrics + "\n\n【歌曲信息】\n" +
            "总时长：" + duration + "秒（" + minutes + "分" + seconds + "秒）";
        return new ContentResult(contentId, title, formattedContent, true, "完整内容已加载");
    }
    
    /**
     * 获取完整歌词和时长
     */
    public String getFullLyrics(String contentId) {
        String musicData = DataManager.getMusicContent(contentId);
        if (musicData == null) {
            return null;
        }
        String[] parts = musicData.split("\\|");
        return parts.length > 1 ? parts[1] : "";
    }
    
    /**
     * 获取总时长（秒）
     */
    public int getDuration(String contentId) {
        String musicData = DataManager.getMusicContent(contentId);
        if (musicData == null) {
            return 0;
        }
        String[] parts = musicData.split("\\|");
        return parts.length > 2 ? Integer.parseInt(parts[2]) : 0;
    }
    
    /**
     * 获取试听内容（前30秒或前30%歌词）
     */
    public String getPreviewContent(String contentId, int previewSeconds) {
        String fullLyrics = getFullLyrics(contentId);
        int totalDuration = getDuration(contentId);
        
        if (fullLyrics == null) {
            return null;
        }
        
        // 计算试听时长对应的歌词比例
        int previewLength = (int) (fullLyrics.length() * (previewSeconds / (double) totalDuration));
        if (previewLength >= fullLyrics.length()) {
            previewLength = fullLyrics.length() / 3; // 默认前30%
        }
        
        String previewLyrics = fullLyrics.substring(0, Math.min(previewLength, fullLyrics.length()));
        // 尝试在换行处截断，使歌词更完整
        int lastNewline = previewLyrics.lastIndexOf('\n');
        if (lastNewline > previewLength * 0.7) {
            previewLyrics = previewLyrics.substring(0, lastNewline);
        }
        // 使用字符串拼接避免String.format()对特殊字符的处理问题
        int totalMinutes = totalDuration / 60;
        int totalSeconds = totalDuration % 60;
        return "【试听歌词】\n" + previewLyrics + "\n\n" +
            "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n" +
            "⚠️ 提示：以上为试听内容（前" + previewSeconds + "秒），完整版请升级VIP会员！\n" +
            "试听时长：" + previewSeconds + "秒 / 总时长：" + totalDuration + "秒（" + 
            totalMinutes + "分" + totalSeconds + "秒）\n" +
            "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━";
    }
}

