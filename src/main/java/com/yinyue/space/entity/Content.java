package com.yinyue.space.entity;

import java.time.LocalDateTime;

/**
 * 内容实体类
 * 用于统一管理电子书和音乐内容
 */
public class Content {
    public enum ContentType {
        BOOK,   // 电子书
        MUSIC   // 音乐
    }
    
    private String contentId;
    private String title;
    private String author;        // 作者/歌手
    private ContentType type;
    private String description;   // 描述
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private int viewCount;        // 浏览次数
    private int favoriteCount;    // 收藏次数
    private double rating;        // 评分（0-5）
    
    public Content(String contentId, String title, String author, ContentType type) {
        this.contentId = contentId;
        this.title = title;
        this.author = author;
        this.type = type;
        this.createTime = LocalDateTime.now();
        this.updateTime = LocalDateTime.now();
        this.viewCount = 0;
        this.favoriteCount = 0;
        this.rating = 0.0;
    }
    
    // Getters and Setters
    public String getContentId() {
        return contentId;
    }
    
    public void setContentId(String contentId) {
        this.contentId = contentId;
    }
    
    public String getTitle() {
        return title;
    }
    
    public void setTitle(String title) {
        this.title = title;
    }
    
    public String getAuthor() {
        return author;
    }
    
    public void setAuthor(String author) {
        this.author = author;
    }
    
    public ContentType getType() {
        return type;
    }
    
    public void setType(ContentType type) {
        this.type = type;
    }
    
    public String getDescription() {
        return description;
    }
    
    public void setDescription(String description) {
        this.description = description;
    }
    
    public LocalDateTime getCreateTime() {
        return createTime;
    }
    
    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
    
    public LocalDateTime getUpdateTime() {
        return updateTime;
    }
    
    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }
    
    public int getViewCount() {
        return viewCount;
    }
    
    public void setViewCount(int viewCount) {
        this.viewCount = viewCount;
    }
    
    public void incrementViewCount() {
        this.viewCount++;
    }
    
    public int getFavoriteCount() {
        return favoriteCount;
    }
    
    public void setFavoriteCount(int favoriteCount) {
        this.favoriteCount = favoriteCount;
    }
    
    public void incrementFavoriteCount() {
        this.favoriteCount++;
    }
    
    public void decrementFavoriteCount() {
        if (this.favoriteCount > 0) {
            this.favoriteCount--;
        }
    }
    
    public double getRating() {
        return rating;
    }
    
    public void setRating(double rating) {
        this.rating = Math.max(0.0, Math.min(5.0, rating));
    }
    
    @Override
    public String toString() {
        return String.format("Content{id='%s', title='%s', author='%s', type=%s, views=%d, favorites=%d, rating=%.1f}",
            contentId, title, author, type, viewCount, favoriteCount, rating);
    }
}

