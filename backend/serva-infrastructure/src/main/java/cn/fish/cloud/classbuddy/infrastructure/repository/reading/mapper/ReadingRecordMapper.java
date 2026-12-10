package cn.fish.cloud.classbuddy.infrastructure.repository.reading.mapper;

import cn.fish.cloud.classbuddy.infrastructure.repository.reading.entity.ReadingRecordAggregateRow;
import cn.fish.cloud.classbuddy.infrastructure.repository.reading.entity.ReadingRecordEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 朗读练习记录表 Mapper。
 *
 * <p>聚合查询使用单表窗口函数，避免连表与 N+1；自定义 SQL 不受逻辑删除插件影响，
 * 因此显式带上 {@code deleted = 0}。</p>
 */
public interface ReadingRecordMapper extends BaseMapper<ReadingRecordEntity> {

    /**
     * 按课文聚合当前用户的练习记录：每组取最近一条，并带出练习次数。
     *
     * @param userId 用户 id
     * @return 聚合行，按最近练习时间倒序
     */
    @Select("""
            SELECT lesson_id, textbook_name, unit_name, lesson_title, total_score AS last_score,
                   practice_count, practiced_at AS last_practiced_at
            FROM (
                SELECT r.*, ROW_NUMBER() OVER (PARTITION BY lesson_id ORDER BY practiced_at DESC, id DESC) AS rn,
                       COUNT(*) OVER (PARTITION BY lesson_id) AS practice_count
                FROM cs_reading_record r
                WHERE r.user_id = #{userId} AND r.deleted = 0
            ) t
            WHERE rn = 1
            ORDER BY practiced_at DESC, id DESC
            """)
    List<ReadingRecordAggregateRow> aggregateByUser(@Param("userId") Long userId);
}
