package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 听力进度上报请求。
 */
@Getter
@Setter
public class ListenProgressRequest {

    /** 课文快照 id */
    private Long lessonSnapshotId;

    /** 当前播放位置（毫秒） */
    private Integer positionMs;
}
