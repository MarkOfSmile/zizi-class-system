package cn.fish.cloud.classbuddy.webadmin.clazz.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 管理端班级已导入课本响应。
 */
@Getter
@Setter
public class WebAdminClassTextbookResponse {

    /** 课本 id */
    private Long id;

    /** 课本名称 */
    private String name;

    /** 年级：1~6 */
    private Integer grade;

    /** 册次：1 上册，2 下册 */
    private Integer semester;

    /** 单元数 */
    private int unitCount;

    /** 课文数 */
    private int lessonCount;

    /** 导入班级的时间 */
    private LocalDateTime importedAt;
}
