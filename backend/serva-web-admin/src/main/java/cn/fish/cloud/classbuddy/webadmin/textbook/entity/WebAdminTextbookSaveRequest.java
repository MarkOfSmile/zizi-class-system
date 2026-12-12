package cn.fish.cloud.classbuddy.webadmin.textbook.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 管理端课本新建/修改请求。
 */
@Getter
@Setter
public class WebAdminTextbookSaveRequest {

    /** 年级：1~6 */
    private Integer grade;

    /** 册次：1 上册，2 下册 */
    private Integer semester;
}
