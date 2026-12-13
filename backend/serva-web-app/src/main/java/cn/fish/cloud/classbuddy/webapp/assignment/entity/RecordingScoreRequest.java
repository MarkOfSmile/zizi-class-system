package cn.fish.cloud.classbuddy.webapp.assignment.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 老师修改读/背录音总分请求。
 */
@Getter
@Setter
public class RecordingScoreRequest {

    /** 新总分，0~100 */
    private Integer score;
}
