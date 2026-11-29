package com.cms.video.modules.user.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TelegramLoginReq {

    /** Telegram WebApp 传来的原始 initData 字符串（不要放进 URL 参数里） */
    @NotBlank(message = "缺少 Telegram 登录数据")
    @JsonAlias({"init_data", "initdata"})
    private String initData;
}
