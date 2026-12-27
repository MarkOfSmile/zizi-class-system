package cn.fish.cloud.classbuddy.webadmin.clazz.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 管理端班级导入课本请求。
 */
@Getter
@Setter
public class WebAdminClassTextbookImportRequest {

    /** 选择的课本 id 列表 */
    private List<Long> textbookIds;
}
