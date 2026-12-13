package cn.fish.cloud.classbuddy.webapp.assignment.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 其它作业附件上传登记请求。
 */
@Getter
@Setter
public class OtherUploadRequest {

    /** 原始文件名 */
    private String fileName;

    /** 原始 Content-Type（image/jpeg、image/png、image/webp） */
    private String contentType;

    /** 文件大小（字节，1~20MB） */
    private Long size;
}
