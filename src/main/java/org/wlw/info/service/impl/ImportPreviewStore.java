package org.wlw.info.service.impl;

import org.springframework.stereotype.Component;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 导入预览内存缓存（课设简化实现，无 Redis）
 *
 * <p>parse 返回 previewToken，confirm / 预览错误报告按 token 取出快照，
 * 超时 30 分钟自动失效。生产环境可替换为 Redis 或临时表。</p>
 */
@Component
public class ImportPreviewStore {

    /** 预览快照有效期：30 分钟 */
    private static final long TTL_MILLIS = 30 * 60 * 1000L;

    private final Map<String, ParseSnapshot> cache = new ConcurrentHashMap<>();

    public String put(ParseSnapshot snapshot) {
        evictExpired();
        String token = UUID.randomUUID().toString().replace("-", "");
        cache.put(token, snapshot);
        return token;
    }

    public ParseSnapshot get(String token) {
        if (token == null) {
            return null;
        }
        ParseSnapshot snapshot = cache.get(token);
        if (snapshot == null) {
            return null;
        }
        // 惰性过期
        if (System.currentTimeMillis() - snapshot.getCreateTime().atZone(java.time.ZoneId.systemDefault())
                .toInstant().toEpochMilli() > TTL_MILLIS) {
            cache.remove(token);
            return null;
        }
        return snapshot;
    }

    public void remove(String token) {
        if (token != null) {
            cache.remove(token);
        }
    }

    private void evictExpired() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<String, ParseSnapshot>> it = cache.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, ParseSnapshot> e = it.next();
            long created = e.getValue().getCreateTime().atZone(java.time.ZoneId.systemDefault())
                    .toInstant().toEpochMilli();
            if (now - created > TTL_MILLIS) {
                it.remove();
            }
        }
    }
}
