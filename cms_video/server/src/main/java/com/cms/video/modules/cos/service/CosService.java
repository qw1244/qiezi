package com.cms.video.modules.cos.service;

import com.cms.video.modules.cos.dto.CosCfgSaveReq;
import com.cms.video.modules.cos.entity.CosCfg;
import com.cms.video.modules.cos.vo.CosCredVo;
import com.cms.video.modules.cos.vo.CosObjVo;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public interface CosService {

    CosCfg getCfg();

    void saveCfg(CosCfgSaveReq req);

    CosCredVo createPutCred(Long seriesId, String fileName);

    CosCredVo createPutCred(String folder, String fileName, String contentType);

    List<CosCredVo> createPutCredBatch(Long seriesId, List<String> fileNames);

    List<CosObjVo> listObjects(String prefix, String marker, int limit);

    Map<String, Object> listPage(String prefix, String marker, int limit);

    void deleteObject(String key);

    /** 把 R2 对象下载到本地文件（不存在时抛异常）。 */
    void downloadObject(String key, Path target);

    /** 把本地文件上传到 R2（覆盖同 key）。 */
    void uploadObject(String key, Path source, String contentType);

    String buildPlayUrl(String cosKey);

    boolean ready();
}
