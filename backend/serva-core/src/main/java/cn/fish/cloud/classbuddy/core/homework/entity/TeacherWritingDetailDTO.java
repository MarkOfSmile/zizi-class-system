package cn.fish.cloud.classbuddy.core.homework.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 老师直接批改书写的详情业务对象。
 */
@Getter
@Setter
public class TeacherWritingDetailDTO extends PendingWritingDTO {

    /** 书写任务与照片 */
    private HomeworkWritingDTO writing;
}
