package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 书写照片响应。
 */
@Getter
@Setter
public class WritingPhotoResponse {

    /** 照片 id */
    private Long id;

    /** 原始文件名 */
    private String fileName;

    /** Content-Type */
    private String contentType;

    /** 文件大小 */
    private Long size;

    /** 顺序 */
    private Integer sort;
}
