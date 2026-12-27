package cn.fish.cloud.classbuddy.infrastructure.repository.clazz;

import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassTextbookEntity;

import java.util.List;

/**
 * 班级课本关联资源访问接口：数据库访问的唯一出口。
 */
public interface ClassTextbookDb {

    /**
     * 查询班级全部未删除课本关联，按导入时间升序。
     *
     * @param classId 班级 id
     * @return 课本关联列表
     */
    List<ClassTextbookEntity> queryByClass(Long classId);

    /**
     * 查询多个班级的全部未删除课本关联，按导入时间升序。
     *
     * @param classIds 班级 id 列表
     * @return 课本关联列表
     */
    List<ClassTextbookEntity> queryByClassIds(List<Long> classIds);

    /**
     * 查询全部未删除课本关联，按 id 升序。
     *
     * @return 课本关联列表
     */
    List<ClassTextbookEntity> queryAllActive();

    /**
     * 查询班级与课本的未删除关联。
     *
     * @param classId    班级 id
     * @param textbookId 课本 id
     * @return 关联实体；不存在返回 null
     */
    ClassTextbookEntity queryByClassAndTextbook(Long classId, Long textbookId);

    /**
     * 新增班级课本关联。
     *
     * @param entity 关联实体
     * @return 写入后的实体（含主键）
     */
    ClassTextbookEntity add(ClassTextbookEntity entity);

    /**
     * 逻辑删除班级全部课本关联（删除班级时使用）。
     *
     * @param classId 班级 id
     * @return 影响行数
     */
    int removeByClass(Long classId);

    /**
     * 逻辑删除课本全部班级关联（删除课本时使用）。
     *
     * @param textbookId 课本 id
     * @return 影响行数
     */
    int removeByTextbook(Long textbookId);

    /**
     * 逻辑删除班级与课本的关联。
     *
     * @param classId    班级 id
     * @param textbookId 课本 id
     * @return 影响行数
     */
    int removeByClassAndTextbook(Long classId, Long textbookId);
}
