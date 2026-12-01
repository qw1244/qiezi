package com.cms.video.modules.video.service;

/**
 * 上传后自动转码：把 R2 里的 TS / 非 faststart 视频转成 faststart MP4，
 * 回传到同一个 key，播放链接不变。已是 faststart MP4 的不动。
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
