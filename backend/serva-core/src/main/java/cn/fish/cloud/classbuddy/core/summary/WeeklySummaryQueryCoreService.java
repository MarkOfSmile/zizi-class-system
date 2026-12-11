package cn.fish.cloud.classbuddy.core.summary;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryStudentDetailDTO;
import cn.fish.cloud.classbuddy.core.summary.entity.WeeklySummaryDTO;

/**
 * 周汇总查询核心服务。
 */
public interface WeeklySummaryQueryCoreService {

    /**
     * 老师历史周汇总分页。
     *
     * @param teacherId 老师用户 id
     * @param classId   班级 id
     * @param pageNum   页码
     * @param pageSize  每页条数
     * @return 汇总分页
     */
    PageData<WeeklySummaryDTO> listForTeacher(Long teacherId, Long classId, long pageNum, long pageSize);

    /**
     * 周汇总详情（含学生行）。
     *
     * @param teacherId 老师用户 id
     * @param summaryId 汇总 id
     * @return 汇总详情
     */
    WeeklySummaryDTO detailForTeacher(Long teacherId, Long summaryId);

    /**
     * 周汇总学生详情；听/读/背取定稿快照，写任务实时查询。
     *
     * @param teacherId 老师用户 id
     * @param summaryId 汇总 id
     * @param memberId  成员 id
     * @return 学生详情
     */
    SummaryStudentDetailDTO studentDetailForTeacher(Long teacherId, Long summaryId, Long memberId);
}
