package cn.fish.cloud.classbuddy.file.operate.config;

import cn.fish.cloud.classbuddy.file.util.FilePathUtil;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 不输出 toString：其中的签名密钥与云密钥不能进日志。
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "serva.file")
public class ServaFileConfig {

    // 文件操作类；默认腾讯云 COS，本地磁盘仅自动化测试显式配置
    private String type = "cos";

    // 仅本地磁盘实现（自动化测试）使用，默认为系统临时路径
    private String resourcesPath = FilePathUtil.getTempPath();

    // 上传登记凭证与本地签名直链的签名密钥
    private String linkSecret;

    // 预签名上传地址与上传登记凭证有效期（秒）
    private long uploadLinkTtlSeconds = 900L;

    // 签名直链有效期（秒）
    private long downloadLinkTtlSeconds = 3600L;

    // 存量文件迁移接口开关
    private boolean migrationEnabled = false;

    // 腾讯云 COS 配置
    private Cos cos = new Cos();

    /**
     * 腾讯云 COS 子配置。
     */
    @Getter
    @Setter
    public static class Cos {

        // 存储桶名称，如 examplebucket-1250000000
        private String bucket;

        // 地域，如 ap-guangzhou
        private String region;

        // 子账号 SecretId
        private String secretId;

        // 子账号 SecretKey
        private String secretKey;
    }
}
