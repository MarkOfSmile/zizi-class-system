package cn.fish.cloud.classbuddy.webadmin.lesson.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 管理端示范音频上传响应：课文详情 + 兜底估算句数。
 */
@Getter
@Setter
public class WebAdminLessonAudioResponse extends WebAdminLessonDetailResponse {

    /** 使用字符占比兜底估算的句子数；0 表示全部由停顿定位 */
    private Integer estimatedCount;
}
