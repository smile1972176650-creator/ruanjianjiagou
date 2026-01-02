package com.yinyue.space.service;

import com.yinyue.space.entity.Content;
import com.yinyue.space.util.DataManager;
import java.util.ArrayList;
import java.util.List;

/**
 * 内容搜索服务
 * 提供内容搜索、推荐等功能
 */
public class ContentSearchService {
    
    /**
     * 按标题搜索
     */
    public static List<SearchResult> searchByTitle(String keyword, Content.ContentType type) {
        List<SearchResult> results = new ArrayList<>();
        
        if (keyword == null || keyword.trim().isEmpty()) {
            return results;
        }
        
        keyword = keyword.toLowerCase().trim();
        
        if (type == Content.ContentType.BOOK || type == null) {
            String[] bookIds = DataManager.getAllBookIds();
            for (String bookId : bookIds) {
                String title = DataManager.getBookTitle(bookId);
                if (title.toLowerCase().contains(keyword)) {
                    results.add(new SearchResult(bookId, title, "书籍", null));
                }
            }
        }
        
        if (type == Content.ContentType.MUSIC || type == null) {
            String[] musicIds = DataManager.getAllMusicIds();
            for (String musicId : musicIds) {
                String title = DataManager.getMusicTitle(musicId);
                if (title.toLowerCase().contains(keyword)) {
                    results.add(new SearchResult(musicId, title, "音乐", null));
                }
            }
        }
        
        return results;
    }
    
    /**
     * 获取热门内容（按访问次数）
     * 返回所有书籍和音乐内容，按类型分组
     */
    public static List<SearchResult> getPopularContent(int limit) {
        List<SearchResult> results = new ArrayList<>();
        
        // 返回所有书籍（热门内容）
        String[] bookIds = DataManager.getAllBookIds();
        for (String bookId : bookIds) {
            results.add(new SearchResult(bookId, DataManager.getBookTitle(bookId), "书籍", null));
        }
        
        // 返回所有音乐（热门内容）
        String[] musicIds = DataManager.getAllMusicIds();
        for (String musicId : musicIds) {
            results.add(new SearchResult(musicId, DataManager.getMusicTitle(musicId), "音乐", null));
        }
        
        // 如果指定了limit，只返回前limit个
        if (limit > 0 && results.size() > limit) {
            return results.subList(0, limit);
        }
        
        return results;
    }
    
    /**
     * 获取推荐内容（基于用户访问历史）
     */
    public static List<SearchResult> getRecommendedContent(String userId, int limit) {
        // 简单的推荐算法：返回热门内容
        // 可以扩展为基于协同过滤、内容相似度等算法
        return getPopularContent(limit);
    }
    
    /**
     * 搜索结果
     */
    public static class SearchResult {
        private String contentId;
        private String title;
        private String contentType;
        private String author;
        
        public SearchResult(String contentId, String title, String contentType, String author) {
            this.contentId = contentId;
            this.title = title;
            this.contentType = contentType;
            this.author = author;
        }
        
        public String getContentId() { return contentId; }
        public String getTitle() { return title; }
        public String getContentType() { return contentType; }
        public String getAuthor() { return author; }
    }
}

