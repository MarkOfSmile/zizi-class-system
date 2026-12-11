package cn.fish.cloud.classbuddy.core.homework;

import cn.fish.cloud.classbuddy.core.homework.support.HomeworkTitleSupport;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 作业名称生成测试：按发布日期命名，同日重名追加序号。
 */
class HomeworkTitleSupportTest {

    private static final LocalDate DATE = LocalDate.of(2026, 11, 24);

    @Test
    void shouldUseDateAsBaseTitle() {
        assertEquals("11月24日作业", HomeworkTitleSupport.nextTitle(DATE, List.of()));
    }

    @Test
    void shouldAppendSequenceWhenTitleExists() {
        assertEquals("11月24日作业（2）",
                HomeworkTitleSupport.nextTitle(DATE, List.of("11月24日作业")));
        assertEquals("11月24日作业（3）",
                HomeworkTitleSupport.nextTitle(DATE, List.of("11月24日作业", "11月24日作业（2）")));
    }
}
