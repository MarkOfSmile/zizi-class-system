package cn.fish.cloud.classbuddy.file.operate.config;

import cn.fish.cloud.classbuddy.file.operate.ServaFile;
import cn.fish.cloud.classbuddy.file.operate.impl.ServaCosFile;
import cn.fish.cloud.classbuddy.file.operate.impl.ServaDefaultFile;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * serva-starter-file 自动装配：按 {@code serva.file.type} 装配文件操作实现。
 */
@AutoConfiguration
@EnableConfigurationProperties(ServaFileConfig.class)
public class ServaFileAutoConfiguration {

    /**
     * 本地磁盘实现；仅 {@code serva.file.type=defaultFile} 时装配，供自动化测试使用。
     *
     * @param config 文件配置
     * @return 文件操作实现
     */
    @Bean("servaDefaultFile")
    @ConditionalOnMissingBean(ServaFile.class)
    @ConditionalOnProperty(name = "serva.file.type", havingValue = "defaultFile")
    public ServaFile servaDefaultFile(ServaFileConfig config) {
        return new ServaDefaultFile(config);
    }

    /**
     * 腾讯云 COS 实现；默认装配，{@code serva.file.type=defaultFile} 时让位给本地磁盘。
     *
     * @param config 文件配置
     * @return 文件操作实现
     */
    @Bean("servaCosFile")
    @ConditionalOnMissingBean(ServaFile.class)
    @ConditionalOnProperty(name = "serva.file.type", havingValue = "cos", matchIfMissing = true)
    public ServaFile servaCosFile(ServaFileConfig config) {
        return new ServaCosFile(config);
    }
}
