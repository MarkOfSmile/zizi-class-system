package cn.fish.cloud.classbuddy.webapp.lesson.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 示范音频时间轴保存请求。
 */
@Getter
@Setter
public class TimingSaveRequest {

    /** 全部句子的时间轴 */
    private List<TimingItemRequest> timings;
}
