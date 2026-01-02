package com.yinyue.space.service;

import com.yinyue.space.util.DataManager;
import java.util.*;

/**
 * 收藏服务
 * 管理用户的收藏内容
 */
public class FavoriteService {
    // 用户收藏映射：userId -> Set<contentId>
    private static final Map<String, Set<String>> userFavorites = new HashMap<>();
    
    /**
     * 添加收藏
     */
    public static boolean addFavorite(String userId, String contentId) {
        if (userId == null || contentId == null) {
            return false;
        }
        
        userFavorites.computeIfAbsent(userId, k -> new HashSet<>()).add(contentId);
        return true;
    }
    
    /**
     * 取消收藏
     */
    public static boolean removeFavorite(String userId, String contentId) {
        Set<String> favorites = userFavorites.get(userId);
        if (favorites == null) {
            return false;
        }
        return favorites.remove(contentId);
    }
    
    /**
     * 检查是否已收藏
     */
    public static boolean isFavorite(String userId, String contentId) {
        Set<String> favorites = userFavorites.get(userId);
        return favorites != null && favorites.contains(contentId);
    }
    
    /**
     * 获取用户的所有收藏
     */
    public static List<FavoriteItem> getUserFavorites(String userId) {
        Set<String> favorites = userFavorites.get(userId);
        if (favorites == null || favorites.isEmpty()) {
            return new ArrayList<>();
        }
        
        List<FavoriteItem> items = new ArrayList<>();
        for (String contentId : favorites) {
            // 判断是书籍还是音乐
            String title;
            String contentType;
            
            if (DataManager.getBookContent(contentId) != null) {
                title = DataManager.getBookTitle(contentId);
                contentType = "书籍";
            } else if (DataManager.getMusicContent(contentId) != null) {
                title = DataManager.getMusicTitle(contentId);
                contentType = "音乐";
            } else {
                continue;
            }
            
            items.add(new FavoriteItem(contentId, title, contentType));
        }
        
        return items;
    }
    
    /**
     * 获取收藏数量
     */
    public static int getFavoriteCount(String userId) {
        Set<String> favorites = userFavorites.get(userId);
        return favorites == null ? 0 : favorites.size();
    }
    
    /**
     * 收藏项
     */
    public static class FavoriteItem {
        private String contentId;
        private String title;
        private String contentType;
        
        public FavoriteItem(String contentId, String title, String contentType) {
            this.contentId = contentId;
            this.title = title;
            this.contentType = contentType;
        }
        
        public String getContentId() { return contentId; }
        public String getTitle() { return title; }
        public String getContentType() { return contentType; }
    }
}

