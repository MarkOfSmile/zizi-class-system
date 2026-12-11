package cn.fish.cloud.classbuddy.core.homework.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 作业单句评测响应业务对象。
 */
@Getter
@Setter
public class HomeworkSpeechResultDTO {

    /** 本句结果 */
    private SentenceResultDTO sentence;

    /** 任务进度 */
    private HomeworkTaskDTO task;
}
