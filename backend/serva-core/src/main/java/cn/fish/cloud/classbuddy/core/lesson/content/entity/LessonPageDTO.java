package cn.fish.cloud.classbuddy.core.lesson.content.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 教材课文页：页图与页内板块。
 */
@Getter
@Setter
public class LessonPageDTO {

    /** 课文页 id */
    private Long pageId;

    /** 书上页码 */
    private int pageNo;

    /** 页内排序（可空） */
    private Integer sourceIndex;

    /** 页图文件 id */
    private String imageFileId;

    /** 页图 Content-Type */
    private String imageContentType;

    /** 页图大小（字节） */
    private Long imageSize;

    /** 页图宽度（像素） */
    private Integer imageWidth;

    /** 页图高度（像素） */
    private Integer imageHeight;

    /** 页内板块列表（按板块顺序） */
    private List<LessonSectionDTO> sections;
}
