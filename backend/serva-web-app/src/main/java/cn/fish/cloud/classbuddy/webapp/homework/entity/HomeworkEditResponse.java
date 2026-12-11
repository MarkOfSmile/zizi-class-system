package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 老师作业编辑详情响应。
 */
@Getter
@Setter
public class HomeworkEditResponse {

    /** 作业 id */
    private Long id;

    /** 作业名称 */
    private String title;

    /** 书写要求 */
    private String writingRequirement;

    /** 截止时间 */
    private LocalDateTime dueAt;

    /** 发布时间 */
    private LocalDateTime publishedAt;

    /** 课文版本 */
    private Integer lessonVersion;

    /** 目标班级 */
    private List<ClassBriefResponse> classes = new ArrayList<>();

    /** 课文快照 */
    private List<HomeworkLessonResponse> lessons = new ArrayList<>();
}
