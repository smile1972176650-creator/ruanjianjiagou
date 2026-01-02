package com.yinyue.space.service;

import com.yinyue.space.entity.User;

/**
 * 内容服务抽象接口（Subject）
 * 定义核心行为：displayContent
 */
public interface IContentService {
    /**
     * 显示内容
     * @param user 用户对象
     * @param contentId 内容ID
     * @return 内容信息
     */
    ContentResult displayContent(User user, String contentId);
    
    /**
     * 内容结果封装类
     */
    class ContentResult {
        private String contentId;
        private String title;
        private String content;
        private boolean isFullContent;  // 是否为完整内容
        private String message;         // 提示信息
        
        public ContentResult(String contentId, String title, String content, 
                           boolean isFullContent, String message) {
            this.contentId = contentId;
            this.title = title;
            this.content = content;
            this.isFullContent = isFullContent;
            this.message = message;
        }
        
        public String getContentId() {
            return contentId;
        }
        
        public String getTitle() {
            return title;
        }
        
        public String getContent() {
            return content;
        }
        
        public boolean isFullContent() {
            return isFullContent;
        }
        
        public String getMessage() {
            return message;
        }
        
        @Override
        public String toString() {
            return String.format("ContentResult{title='%s', isFull=%s, message='%s'}", 
                title, isFullContent, message);
        }
    }
}

