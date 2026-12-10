package cn.fish.cloud.classbuddy.core.lesson.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 管理端课文详情业务对象：课文详情字段 + 示范音频元数据。
 */
@Getter
@Setter
public class AdminLessonDTO extends LessonDetailDTO {

    /** 示范音频原始文件名 */
    private String audioFileName;

    /** 示范音频大小（字节） */
    private Long audioSize;

    /** 示范音频 Content-Type */
    private String audioContentType;

    /** 示范音频上传时间 */
    private LocalDateTime audioUploadedAt;
}
