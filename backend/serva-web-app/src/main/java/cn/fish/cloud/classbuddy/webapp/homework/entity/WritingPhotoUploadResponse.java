package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 书写照片上传登记响应。
 */
@Getter
@Setter
public class WritingPhotoUploadResponse {

    /** 上传登记凭证，登记时提交 */
    private String uploadToken;

    /** 预签名上传地址 */
    private String url;

    /** 直传方法，固定为 PUT */
    private String method;

    /** 凭证与地址的过期时间（epoch 毫秒） */
    private Long expiresAt;
}
