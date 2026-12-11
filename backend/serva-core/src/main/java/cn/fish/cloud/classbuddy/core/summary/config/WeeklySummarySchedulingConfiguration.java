package cn.fish.cloud.classbuddy.core.summary.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 开启定时任务（周汇总）。
 */
@Configuration
@EnableScheduling
public class WeeklySummarySchedulingConfiguration {
}
