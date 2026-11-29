package com.cms.video.modules.user.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/auth")
public class TelegramAuthController {

    // 建议放入 application.yml / 环境变量，不要写死在代码里
    private static final String BOT_TOKEN = System.getenv().getOrDefault("TG_BOT_TOKEN", "9195399469:AAF3LUdIJWpE3OICK3NHAfGAuXXV7Lrsn08");
    private static final long MAX_AGE_SECONDS = 300; // initData 有效期 5 分钟

    public static class TelegramLoginRequest {
        private String initData;

        public String getInitData() {
            return initData;
        }

        public void setInitData(String initData) {
            this.initData = initData;
        }
    }

    @PostMapping("/telegram")
    public ResponseEntity<?> login(@RequestBody TelegramLoginRequest request) {
        String initData = request != null ? request.getInitData() : null;
        if (initData == null || initData.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Missing initData"));
        }

        Map<String, String> params = parseQueryString(initData);
        String hash = params.get("hash");
        String authDateStr = params.get("auth_date");
        if (hash == null || authDateStr == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid initData fields"));
        }

        long authDate;
        try {
            authDate = Long.parseLong(authDateStr);
        } catch (NumberFormatException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid auth_date"));
        }

        long now = Instant.now().getEpochSecond();
        if (authDate <= 0 || (now - authDate) > MAX_AGE_SECONDS) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Expired initData"));
        }

        List<String> pairs = new ArrayList<>();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (!"hash".equals(entry.getKey())) {
                pairs.add(entry.getKey() + "=" + entry.getValue());
            }
        }
        Collections.sort(pairs);
        String dataCheckString = String.join("\n", pairs);

        String computedHash = computeTelegramHash(BOT_TOKEN, dataCheckString);
        if (computedHash == null || !constantTimeEquals(computedHash.toLowerCase(Locale.ROOT), hash.toLowerCase(Locale.ROOT))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Signature verification failed"));
        }

        // TODO: 在这里解析 params.get("user") 中的 id/username，查询或创建数据库用户，并生成你网站原有的登录 token
        String userJson = params.getOrDefault("user", "{}");
        String siteToken = "tg_demo_token_" + authDate;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", siteToken);
        result.put("userRaw", userJson);
        return ResponseEntity.ok(result);
    }

    private Map<String, String> parseQueryString(String initData) {
        Map<String, String> map = new HashMap<>();
        for (String pair : initData.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String val = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                map.put(key, val);
            }
        }
        return map;
    }

    private String computeTelegramHash(String botToken, String dataCheckString) {
        try {
            byte[] secretKey = hmacSha256(botToken.getBytes(StandardCharsets.UTF_8), "WebAppData".getBytes(StandardCharsets.UTF_8));
            byte[] hashBytes = hmacSha256(secretKey, dataCheckString.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hashBytes.length * 2);
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private byte[] hmacSha256(byte[] key, byte[] data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return mac.doFinal(data);
    }

    private boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(
                a.getBytes(StandardCharsets.UTF_8),
                b.getBytes(StandardCharsets.UTF_8)
        );
    }
}