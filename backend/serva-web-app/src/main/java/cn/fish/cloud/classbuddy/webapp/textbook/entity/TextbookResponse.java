package cn.fish.cloud.classbuddy.webapp.textbook.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 课本响应。
 */
@Getter
@Setter
public class TextbookResponse {

    /** 课本 id */
    private Long id;

    /** 课本名称 */
    private String name;

    /** 年级：1~6 */
    private Integer grade;

    /** 册次：1 上册，2 下册 */
    private Integer semester;

    /** 单元数 */
    private Integer unitCount;

    /** 课文数 */
    private Integer lessonCount;
}
