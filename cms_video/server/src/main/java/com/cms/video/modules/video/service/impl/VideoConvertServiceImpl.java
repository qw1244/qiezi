package com.cms.video.modules.video.service.impl;

import com.cms.video.config.CmsProps;
import com.cms.video.modules.cos.service.CosService;
import com.cms.video.modules.video.service.VideoConvertService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class VideoConvertServiceImpl implements VideoConvertService {

    private final CosService cosService;
    private final CmsProps cmsProps;

    /** 每次只读文件头这么多字节做格式判断（moov 盒子一般在前 1MB 内）。 */
    private static final int PROBE_BYTES = 1024 * 1024;

    /** 单个文件转码最长等待时间。 */
    private static final long FFMPEG_TIMEOUT_MINUTES = 15;

    @Override
    public boolean convertIfNeeded(String cosKey) {
        if (!StringUtils.hasText(cosKey)) {
            return false;
        }
        if (!cmsProps.getVideo().isAutoConvert()) {
            return false;
        }
        if (!cosService.ready()) {
            log.warn("[auto-convert] R2 未配置，跳过 {}", cosKey);
            return false;
        }
        Path src = null;
        Path dst = null;
        try {
            src = Files.createTempFile("qiezi-src-", ".bin");
            dst = Files.createTempFile("qiezi-fixed-", ".mp4");
            cosService.downloadObject(cosKey, src);
            String reason = needFixReason(src);
            if (reason == null) {
                log.info("[auto-convert] {} 已是 faststart MP4，跳过", cosKey);
                return false;
            }
            log.info("[auto-convert] {} 需要转：{}，开始转码", cosKey, reason);
            runFfmpeg(src, dst);
            if (needFixReason(dst) != null) {
                log.warn("[auto-convert] {} 转完校验仍不是 faststart，保留原文件", cosKey);
                return false;
            }
            cosService.uploadObject(cosKey, dst, "video/mp4");
            log.info("[auto-convert] {} 完成并回传：{} -> {} bytes", cosKey,
                    Files.size(src), Files.size(dst));
            return true;
        } catch (Exception e) {
            log.warn("[auto-convert] {} 转码失败，保留原文件：{}", cosKey, e.getMessage());
            return false;
        } finally {
            deleteQuietly(src);
            deleteQuietly(dst);
        }
    }

    /**
     * 判断文件是否需要转码。
     *
     * @return null=已是 faststart MP4，不用转；非 null=需要转的原因
     */
    private String needFixReason(Path path) throws IOException {
        byte[] head;
        try (InputStream in = Files.newInputStream(path)) {
            head = in.readNBytes(PROBE_BYTES);
        }
        if (head.length < 8) {
            return "文件过小或为空";
        }
        // MPEG-TS：0x47 同步字节每 188 字节出现
        if (head[0] == 0x47 && head.length > 188 && head[188] == 0x47) {
            return "MPEG-TS";
        }
        if (!containsFtyp(head)) {
            return "未知格式(无 ftyp)";
        }
        // 是 MP4：按顶层盒子顺序找 moov；moov 在 mdat 之前才是 faststart
        ByteBuffer buf = ByteBuffer.wrap(head).order(ByteOrder.BIG_ENDIAN);
        int off = 0;
        while (off + 8 <= head.length) {
            long size = buf.getInt(off) & 0xffffffffL;
            String type = new String(head, off + 4, 4, java.nio.charset.StandardCharsets.ISO_8859_1);
            if ("moov".equals(type)) {
                return null;
            }
            if ("mdat".equals(type)) {
                return "MP4 但 moov 在 mdat 之后(非 faststart)";
            }
            if (size < 8) {
                break;
            }
            off += (int) Math.min(size, Integer.MAX_VALUE);
        }
        return "MP4 但未在头部找到 moov";
    }

    private boolean containsFtyp(byte[] head) {
        int end = Math.min(64, head.length - 4);
        for (int i = 0; i < end; i++) {
            if (head[i] == 'f' && head[i + 1] == 't' && head[i + 2] == 'y' && head[i + 3] == 'p') {
                return true;
            }
        }
        return false;
    }

    private void runFfmpeg(Path src, Path dst) throws IOException, InterruptedException {
        String ffmpeg = cmsProps.getVideo().getFfmpegPath();
        Path errFile = Files.createTempFile("qiezi-ffmpeg-", ".log");
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    ffmpeg, "-y", "-v", "error",
                    "-i", src.toString(),
                    "-c", "copy",
                    "-movflags", "+faststart",
                    dst.toString());
            pb.redirectError(errFile.toFile());
            Process p = pb.start();
            boolean finished = p.waitFor(FFMPEG_TIMEOUT_MINUTES, TimeUnit.MINUTES);
            if (!finished) {
                p.destroyForcibly();
                throw new IOException("ffmpeg 超时（>" + FFMPEG_TIMEOUT_MINUTES + " 分钟）");
            }
            if (p.exitValue() != 0 || !Files.exists(dst) || Files.size(dst) == 0) {
                String err = Files.exists(errFile) ? Files.readString(errFile).trim() : "";
                throw new IOException("ffmpeg 失败：" + err);
            }
        } finally {
            deleteQuietly(errFile);
        }
    }

    private void deleteQuietly(Path p) {
        if (p == null) {
            return;
        }
        try {
            Files.deleteIfExists(p);
        } catch (Exception ignored) {
        }
    }
}
