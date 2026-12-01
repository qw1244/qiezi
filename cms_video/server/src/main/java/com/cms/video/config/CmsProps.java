package com.cms.video.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "cms")
public class CmsProps {

    private Jwt jwt = new Jwt();
    private Upload upload = new Upload();
    private Telegram telegram = new Telegram();
    private Video video = new Video();

    @Data
    public static class Jwt {
        private String secret;
        private int userTtlHours = 168;
        private int adminTtlHours = 24;
    }

    @Data
    public static class Telegram {
        /** Telegram 机器人 Token：不要写进仓库，用服务器环境变量 TG_BOT_TOKEN 传入 */
        private String botToken;
    }

    @Data
    public static class Video {
        /** 上传后自动把 TS / 非 faststart 视频转成 faststart MP4（回传同 key）。 */
        private boolean autoConvert = true;
        /** ffmpeg 可执行文件路径，默认走系统 PATH。 */
        private String ffmpegPath = "ffmpeg";
    }

    @Data
    public static class Upload {
        private String queueKey = "cms:up:queue";
        private int workerThreads = 2;
    }
}
