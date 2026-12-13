package cn.fish.cloud.classbuddy.core.assignment.support;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 班级作业名称生成：按发布日期命名，同老师同一天重名追加「（2）」「（3）」。
 */
public final class AssignmentTitleSupport {

    private AssignmentTitleSupport() {
    }

    /**
     * 生成作业名称。
     *
     * @param publishedDate  发布日期
     * @param existingTitles 同日已存在的作业名称
     * @return 作业名称
     */
    public static String nextTitle(LocalDate publishedDate, List<String> existingTitles) {
        String base = publishedDate.getMonthValue() + "月" + publishedDate.getDayOfMonth() + "日作业";
        Set<String> used = new HashSet<>(existingTitles == null ? List.of() : existingTitles);
        if (!used.contains(base)) {
            return base;
        }
        int index = 2;
        while (used.contains(base + "（" + index + "）")) {
            index++;
        }
        return base + "（" + index + "）";
    }
}
