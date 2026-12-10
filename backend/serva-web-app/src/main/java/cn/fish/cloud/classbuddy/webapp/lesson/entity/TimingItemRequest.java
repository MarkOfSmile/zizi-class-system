package cn.fish.cloud.classbuddy.webapp.lesson.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 单句时间轴请求项。
 */
@Getter
@Setter
public class TimingItemRequest {

    /** 句子 id */
    private Long sentenceId;

    /** 起始毫秒 */
    private Integer startMs;

    /** 结束毫秒 */
    private Integer endMs;
}
