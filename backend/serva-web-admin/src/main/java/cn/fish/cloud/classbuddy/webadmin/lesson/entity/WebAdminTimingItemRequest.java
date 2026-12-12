package cn.fish.cloud.classbuddy.webadmin.lesson.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 单句时间轴输入。
 */
@Getter
@Setter
public class WebAdminTimingItemRequest {

    /** 句子 id */
    private Long sentenceId;

    /** 起始毫秒 */
    private Integer startMs;

    /** 结束毫秒 */
    private Integer endMs;
}
