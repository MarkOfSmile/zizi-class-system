package cn.fish.cloud.classbuddy.infrastructure.repository.assignment.mapper;

import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentRecordingEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 作业读/背录音结果 Mapper。
 */
@Mapper
public interface AssignmentRecordingMapper extends BaseMapper<AssignmentRecordingEntity> {

    /**
     * 统计某板块某学生某模式下当前总分不低于给定分数的录音数。
     *
     * <p>老师改分优先：存在 teacher_score 时按它比较，否则按 system_score 比较。</p>
     *
     * @param sectionId 作业板块快照 id
     * @param userId    学生用户 id
     * @param mode      模式：1 读，2 背
     * @param minScore  分数线（0~100）
     * @return 有效录音数
     */
    @Select("""
            SELECT COUNT(1)
            FROM cs_assignment_recording
            WHERE section_id = #{sectionId}
              AND user_id = #{userId}
              AND mode = #{mode}
              AND deleted = 0
              AND COALESCE(teacher_score, system_score) >= #{minScore}
            """)
    long countBySectionAndUserAndMinScore(@Param("sectionId") Long sectionId,
                                          @Param("userId") Long userId,
                                          @Param("mode") Integer mode,
                                          @Param("minScore") Integer minScore);
}
