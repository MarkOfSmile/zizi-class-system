package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 老师直接批改书写的详情响应。
 */
@Getter
@Setter
public class TeacherWritingDetailResponse extends PendingWritingResponse {

    /** 书写任务与照片 */
    private HomeworkWritingResponse writing;
}
