package cn.fish.cloud.classbuddy.webapp.note.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 笔记新增/更新请求。
 */
@Getter
@Setter
public class NoteSaveRequest {

    /** 标题 */
    private String title;

    /** 正文 */
    private String content;

    /** 附件文件 id */
    private String attachmentId;
}
