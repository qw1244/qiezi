package com.cms.video.modules.video.service;

/**
 * 上传后自动转码：把 R2 里的 TS / 非 faststart 视频转成 faststart MP4，
 * 回传到同一个 key，播放链接不变。已是 faststart MP4 的不动。
 * 超过 512MB 的大文件会重编码压制到 ~480MB（720p + 按片长算的目标码率）
 * 再回传；码率下限 800 kbps（太长的片子压完可能仍超 512MB，只记警告，
 * 不自动切分成多集）。
 * 任何一步失败都返回 false（保留原文件，视频照常能播，只是首播慢），
 * 绝不因为转码失败阻塞视频上架。
 */
public interface VideoConvertService {

    /**
     * @param cosKey R2 对象 key
     * @return true=本次转过并回传成功；false=不用转，或转失败（原文件保留）
     */
    boolean convertIfNeeded(String cosKey);
}
