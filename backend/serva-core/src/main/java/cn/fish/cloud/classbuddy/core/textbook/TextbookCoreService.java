package cn.fish.cloud.classbuddy.core.textbook;

import cn.fish.cloud.classbuddy.core.textbook.entity.TextbookDTO;
import cn.fish.cloud.classbuddy.core.textbook.entity.TextbookDetailDTO;

import java.util.List;

/**
 * 课本核心服务：学生浏览与管理端维护共用。
 */
public interface TextbookCoreService {

    /**
     * 查询学生/管理员可见的课本列表。
     *
     * @param grade 年级筛选，可为空；非空时必须为 1~6
     * @return 课本列表，按年级升序、同年级上册在前
     */
    List<TextbookDTO> listForStudent(Integer grade);

    /**
     * 查询课本详情与课文摘要列表。
     *
     * @param id 课本 id
     * @return 课本详情
     */
    TextbookDetailDTO detail(Long id);

    /**
     * 查询管理端课本列表。
     *
     * @return 课本列表
     */
    List<TextbookDTO> adminList();

    /**
     * 新建课本，名称由年级+册次自动生成。
     *
     * @param grade    年级
     * @param semester 册次
     * @return 新建后的课本
     */
    TextbookDTO create(Integer grade, Integer semester);

    /**
     * 修改课本年级与册次。
     *
     * @param id       课本 id
     * @param grade    年级
     * @param semester 册次
     * @return 修改后的课本
     */
    TextbookDTO update(Long id, Integer grade, Integer semester);

    /**
     * 删除课本及其课文、句子；朗读记录保留，示范音频文件尽力删除。
     *
     * @param id 课本 id
     */
    void remove(Long id);
}
