package cn.fish.cloud.classbuddy.core.homework;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkEditDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkFileStreamDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkWritingDTO;
import cn.fish.cloud.classbuddy.core.homework.entity.PublishHomeworkCommand;
import cn.fish.cloud.classbuddy.core.homework.entity.UpdateHomeworkCommand;

/**
 * 老师作业核心服务：发布、修改、编辑详情与书写批改。
 */
public interface TeacherHomeworkCoreService {

    /**
     * 发布作业：冻结课文快照并复制音频副本。
     *
     * @param teacherId 老师用户 id
     * @param command   发布命令
     * @return 发布后的作业编辑详情
     */
    HomeworkEditDTO publish(Long teacherId, PublishHomeworkCommand command);

    /**
     * 修改作业书写要求/截止时间/课文；目标班级不可更换。
     *
     * @param teacherId  老师用户 id
     * @param homeworkId 作业 id
     * @param command    修改命令
     * @return 修改后的作业编辑详情
     */
    HomeworkEditDTO update(Long teacherId, Long homeworkId, UpdateHomeworkCommand command);

    /**
     * 老师作业编辑详情。
     *
     * @param teacherId  老师用户 id
     * @param homeworkId 作业 id
     * @return 作业编辑详情
     */
    HomeworkEditDTO detailForTeacher(Long teacherId, Long homeworkId);

    /**
     * 班级已发布作业分页，供老师进入修改。
     *
     * @param teacherId 老师用户 id
     * @param classId   班级 id
     * @param pageNum   页码
     * @param pageSize  每页条数
     * @return 作业编辑详情分页
     */
    PageData<HomeworkEditDTO> listForClass(Long teacherId, Long classId, long pageNum, long pageSize);

    /**
     * 批改学生书写：通过/不通过，可反复修改。
     *
     * @param teacherId  老师用户 id
     * @param homeworkId 作业 id
     * @param memberId   学生成员 id
     * @param passed     是否通过
     * @return 批改后的书写任务
     */
    HomeworkWritingDTO gradeWriting(Long teacherId, Long homeworkId, Long memberId, Boolean passed);

    /**
     * 老师查看学生书写照片流。
     *
     * @param teacherId  老师用户 id
     * @param homeworkId 作业 id
     * @param memberId   学生成员 id
     * @param photoId    照片 id
     * @return 照片流
     */
    HomeworkFileStreamDTO openWritingPhoto(Long teacherId, Long homeworkId, Long memberId, Long photoId);
}
