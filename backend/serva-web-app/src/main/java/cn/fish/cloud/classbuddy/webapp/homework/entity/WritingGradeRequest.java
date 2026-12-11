package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 书写批改请求。
 */
@Getter
@Setter
public class WritingGradeRequest {

    /** 是否通过 */
    private Boolean passed;
}
