package cn.fish.cloud.classbuddy.webadmin.lesson.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 申请示范音频上传登记的请求。
 */
@Getter
@Setter
public class WebAdminAudioUploadRequest {

    /** 原始文件名，扩展名决定是否受支持 */
    private String fileName;

    /** 文件 Content-Type */
    private String contentType;

    /** 文件大小（字节），可为空，为空按 0 处理 */
    private Long size;
}
