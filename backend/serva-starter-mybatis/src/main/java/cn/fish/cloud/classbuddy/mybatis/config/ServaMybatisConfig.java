package cn.fish.cloud.classbuddy.mybatis.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "mybatis-plus.global-config.db-config")
public class ServaMybatisConfig {

    private String dbType;
}
