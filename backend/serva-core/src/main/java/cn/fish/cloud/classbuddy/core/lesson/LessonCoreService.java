package cn.fish.cloud.classbuddy.core.lesson;

import cn.fish.cloud.classbuddy.core.lesson.entity.AdminLessonDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.LessonDetailDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.SaveLessonCommand;

/**
 * 课文核心服务：学生浏览与管理端维护共用。
 */
public interface LessonCoreService {

    /**
     * 查询学生侧课文详情与句子列表，不返回音频元数据。
     *
     * @param id 课文 id
     * @return 课文详情
     */
    LessonDetailDTO detailForStudent(Long id);

    /**
     * 查询管理端课文详情，含示范音频元数据。
     *
     * @param id 课文 id
     * @return 管理端课文详情
     */
    AdminLessonDTO detailForAdmin(Long id);

    /**
     * 新建课文与句子。
     *
     * @param textbookId 课本 id
     * @param command    课文内容
     * @return 新建后的管理端课文详情
     */
    AdminLessonDTO create(Long textbookId, SaveLessonCommand command);

    /**
     * 修改课文与句子；按句子 id 保留已有时间轴，新句按相邻边界估算。
     *
     * @param id      课文 id
     * @param command 课文内容
     * @return 修改后的管理端课文详情
     */
    AdminLessonDTO update(Long id, SaveLessonCommand command);

    /**
     * 删除课文与句子；朗读记录保留，示范音频文件尽力删除。
     *
     * @param id 课文 id
     */
    void remove(Long id);
}
