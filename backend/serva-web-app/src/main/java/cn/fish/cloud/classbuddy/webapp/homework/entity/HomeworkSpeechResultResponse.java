package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 作业单句评测响应。
 */
@Getter
@Setter
public class HomeworkSpeechResultResponse {

    /** 本句结果 */
    private SentenceResultResponse sentence;

    /** 任务进度 */
    private HomeworkTaskResponse task;
}
