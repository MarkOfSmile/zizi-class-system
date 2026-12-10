package cn.fish.cloud.classbuddy.core.note.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 笔记业务对象。
 */
@Getter
@Setter
public class NoteDTO {

    /** 笔记 id */
    private Long id;

    /** 所属用户 id */
    private Long userId;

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
