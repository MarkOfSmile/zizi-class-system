package cn.fish.cloud.classbuddy.webadmin.lesson.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 示范音频上传登记响应：凭证与预签名直传地址。
 */
@Getter
@Setter
public class WebAdminAudioUploadGrantResponse {

    /** 上传登记凭证，登记时提交 */
    private String uploadToken;

    /** 预签名上传地址：对象存储为绝对地址，本地磁盘为以 /api/v1/storage/ 开头的相对地址 */
    private String url;

    /** 直传方法，固定为 PUT */
    private String method;

    /** 凭证与地址的过期时间（epoch 毫秒） */
    private Long expiresAt;
}
