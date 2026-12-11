package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 学生作业详情响应。
 */
@Getter
@Setter
public class HomeworkDetailResponse extends HomeworkEditResponse {

    /** 目标班级 id */
    private List<Long> classIds = new ArrayList<>();

    /** 目标班级名称 */
    private List<String> classNames = new ArrayList<>();

    /** 听任务 */
    private HomeworkListenTaskResponse listen = new HomeworkListenTaskResponse();

    /** 读任务 */
    private HomeworkTaskResponse read = new HomeworkTaskResponse();

    /** 背任务 */
    private HomeworkTaskResponse recite = new HomeworkTaskResponse();

    /** 写任务 */
    private HomeworkWritingResponse writing = new HomeworkWritingResponse();
}
