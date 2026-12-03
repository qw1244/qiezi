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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class VideoConvertServiceImpl implements VideoConvertService {

    private final CosService cosService;
    private final CmsProps cmsProps;

    /** 每次只读文件头这么多字节做格式判断（moov 盒子一般在前 1MB 内）。 */
    private static final int PROBE_BYTES = 1024 * 1024;

    /** 流复制（只修容器）单次最长等待时间。 */
    private static final long FFMPEG_TIMEOUT_MINUTES = 15;

    // ---- v2：超过 512MB 的大文件自动重编码压制 ----
    /** 超过这个大小才重编码（512MB；Cloudflare 免费版缓存上限，超了拖进度条失灵）。 */
    private static final long BIG_FILE_BYTES = 512L * 1024 * 1024;
    /** 重编码目标总大小（留余量，480MB）。 */
    private static final long TARGET_BYTES = 480L * 1024 * 1024;
    /** 音频码率 AAC 128k。 */
    private static final int AUDIO_BITRATE_KBPS = 128;
    /** 视频码率下限：低于这个值画质太差，仍按此值压并记警告（文件可能仍超 512MB）。 */
    private static final int MIN_VIDEO_BITRATE_KBPS = 800;
    /** 视频码率上限：片子很短但文件很大时，按 480MB 算出的码率会虚高，封顶 6000 kbps。 */
    private static final int MAX_VIDEO_BITRATE_KBPS = 6000;
    /** 压制最高分辨率 720p（只缩小不放大）。 */
    private static final int MAX_HEIGHT = 720;
    /** 重编码超时上限（分钟）；按片长动态算，封顶 360 分钟。 */
    private static final long REENCODE_TIMEOUT_MAX_MINUTES = 360;
    /** ffprobe 探测超时（秒）。 */
    private static final long FFPROBE_TIMEOUT_SECONDS = 60;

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
            long srcSize = Files.size(src);
            if (srcSize > BIG_FILE_BYTES) {
                return reencodeIfBig(cosKey, src, dst, srcSize);
            }
            return faststartCopy(cosKey, src, dst);
        } catch (Exception e) {
            log.warn("[auto-convert] {} 转码失败，保留原文件：{}", cosKey, e.getMessage());
            return false;
        } finally {
            deleteQuietly(src);
            deleteQuietly(dst);
        }
    }

    /**
     * 普通 faststart 流复制流程（512MB 及以下的小文件，或大文件探测失败时的退路）。
     * TS / 非 faststart 的流复制成 faststart MP4；已是 faststart 的跳过。
     */
    private boolean faststartCopy(String cosKey, Path src, Path dst) throws IOException, InterruptedException {
        String reason = needFixReason(src);
        if (reason == null) {
            log.info("[auto-convert] {} 已是 faststart MP4，跳过", cosKey);
            return false;
        }
        log.info("[auto-convert] {} 需要转：{}，开始转码", cosKey, reason);
        runFfmpegCopy(src, dst);
        if (needFixReason(dst) != null) {
            log.warn("[auto-convert] {} 转完校验仍不是 faststart，保留原文件", cosKey);
            return false;
        }
        cosService.uploadObject(cosKey, dst, "video/mp4");
        log.info("[auto-convert] {} 完成并回传：{} -> {} bytes", cosKey,
                Files.size(src), Files.size(dst));
        return true;
    }

    /**
     * 超过 512MB 的大文件：重编码压制到 ~480MB（720p + 目标码率），回传同 key。
     * 探测失败时退回普通 faststart 流程；任何一步失败都保留原文件（外层 catch 兜底）。
     * 注意：不自动切分成多集，太长的片子压完可能仍超 512MB（只记警告）。
     */
    private boolean reencodeIfBig(String cosKey, Path src, Path dst, long srcSize) throws IOException, InterruptedException {
        Probe probe = probe(src);
        if (probe == null) {
            log.warn("[auto-convert] {} 超过 512MB（{} MB），但 ffprobe 探测失败，改走普通 faststart 流程",
                    cosKey, srcSize / 1024 / 1024);
            return faststartCopy(cosKey, src, dst);
        }
        long durationSec = (long) Math.ceil(probe.durationSec);
        long targetBits = TARGET_BYTES * 8L;
        long audioBits = (long) AUDIO_BITRATE_KBPS * 1000 * durationSec;
        long computedKbps = (targetBits - audioBits) / durationSec / 1000;
        long videoBitrateKbps = computedKbps;
        if (videoBitrateKbps > MAX_VIDEO_BITRATE_KBPS) {
            videoBitrateKbps = MAX_VIDEO_BITRATE_KBPS;
        }
        if (videoBitrateKbps < MIN_VIDEO_BITRATE_KBPS) {
            videoBitrateKbps = MIN_VIDEO_BITRATE_KBPS;
            log.warn("[auto-convert] {} 超过 512MB（{} MB，时长 {}s）：按 480MB 算码率只有 {} kbps，改用 {} kbps 下限，压完可能仍超 512MB",
                    cosKey, srcSize / 1024 / 1024, durationSec, computedKbps, MIN_VIDEO_BITRATE_KBPS);
        }
        long timeoutMinutes = Math.min(REENCODE_TIMEOUT_MAX_MINUTES,
                Math.max(60, (long) Math.ceil(probe.durationSec / 60.0 * 3) + 30));
        log.info("[auto-convert] {} 超过 512MB（{} MB，时长 {}s，{}p），重编码压制：视频 {} kbps，最高 720p，超时 {} 分钟",
                cosKey, srcSize / 1024 / 1024, durationSec, probe.height, videoBitrateKbps, timeoutMinutes);
        runFfmpegReencode(src, dst, videoBitrateKbps, timeoutMinutes);
        if (needFixReason(dst) != null) {
            log.warn("[auto-convert] {} 压完校验仍不是 faststart，保留原文件", cosKey);
            return false;
        }
        long dstSize = Files.size(dst);
        if (dstSize >= srcSize) {
            log.warn("[auto-convert] {} 压完没有变小（{} -> {} bytes），保留原文件", cosKey, srcSize, dstSize);
            return false;
        }
        cosService.uploadObject(cosKey, dst, "video/mp4");
        if (dstSize > BIG_FILE_BYTES) {
            log.warn("[auto-convert] {} 压制完成并回传：{} -> {} bytes，但仍超 512MB（{} MB），拖进度条可能仍受影响",
                    cosKey, srcSize, dstSize, dstSize / 1024 / 1024);
        } else {
            log.info("[auto-convert] {} 压制完成并回传：{} -> {} bytes", cosKey, srcSize, dstSize);
        }
        return true;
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
            String type = new String(head, off + 4, 4, StandardCharsets.ISO_8859_1);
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

    /** ffprobe 探测片长（秒）和视频高度；失败返回 null。 */
    private Probe probe(Path src) {
        Path outFile = null;
        try {
            outFile = Files.createTempFile("qiezi-probe-", ".txt");
            List<String> cmd = new ArrayList<>();
            cmd.add(ffprobePath());
            cmd.add("-v");
            cmd.add("error");
            cmd.add("-select_streams");
            cmd.add("v:0");
            cmd.add("-show_entries");
            cmd.add("stream=height");
            cmd.add("-show_entries");
            cmd.add("format=duration");
            cmd.add("-of");
            cmd.add("default=noprint_wrappers=1:nokey=0");
            cmd.add(src.toString());
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectOutput(outFile.toFile());
            pb.redirectError(ProcessBuilder.Redirect.DISCARD);
            Process p = pb.start();
            boolean finished = p.waitFor(FFPROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                p.destroyForcibly();
                log.warn("[auto-convert] ffprobe 探测超时");
                return null;
            }
            if (p.exitValue() != 0 || !Files.exists(outFile)) {
                return null;
            }
            Double durationSec = null;
            Integer height = null;
            for (String line : Files.readAllLines(outFile)) {
                String[] kv = line.split("=", 2);
                if (kv.length != 2) {
                    continue;
                }
                String k = kv[0].trim();
                String v = kv[1].trim();
                if ("duration".equals(k)) {
                    try {
                        durationSec = Double.parseDouble(v);
                    } catch (NumberFormatException ignored) {
                    }
                } else if ("height".equals(k)) {
                    try {
                        height = Integer.parseInt(v);
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            if (durationSec == null || durationSec <= 0 || height == null || height <= 0) {
                return null;
            }
            return new Probe(durationSec, height);
        } catch (Exception e) {
            log.warn("[auto-convert] ffprobe 探测失败：{}", e.getMessage());
            return null;
        } finally {
            deleteQuietly(outFile);
        }
    }

    /** ffprobe 和 ffmpeg 在同一目录：从 ffmpeg 路径推导，默认走系统 PATH。 */
    private String ffprobePath() {
        String ffmpeg = cmsProps.getVideo().getFfmpegPath();
        if (!StringUtils.hasText(ffmpeg)) {
            return "ffprobe";
        }
        Path p = Path.of(ffmpeg.trim());
        Path fileName = p.getFileName();
        String probeName = (fileName != null && fileName.toString().endsWith(".exe")) ? "ffprobe.exe" : "ffprobe";
        Path parent = p.getParent();
        return parent == null ? probeName : parent.resolve(probeName).toString();
    }

    /** 流复制：只修容器（TS / 非 faststart → faststart MP4），不重编码。 */
    private void runFfmpegCopy(Path src, Path dst) throws IOException, InterruptedException {
        List<String> cmd = new ArrayList<>();
        cmd.add(cmsProps.getVideo().getFfmpegPath());
        cmd.add("-y");
        cmd.add("-v");
        cmd.add("error");
        cmd.add("-i");
        cmd.add(src.toString());
        cmd.add("-c");
        cmd.add("copy");
        cmd.add("-movflags");
        cmd.add("+faststart");
        cmd.add(dst.toString());
        runCommand(cmd, FFMPEG_TIMEOUT_MINUTES, TimeUnit.MINUTES, "ffmpeg 流复制");
        if (!Files.exists(dst) || Files.size(dst) == 0) {
            throw new IOException("ffmpeg 流复制：输出文件为空");
        }
    }

    /** 重编码压制：720p 上限 + 目标码率 + AAC 128k，输出 faststart MP4。 */
    private void runFfmpegReencode(Path src, Path dst, long videoBitrateKbps, long timeoutMinutes) throws IOException, InterruptedException {
        long maxrateKbps = videoBitrateKbps * 3 / 2;
        long bufsizeKbps = videoBitrateKbps * 2;
        List<String> cmd = new ArrayList<>();
        cmd.add(cmsProps.getVideo().getFfmpegPath());
        cmd.add("-y");
        cmd.add("-v");
        cmd.add("error");
        cmd.add("-i");
        cmd.add(src.toString());
        cmd.add("-map");
        cmd.add("0:v:0");
        cmd.add("-map");
        cmd.add("0:a:0?");
        cmd.add("-vf");
        cmd.add("scale=-2:min(ih," + MAX_HEIGHT + ")");
        cmd.add("-c:v");
        cmd.add("libx264");
        cmd.add("-preset");
        cmd.add("veryfast");
        cmd.add("-b:v");
        cmd.add(videoBitrateKbps + "k");
        cmd.add("-maxrate");
        cmd.add(maxrateKbps + "k");
        cmd.add("-bufsize");
        cmd.add(bufsizeKbps + "k");
        cmd.add("-c:a");
        cmd.add("aac");
        cmd.add("-b:a");
        cmd.add(AUDIO_BITRATE_KBPS + "k");
        cmd.add("-movflags");
        cmd.add("+faststart");
        cmd.add(dst.toString());
        runCommand(cmd, timeoutMinutes, TimeUnit.MINUTES, "ffmpeg 重编码压制");
        if (!Files.exists(dst) || Files.size(dst) == 0) {
            throw new IOException("ffmpeg 重编码压制：输出文件为空");
        }
    }

    /** 执行命令：超时杀掉、非零退出码抛异常（附 stderr 末尾 500 字）。 */
    private void runCommand(List<String> command, long timeout, TimeUnit unit, String what) throws IOException, InterruptedException {
        Path errFile = Files.createTempFile("qiezi-ffmpeg-", ".log");
        try {
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.redirectError(errFile.toFile());
            Process p = pb.start();
            boolean finished = p.waitFor(timeout, unit);
            if (!finished) {
                p.destroyForcibly();
                throw new IOException(what + " 超时（>" + timeout + " 分钟）");
            }
            if (p.exitValue() != 0) {
                String err = Files.exists(errFile) ? Files.readString(errFile).trim() : "";
                if (err.length() > 500) {
                    err = err.substring(err.length() - 500);
                }
                throw new IOException(what + " 失败：" + err);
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

    private static final class Probe {
        final double durationSec;
        final int height;

        Probe(double durationSec, int height) {
            this.durationSec = durationSec;
            this.height = height;
        }
    }
}
