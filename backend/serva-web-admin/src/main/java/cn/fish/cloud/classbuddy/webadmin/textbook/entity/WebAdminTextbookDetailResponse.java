package cn.fish.cloud.classbuddy.webadmin.textbook.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 管理端课本详情响应：课本字段 + 课文摘要列表。
 */
@Getter
@Setter
public class WebAdminTextbookDetailResponse extends WebAdminTextbookResponse {

    /** 课文摘要列表 */
    private List<WebAdminLessonSummaryResponse> lessons = new ArrayList<>();
}
