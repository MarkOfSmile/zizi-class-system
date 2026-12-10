package cn.fish.cloud.classbuddy.core.textbook.entity;

import cn.fish.cloud.classbuddy.core.lesson.entity.LessonSummaryDTO;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 课本详情业务对象：课本字段 + 课文摘要列表。
 */
@Getter
@Setter
public class TextbookDetailDTO extends TextbookDTO {

    /** 课文摘要列表，按单元排序与录入顺序排列 */
    private List<LessonSummaryDTO> lessons = new ArrayList<>();
}
