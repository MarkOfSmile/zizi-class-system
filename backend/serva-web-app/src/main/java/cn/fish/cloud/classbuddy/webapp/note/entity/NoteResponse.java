package cn.fish.cloud.classbuddy.webapp.note.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 笔记响应。
 */
@Getter
@Setter
public class NoteResponse {

    /** 笔记 id */
    private Long id;

    /** 标题 */
    private String title;

    /** 正文 */
    private String content;

    /** 附件文件 id */
    private String attachmentId;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
