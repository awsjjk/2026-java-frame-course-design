package com.petcare.common.util;

import java.util.Date;
import java.util.concurrent.ConcurrentHashMap;

/**
 * JWT 退出登录黑名单工具类。
 * <p>
 * 用于记录已主动退出登录但尚未自然过期的 Token，并在校验与写入时自动惰性清理过期条目，
 * 避免无状态 JWT 退出后在有效期内继续被复用。
 */
public final class TokenBlacklist {

    private static final ConcurrentHashMap<String, Long> BLACKLIST = new ConcurrentHashMap<>();

    private TokenBlacklist() {
    }

    /**
     * 将已注销的 Token 加入黑名单，直到其自然过期时间。
     *
     * @param token      JWT 字符串
     * @param expiration Token 过期时间（为空时默认保留 24 小时）
     */
    public static void add(String token, Date expiration) {
        if (token == null || token.isBlank()) {
            return;
        }
        long now = System.currentTimeMillis();
        long expireAt = expiration != null ? expiration.getTime() : (now + 24L * 60 * 60 * 1000);
        if (expireAt > now) {
            BLACKLIST.put(token, expireAt);
        }
        cleanupExpired(now);
    }

    /**
     * 判断指定 Token 是否已退出登录（处于有效黑名单中）。
     *
     * @param token JWT 字符串
     * @return {@code true} 表示已注销失效，{@code false} 表示未注销
     */
    public static boolean isBlacklisted(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        Long expireAt = BLACKLIST.get(token);
        if (expireAt == null) {
            return false;
        }
        long now = System.currentTimeMillis();
        if (expireAt <= now) {
            BLACKLIST.remove(token, expireAt);
            return false;
        }
        return true;
    }

    /**
     * 清空黑名单（主要用于单元测试环境重置）。
     */
    public static void clear() {
        BLACKLIST.clear();
    }

    private static void cleanupExpired(long now) {
        BLACKLIST.entrySet().removeIf(entry -> entry.getValue() <= now);
    }
}
