package cn.fish.cloud.classbuddy.core.summary.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * 周汇总时钟：统一使用 Asia/Shanghai 业务时区，便于测试注入固定时钟。
 */
@Configuration
public class WeeklySummaryClockConfiguration {

    /** 业务时区 */
    public static final ZoneId SUMMARY_ZONE = ZoneId.of("Asia/Shanghai");

    /**
     * 业务时钟。
     *
     * @return 上海时区系统时钟
     */
    @Bean
    public Clock summaryClock() {
        return Clock.system(SUMMARY_ZONE);
    }
}
