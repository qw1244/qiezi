package com.cms.video.modules.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cms.video.common.BizException;
import com.cms.video.common.RedisKeys;
import com.cms.video.config.CmsProps;
import com.cms.video.modules.cos.entity.CosCfg;
import com.cms.video.modules.cos.service.CosService;
import com.cms.video.modules.cos.vo.CosCredVo;
import com.cms.video.modules.user.dto.AvatarCredReq;
import com.cms.video.modules.user.dto.AvatarSaveReq;
import com.cms.video.modules.user.dto.LoginReq;
import com.cms.video.modules.user.dto.PwdReq;
import com.cms.video.modules.user.dto.RegisterReq;
import com.cms.video.modules.user.dto.TelegramLoginReq;
import com.cms.video.modules.user.entity.User;
import com.cms.video.modules.user.mapper.UserMapper;
import com.cms.video.modules.user.service.UserService;
import com.cms.video.modules.user.vo.LoginVo;
import com.cms.video.modules.user.vo.UserVo;
import com.cms.video.security.JwtUtil;
import com.cms.video.security.LoginGuard;
import com.cms.video.security.TokenStore;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final int REG_IP_LIMIT = 8;
    private static final Duration REG_IP_WINDOW = Duration.ofMinutes(1);
    private static final Duration REG_USER_LOCK = Duration.ofSeconds(8);
    private static final String LOGIN_SCOPE = "user";
    private static final int LOGIN_FAIL_LIMIT = 8;
    private static final Duration LOGIN_FAIL_WINDOW = Duration.ofMinutes(5);

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    /** initData 签名有效期（秒）：超过就要求重新打开 Mini App */
    private static final long TG_AUTH_MAX_AGE_SECONDS = 3600L;

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final TokenStore tokenStore;
    private final CmsProps cmsProps;
    private final StringRedisTemplate redis;
    private final LoginGuard loginGuard;
    private final CosService cosService;

    
    private final ConcurrentHashMap<String, Object> localLocks = new ConcurrentHashMap<>();

    @Override
    @Transactional
    public LoginVo register(RegisterReq req, String clientIp) {
        String username = req.getUsername() == null ? "" : req.getUsername().trim();
        if (!StringUtils.hasText(username)) {
            throw new BizException("请输入账号");
        }
        String lockKey = username.toLowerCase(Locale.ROOT);
        guardIpRate(clientIp);
        acquireUserLock(lockKey);
        Object local = localLocks.computeIfAbsent(lockKey, k -> new Object());
        synchronized (local) {
            try {
                Long cnt = userMapper.selectCount(new LambdaQueryWrapper<User>()
                        .eq(User::getUsername, username));
                if (cnt != null && cnt > 0) {
                    throw new BizException("账号已存在");
                }
                User user = new User();
                user.setUsername(username);
                user.setPassword(passwordEncoder.encode(req.getPassword()));
                String nick = StringUtils.hasText(req.getNickname()) ? req.getNickname().trim() : username;
                user.setNickname(nick);
                user.setAvatar("");
                user.setStatus(1);
                try {
                    userMapper.insert(user);
                } catch (DuplicateKeyException e) {
                    throw new BizException("账号已存在");
                } catch (DataIntegrityViolationException e) {
                    throw new BizException("账号已存在");
                }
                return buildLogin(user);
            } finally {
                localLocks.remove(lockKey, local);
                releaseUserLock(lockKey);
            }
        }
    }

    private void guardIpRate(String clientIp) {
        if (!StringUtils.hasText(clientIp) || "unknown".equalsIgnoreCase(clientIp)) {
            return;
        }
        String key = RedisKeys.regIp(clientIp);
        Long n = redis.opsForValue().increment(key);
        if (n != null && n == 1L) {
            redis.expire(key, REG_IP_WINDOW);
        }
        if (n != null && n > REG_IP_LIMIT) {
            throw new BizException("注册过于频繁，请稍后再试");
        }
    }

    private void acquireUserLock(String lockKey) {
        String key = RedisKeys.regUser(lockKey);
        Boolean ok = redis.opsForValue().setIfAbsent(key, "1", REG_USER_LOCK);
        if (Boolean.FALSE.equals(ok)) {
            throw new BizException("该账号正在注册中，请稍后重试");
        }
    }

    private void releaseUserLock(String lockKey) {
        redis.delete(RedisKeys.regUser(lockKey));
    }

    @Override
    public LoginVo login(LoginReq req, String clientIp) {
        String username = req.getUsername() == null ? "" : req.getUsername().trim();
        loginGuard.assertAllowed(LOGIN_SCOPE, clientIp, username, LOGIN_FAIL_LIMIT);
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (user == null || !passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            loginGuard.onFail(LOGIN_SCOPE, clientIp, username, LOGIN_FAIL_LIMIT, LOGIN_FAIL_WINDOW);
            throw new BizException("账号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            loginGuard.onFail(LOGIN_SCOPE, clientIp, username, LOGIN_FAIL_LIMIT, LOGIN_FAIL_WINDOW);
            throw new BizException("账号已禁用");
        }
        
        tokenStore.removeUser(user.getId());
        loginGuard.onSuccess(LOGIN_SCOPE, clientIp, username);
        return buildLogin(user);
    }

    @Override
    @Transactional
    public LoginVo telegramLogin(TelegramLoginReq req) {
        String botToken = cmsProps.getTelegram().getBotToken();
        if (!StringUtils.hasText(botToken)) {
            throw new BizException("Telegram 登录未配置，请联系管理员");
        }
        TgUser tgUser = verifyInitData(req.getInitData(), botToken.trim());
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getTelegramId, tgUser.id()));
        if (user == null) {
            user = new User();
            user.setTelegramId(tgUser.id());
            user.setUsername("tg_" + tgUser.id());
            // 这个账号不走密码登录：随机密码，永远不告诉用户
            user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
            String nick = (tgUser.firstName() + " " + tgUser.lastName()).trim();
            user.setNickname(StringUtils.hasText(nick) ? nick : "TG用户");
            String avatar = tgUser.photoUrl();
            user.setAvatar(StringUtils.hasText(avatar) && avatar.startsWith("https://") && avatar.length() <= 512 ? avatar : "");
            user.setStatus(1);
            try {
                userMapper.insert(user);
            } catch (DuplicateKeyException e) {
                // 并发重复创建：按 telegram_id 再查一次
                user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                        .eq(User::getTelegramId, tgUser.id()));
                if (user == null) {
                    throw new BizException("Telegram 登录失败，请重试");
                }
            }
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException("账号已禁用");
        }
        tokenStore.removeUser(user.getId());
        return buildLogin(user);
    }

    @Override
    public void logout(Long userId) {
        tokenStore.removeUser(userId);
    }

    @Override
    public UserVo profile(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        return toVo(user);
    }

    @Override
    public void changePwd(Long userId, PwdReq req) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        if (!passwordEncoder.matches(req.getOldPwd(), user.getPassword())) {
            throw new BizException("原密码不正确");
        }
        user.setPassword(passwordEncoder.encode(req.getNewPwd()));
        userMapper.updateById(user);
        tokenStore.removeUser(userId);
    }

    @Override
    public CosCredVo avatarCred(Long userId, AvatarCredReq req) {
        if (userMapper.selectById(userId) == null) {
            throw new BizException("用户不存在");
        }
        String contentType = req.getContentType() == null ? "" : req.getContentType().trim().toLowerCase(Locale.ROOT);
        if (!contentType.startsWith("image/") || contentType.contains("svg")) {
            throw new BizException("仅支持上传图片头像");
        }
        String folder = "avatar/" + userId;
        return cosService.createPutCred(folder, req.getFileName(), contentType);
    }

    @Override
    public UserVo updateAvatar(Long userId, AvatarSaveReq req) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        String avatar = req.getAvatar() == null ? "" : req.getAvatar().trim();
        if (!isAllowedAvatarUrl(avatar, userId)) {
            throw new BizException("头像地址无效");
        }
        user.setAvatar(avatar);
        userMapper.updateById(user);
        return toVo(user);
    }

    private boolean isAllowedAvatarUrl(String avatar, Long userId) {
        if (!StringUtils.hasText(avatar) || avatar.length() > 512) {
            return false;
        }
        if (!(avatar.startsWith("https://") || avatar.startsWith("http://"))) {
            return false;
        }
        if (!avatar.contains("/avatar/" + userId + "/")) {
            return false;
        }
        CosCfg cfg = cosService.getCfg();
        if (!StringUtils.hasText(cfg.getCdnHost())) {
            return false;
        }
        String host = cfg.getCdnHost().trim();
        if (host.endsWith("/")) {
            host = host.substring(0, host.length() - 1);
        }
        return avatar.startsWith(host + "/");
    }

    /** Telegram initData 里解析出的用户信息 */
    private record TgUser(long id, String firstName, String lastName, String photoUrl) {
    }

    /**
     * 校验 Telegram initData 签名（官方算法）：
     * secret = HMAC_SHA256(key="WebAppData", msg=botToken)，
     * 再对 data_check_string（除 hash 外的键值对按 key 排序，用 \n 连接）算一次 HMAC_SHA256。
     */
    private TgUser verifyInitData(String initData, String botToken) {
        if (!StringUtils.hasText(initData)) {
            throw new BizException("缺少 Telegram 登录数据");
        }
        Map<String, String> params = new TreeMap<>();
        try {
            for (String pair : initData.split("&")) {
                int i = pair.indexOf('=');
                if (i < 0) {
                    continue;
                }
                String k = URLDecoder.decode(pair.substring(0, i), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pair.substring(i + 1), StandardCharsets.UTF_8);
                params.put(k, v);
            }
        } catch (IllegalArgumentException e) {
            throw new BizException("Telegram 登录数据无效");
        }
        String hash = params.remove("hash");
        if (!StringUtils.hasText(hash)) {
            throw new BizException("Telegram 登录数据无效");
        }
        String authDate = params.get("auth_date");
        if (authDate != null) {
            try {
                long seconds = System.currentTimeMillis() / 1000L - Long.parseLong(authDate);
                if (seconds < 0 || seconds > TG_AUTH_MAX_AGE_SECONDS) {
                    throw new BizException("登录已过期，请重新打开");
                }
            } catch (NumberFormatException e) {
                throw new BizException("Telegram 登录数据无效");
            }
        }
        StringBuilder check = new StringBuilder();
        for (Map.Entry<String, String> e : params.entrySet()) {
            if (check.length() > 0) {
                check.append('\n');
            }
            check.append(e.getKey()).append('=').append(e.getValue());
        }
        byte[] secret = hmacSha256("WebAppData".getBytes(StandardCharsets.UTF_8),
                botToken.getBytes(StandardCharsets.UTF_8));
        String computed = toHex(hmacSha256(secret, check.toString().getBytes(StandardCharsets.UTF_8)));
        if (!MessageDigest.isEqual(computed.getBytes(StandardCharsets.UTF_8),
                hash.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8))) {
            throw new BizException("Telegram 登录校验失败");
        }
        String userJson = params.get("user");
        if (!StringUtils.hasText(userJson)) {
            throw new BizException("Telegram 登录数据无效");
        }
        try {
            JsonNode node = OBJECT_MAPPER.readTree(userJson);
            if (!node.hasNonNull("id")) {
                throw new BizException("Telegram 登录数据无效");
            }
            return new TgUser(
                    node.get("id").asLong(),
                    textOrEmpty(node, "first_name"),
                    textOrEmpty(node, "last_name"),
                    textOrEmpty(node, "photo_url"));
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException("Telegram 登录数据无效");
        }
    }

    private static String textOrEmpty(JsonNode node, String field) {
        JsonNode v = node.get(field);
        return v != null && v.isTextual() ? v.asText() : "";
    }

    private static byte[] hmacSha256(byte[] key, byte[] data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(data);
        } catch (Exception e) {
            throw new BizException("Telegram 登录校验失败");
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }

    private LoginVo buildLogin(User user) {
        String token = jwtUtil.create(user.getId(), JwtUtil.ROLE_USER, cmsProps.getJwt().getUserTtlHours());
        tokenStore.saveUser(user.getId(), token);
        LoginVo vo = new LoginVo();
        vo.setToken(token);
        vo.setUser(toVo(user));
        return vo;
    }

    private UserVo toVo(User user) {
        UserVo vo = new UserVo();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setStatus(user.getStatus());
        return vo;
    }
}
