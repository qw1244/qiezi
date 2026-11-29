package com.cms.video.modules.user.controller;

import com.cms.video.common.ApiRes;
import com.cms.video.modules.user.dto.TelegramLoginReq;
import com.cms.video.modules.user.service.UserService;
import com.cms.video.modules.user.vo.LoginVo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Telegram Mini App 登录：前端把 Telegram 的 initData 发过来，
 * 后端验签通过后直接签发站内 token（和 /api/user/login 返回的格式一样）。
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class TelegramAuthController {

    private final UserService userService;

    @PostMapping("/telegram")
    public ApiRes<LoginVo> telegram(@Valid @RequestBody TelegramLoginReq req) {
        return ApiRes.ok(userService.telegramLogin(req));
    }
}
