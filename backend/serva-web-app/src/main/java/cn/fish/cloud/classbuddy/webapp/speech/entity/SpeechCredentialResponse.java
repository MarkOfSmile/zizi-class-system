package cn.fish.cloud.classbuddy.webapp.speech.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 端侧评测凭证响应。
 */
@Getter
@Setter
public class SpeechCredentialResponse {

    /** 模式：mock / tencent */
    private String mode;

    /** 腾讯云口语评测 AppId；mock 模式为空 */
    private String appId;

    /** 临时 SecretId；mock 模式为空 */
    private String secretId;

    /** 临时 SecretKey；mock 模式为空 */
    private String secretKey;

    /** 临时 Token；mock 模式为空 */
    private String token;

    /** 凭证过期时间（ISO-8601 字符串）；mock 模式为空 */
    private String expiredAt;

    /** 评分苛刻系数 */
    private double scoreCoeff;

    /** 评测引擎类型 */
    private String engineType;

    /** 评测模式 */
    private int evalMode;
}
