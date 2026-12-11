package cn.fish.cloud.classbuddy.core.homework.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 书写任务业务对象。
 */
@Getter
@Setter
public class HomeworkWritingDTO {

    /** 状态：0 未提交，1 待批改，2 已通过，3 未通过 */
    private Integer status;

    /** 提交时间 */
    private LocalDateTime submittedAt;

    /** 批改时间 */
    private LocalDateTime gradedAt;

    /** 照片列表 */
    private List<WritingPhotoDTO> photos = new ArrayList<>();
}
