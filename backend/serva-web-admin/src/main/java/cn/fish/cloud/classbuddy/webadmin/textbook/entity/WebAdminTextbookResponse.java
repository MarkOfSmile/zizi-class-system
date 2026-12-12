package cn.fish.cloud.classbuddy.webadmin.textbook.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 管理端课本响应。
 */
@Getter
@Setter
public class WebAdminTextbookResponse {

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
