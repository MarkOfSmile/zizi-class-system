package cn.fish.cloud.classbuddy.webapp.textbook.entity;

import cn.fish.cloud.classbuddy.webapp.lesson.entity.LessonSummaryResponse;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 课本详情响应：课本字段 + 课文摘要列表。
 */
@Getter
@Setter
public class TextbookDetailResponse extends TextbookResponse {

    /** 课文摘要列表 */
    private List<LessonSummaryResponse> lessons = new ArrayList<>();
}
