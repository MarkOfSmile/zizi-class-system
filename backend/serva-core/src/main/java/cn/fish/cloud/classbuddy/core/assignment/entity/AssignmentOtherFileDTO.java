package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 其它作业附件：文件元数据与签名直链。
 */
@Getter
@Setter
public class AssignmentOtherFileDTO {

    /** 附件记录 id */
    private Long id;

    /** 文件 id */
    private String fileId;

    /** 原始文件名 */
    private String fileName;

    /** Content-Type */
    private String contentType;

    /** 文件大小（字节） */
    private long size;

    /** 排序（从 1 开始） */
    private int sort;

    /** 签名直链 */
    private String url;
}
