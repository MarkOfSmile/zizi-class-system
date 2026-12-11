package cn.fish.cloud.classbuddy.core.summary.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 周汇总配置。
 */
@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "serva.weekly-summary")
public class WeeklySummaryProperties {

    /** 是否开启测试专用触发接口，默认关闭 */
    private boolean testTriggerEnabled = false;
}
