package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 书写照片上传登记请求。
 */
@Getter
@Setter
public class WritingPhotoUploadRequest {

    /** 原始文件名 */
    private String fileName;

    /** 原始 Content-Type */
    private String contentType;

    /** 文件大小（字节） */
    private Long size;
}
