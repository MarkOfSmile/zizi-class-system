package cn.fish.cloud.classbuddy.core.summary;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;

/**
 * 周汇总定时任务：每日 00:00（Asia/Shanghai）按业务日期定稿或更新。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WeeklySummaryScheduler {

    private final WeeklySummaryGenerateCoreService weeklySummaryGenerateCoreService;

    private final Clock summaryClock;

    /**
     * 每日 00:00 执行：周一 isoDOW=1 定稿上一周；周三~周日更新上一自然周；周二跳过。
     */
    @Scheduled(cron = "0 0 0 * * *", zone = "Asia/Shanghai")
    public void runDaily() {
        LocalDate today = LocalDate.now(summaryClock);
        try {
            int count = weeklySummaryGenerateCoreService.runScheduled(today);
            log.info("周汇总定时任务完成，date={}, affected={}", today, count);
        }
        catch (RuntimeException e) {
            log.error("周汇总定时任务失败，date={}", today, e);
        }
    }
}
