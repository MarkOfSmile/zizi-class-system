package cn.fish.cloud.classbuddy.core.lesson.content.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 教材板块音频元数据。
 */
@Getter
@Setter
public class LessonAudioDTO {

    /** 音频文件 id */
    private String fileId;

    /** 音频原始文件名 */
    private String fileName;

    /** 音频 Content-Type */
    private String contentType;

    /** 音频大小（字节） */
    private Long size;

    /** 音频时长（毫秒） */
    private Integer durationMs;
}
