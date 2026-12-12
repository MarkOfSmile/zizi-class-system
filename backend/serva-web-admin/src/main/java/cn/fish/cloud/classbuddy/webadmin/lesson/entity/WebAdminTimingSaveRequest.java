package cn.fish.cloud.classbuddy.webadmin.lesson.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 示范音频时间轴保存请求。
 */
@Getter
@Setter
public class WebAdminTimingSaveRequest {

    /** 全部句子的时间轴 */
    private List<WebAdminTimingItemRequest> timings;
}
