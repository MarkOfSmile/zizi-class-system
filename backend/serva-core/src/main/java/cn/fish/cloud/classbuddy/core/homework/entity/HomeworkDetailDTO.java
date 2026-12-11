package cn.fish.cloud.classbuddy.core.homework.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 学生作业详情业务对象。
 */
@Getter
@Setter
public class HomeworkDetailDTO {

    /** 作业 id */
    private Long id;

    /** 目标班级 id 列表 */
    private List<Long> classIds = new ArrayList<>();

    /** 目标班级名称列表 */
    private List<String> classNames = new ArrayList<>();

    /** 作业名称 */
    private String title;

    /** 截止时间 */
    private LocalDateTime dueAt;

    /** 发布时间 */
    private LocalDateTime publishedAt;

    /** 书写要求 */
    private String writingRequirement;

    /** 课文快照列表 */
    private List<HomeworkLessonDTO> lessons = new ArrayList<>();

    /** 听任务 */
    private HomeworkListenTaskDTO listen = new HomeworkListenTaskDTO();

    /** 读任务 */
    private HomeworkTaskDTO read = new HomeworkTaskDTO();

    /** 背任务 */
    private HomeworkTaskDTO recite = new HomeworkTaskDTO();

    /** 写任务 */
    private HomeworkWritingDTO writing = new HomeworkWritingDTO();
}
