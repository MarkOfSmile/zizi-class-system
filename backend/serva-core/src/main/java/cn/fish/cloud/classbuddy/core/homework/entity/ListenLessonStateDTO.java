package cn.fish.cloud.classbuddy.core.homework.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 单篇课文听力状态。
 */
@Getter
@Setter
public class ListenLessonStateDTO {

    /** 快照 id */
    private Long lessonSnapshotId;

    /** 课文标题 */
    private String title;

    /** 已听位置（毫秒） */
    private int listenedMs;

    /** 是否听完 */
    private boolean completed;
}
