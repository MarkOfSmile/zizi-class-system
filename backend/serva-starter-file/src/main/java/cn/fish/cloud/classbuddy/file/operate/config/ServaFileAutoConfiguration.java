package cn.fish.cloud.classbuddy.file.operate.config;

import cn.fish.cloud.classbuddy.file.operate.ServaFile;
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
     * 默认本地文件存储实现。
     *
     * @param config 文件配置
     * @return 文件操作实现
     */
    @Bean("servaDefaultFile")
    @ConditionalOnMissingBean(ServaFile.class)
    @ConditionalOnProperty(name = "serva.file.type", havingValue = "defaultFile", matchIfMissing = true)
    public ServaFile servaDefaultFile(ServaFileConfig config) {
        return new ServaDefaultFile(config);
    }
}
