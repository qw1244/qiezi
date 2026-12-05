package com.cms.video.security;

import com.cms.video.common.RedisKeys;
import com.cms.video.config.CmsProps;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class TokenStore {

    private final StringRedisTemplate redis;
    private final CmsProps cmsProps;

    public void saveUser(Long userId, String token) {
        redis.opsForValue().set(
                RedisKeys.userToken(userId),
                token,
                Duration.ofHours(cmsProps.getJwt().getUserTtlHours())
        );
    }

    public void saveAdmin(Long adminId, String token) {
        // 多设备同时登录: 令牌存进 Set (不覆盖), 每次登录只追加一个;
        // 退出/改密码时 removeAdmin 会删整个 Set (全设备下线)。
        // JWT 本身 24h 过期, 拦截器先验 JWT 再查 Set, 所以 Set 里的旧令牌无害;
        // 每次登录都续期整个 Key 的 TTL, 24h 无登录则 Key 自动过期。
        String key = RedisKeys.adminToken(adminId);
        redis.opsForSet().add(key, token);
        redis.expire(key, Duration.ofHours(cmsProps.getJwt().getAdminTtlHours()));
    }

    public boolean matchUser(Long userId, String token) {
        String cached = redis.opsForValue().get(RedisKeys.userToken(userId));
        return token != null && token.equals(cached);
    }

    public boolean matchAdmin(Long adminId, String token) {
        if (token == null) {
            return false;
        }
        Boolean member = redis.opsForSet().isMember(RedisKeys.adminToken(adminId), token);
        return Boolean.TRUE.equals(member);
    }

    public void removeUser(Long userId) {
        redis.delete(RedisKeys.userToken(userId));
    }

    public void removeAdmin(Long adminId) {
        redis.delete(RedisKeys.adminToken(adminId));
    }
}
