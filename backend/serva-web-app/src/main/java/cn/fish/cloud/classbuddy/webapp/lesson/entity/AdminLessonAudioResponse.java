package cn.fish.cloud.classbuddy.webapp.lesson.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 管理端示范音频上传响应：课文详情扁平字段 + 兜底估算句数。
 */
@Getter
@Setter
public class AdminLessonAudioResponse extends AdminLessonResponse {

    /** 使用字符占比兜底估算的句子数；0 表示全部由停顿定位 */
    private Integer estimatedCount;
}
