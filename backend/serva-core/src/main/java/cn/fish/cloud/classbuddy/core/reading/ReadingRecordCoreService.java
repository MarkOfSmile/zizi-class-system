package cn.fish.cloud.classbuddy.core.reading;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.core.reading.entity.CreateReadingRecordCommand;
import cn.fish.cloud.classbuddy.core.reading.entity.ReadingRecordAggregateDTO;
import cn.fish.cloud.classbuddy.core.reading.entity.ReadingRecordDetailDTO;
import cn.fish.cloud.classbuddy.core.reading.entity.ReadingRecordSummaryDTO;

import java.util.List;

/**
 * 朗读记录核心服务。
 */
public interface ReadingRecordCoreService {

    /**
     * 创建一次朗读记录：校验快照、计算整篇总分并落库。
     *
     * @param userId  用户 id
     * @param command 新建记录命令
     * @return 记录详情（含句子快照）
     */
    ReadingRecordDetailDTO create(Long userId, CreateReadingRecordCommand command);

    /**
     * 按课文聚合当前用户的朗读记录。
     *
     * @param userId 用户 id
     * @return 聚合列表，按最近练习时间倒序
     */
    List<ReadingRecordAggregateDTO> summary(Long userId);

    /**
     * 分页查询当前用户在某课文下的练习记录。
     *
     * @param userId   用户 id
     * @param lessonId 课文 id
     * @param pageNum  页码，从 1 开始
     * @param pageSize 每页记录数
     * @return 分页结果
     */
    PageData<ReadingRecordSummaryDTO> queryPage(Long userId, Long lessonId, long pageNum, long pageSize);

    /**
     * 查询当前用户的单次朗读记录详情。
     *
     * @param userId 用户 id
     * @param id     记录 id
     * @return 记录详情
     */
    ReadingRecordDetailDTO detail(Long userId, Long id);
}
