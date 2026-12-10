package cn.fish.cloud.classbuddy.core.textbook.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 课本业务对象。
 */
@Getter
@Setter
public class TextbookDTO {

    /** 课本 id */
    private Long id;

    /** 课本名称 */
    private String name;

    /** 年级：1~6 */
    private Integer grade;

    /** 册次：1 上册，2 下册 */
    private Integer semester;

    /** 单元数（未删除课文的 distinct 单元排序） */
    private Integer unitCount;

    /** 课文数（未删除课文数） */
    private Integer lessonCount;
}
