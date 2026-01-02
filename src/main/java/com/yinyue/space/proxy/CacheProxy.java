package com.yinyue.space.proxy;

import com.yinyue.space.entity.User;
import com.yinyue.space.service.IContentService;
import com.yinyue.space.util.AuditLogger;
import java.util.HashMap;
import java.util.Map;

/**
 * 缓存代理（Cache Proxy）
 * 在代理层添加缓存功能，避免重复加载相同内容
 * 这是代理模式的另一个重要应用场景
 */
public class CacheProxy implements IContentService {
    private final IContentService realService;
    private final Map<String, ContentCache> cache = new HashMap<>();
    private int cacheHits = 0;      // 缓存命中次数
    private int cacheMisses = 0;    // 缓存未命中次数
    
    public CacheProxy(IContentService realService) {
        this.realService = realService;
    }
    
    @Override
    public ContentResult displayContent(User user, String contentId) {
        String cacheKey = generateCacheKey(user, contentId);
        
        // 检查缓存
        if (cache.containsKey(cacheKey)) {
            ContentCache cached = cache.get(cacheKey);
            // 检查缓存是否过期（这里简单设置为不过期，实际可以设置TTL）
            cacheHits++;
            AuditLogger.log(user, contentId, "缓存", "缓存命中", 
                String.format("从缓存加载，节省加载时间。缓存命中率：%.1f%%", getCacheHitRate()));
            return cached.getResult();
        }
        
        // 缓存未命中，调用真实服务
        cacheMisses++;
        ContentResult result = realService.displayContent(user, contentId);
        
        // 将结果存入缓存
        cache.put(cacheKey, new ContentCache(result));
        AuditLogger.log(user, contentId, "缓存", "缓存未命中", 
            String.format("首次加载，已缓存。缓存命中率：%.1f%%", getCacheHitRate()));
        
        return result;
    }
    
    /**
     * 生成缓存键
     */
    private String generateCacheKey(User user, String contentId) {
        // 根据用户身份和内容ID生成缓存键
        // VIP和普通用户看到的内容不同，所以需要区分
        return user.getUserId() + "_" + user.getLevel() + "_" + contentId;
    }
    
    /**
     * 获取缓存命中率
     */
    public double getCacheHitRate() {
        int total = cacheHits + cacheMisses;
        if (total == 0) return 0.0;
        return (cacheHits * 100.0) / total;
    }
    
    /**
     * 获取缓存统计信息
     */
    public CacheStats getCacheStats() {
        return new CacheStats(cache.size(), cacheHits, cacheMisses, getCacheHitRate());
    }
    
    /**
     * 清空缓存
     */
    public void clearCache() {
        cache.clear();
        cacheHits = 0;
        cacheMisses = 0;
    }
    
    /**
     * 缓存条目
     */
    private static class ContentCache {
        private final ContentResult result;
        
        public ContentCache(ContentResult result) {
            this.result = result;
        }
        
        public ContentResult getResult() {
            return result;
        }
    }
    
    /**
     * 缓存统计信息
     */
    public static class CacheStats {
        private final int cacheSize;
        private final int hits;
        private final int misses;
        private final double hitRate;
        
        public CacheStats(int cacheSize, int hits, int misses, double hitRate) {
            this.cacheSize = cacheSize;
            this.hits = hits;
            this.misses = misses;
            this.hitRate = hitRate;
        }
        
        public int getCacheSize() { return cacheSize; }
        public int getHits() { return hits; }
        public int getMisses() { return misses; }
        public double getHitRate() { return hitRate; }
    }
}

