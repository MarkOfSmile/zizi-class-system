package cn.fish.cloud.classbuddy.webadmin.lesson.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 管理端课文详情响应：课文与句子 + 示范音频元数据。
 */
@Getter
@Setter
public class WebAdminLessonDetailResponse extends WebAdminLessonResponse {

    /** 示范音频原始文件名 */
    private String audioFileName;

    /** 示范音频大小（字节） */
    private Long audioSize;

    /** 示范音频 Content-Type */
    private String audioContentType;

    /** 示范音频上传时间 */
    private LocalDateTime audioUploadedAt;
}
