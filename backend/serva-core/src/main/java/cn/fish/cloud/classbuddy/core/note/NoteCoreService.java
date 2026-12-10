package cn.fish.cloud.classbuddy.core.note;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.core.note.entity.NoteDTO;

/**
 * 笔记核心服务。
 */
public interface NoteCoreService {

    /**
     * 分页查询当前用户的笔记。
     *
     * @param userId   用户 id
     * @param pageNum  页码，从 1 开始
     * @param pageSize 每页记录数
     * @return 分页结果
     */
    PageData<NoteDTO> queryPage(Long userId, long pageNum, long pageSize);

    /**
     * 查询当前用户的单条笔记。
     *
     * @param userId 用户 id
     * @param id     笔记 id
     * @return 笔记
     */
    NoteDTO queryById(Long userId, Long id);

    /**
     * 新增笔记。
     *
     * @param userId       用户 id
     * @param title        标题
     * @param content      正文
     * @param attachmentId 附件文件 id
     * @return 新增后的笔记
     */
    NoteDTO create(Long userId, String title, String content, String attachmentId);

    /**
     * 更新笔记。
     *
     * @param userId       用户 id
     * @param id           笔记 id
     * @param title        标题
     * @param content      正文
     * @param attachmentId 附件文件 id
     * @return 更新后的笔记
     */
    NoteDTO update(Long userId, Long id, String title, String content, String attachmentId);

    /**
     * 删除笔记。
     *
     * @param userId 用户 id
     * @param id     笔记 id
     */
    void remove(Long userId, Long id);
}
