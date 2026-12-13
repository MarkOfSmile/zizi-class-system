package cn.fish.cloud.classbuddy.core.speech.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 端侧评测凭证业务对象。
 *
 * <p>tencent 模式下发 STS 临时凭证与评测参数，供本地开发、联调与生产使用；
 * mock 模式只下发评测参数，仅供自动化测试。临时凭证只在手机上用于与腾讯建立评测连接，不落库。</p>
 */
@Getter
@Setter
public class SpeechCredentialDTO {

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
