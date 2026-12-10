package cn.fish.cloud.classbuddy.webapp.note.controller;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.core.note.NoteCoreService;
import cn.fish.cloud.classbuddy.core.note.entity.NoteDTO;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.common.CurrentUser;
import cn.fish.cloud.classbuddy.webapp.note.converter.NoteConverter;
import cn.fish.cloud.classbuddy.webapp.note.entity.NoteResponse;
import cn.fish.cloud.classbuddy.webapp.note.entity.NoteSaveRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 示例业务接口：当前用户的笔记增删改查。
 */
@RestController
@RequestMapping("/api/v1/notes")
@RequiredArgsConstructor
public class NoteController extends BaseController {

    private final NoteCoreService noteCoreService;

    /**
     * 分页查询当前用户的笔记。
     *
     * @param pageNum  页码
     * @param pageSize 每页记录数
     * @return 分页列表
     */
    @GetMapping
    public ResponseResult<List<NoteResponse>> list(@RequestParam(defaultValue = "1") long pageNum,
                                                   @RequestParam(defaultValue = "10") long pageSize) {
        PageData<NoteDTO> page = noteCoreService.queryPage(CurrentUser.id(), pageNum, pageSize);
        return resultPage(page.map(NoteConverter::toResponse));
    }

    /**
     * 查询笔记详情。
     *
     * @param id 笔记 id
     * @return 笔记详情
     */
    @GetMapping("/{id}")
    public ResponseResult<NoteResponse> detail(@PathVariable Long id) {
        return result(NoteConverter.toResponse(noteCoreService.queryById(CurrentUser.id(), id)));
    }

    /**
     * 新增笔记。
     *
     * @param request 笔记内容
     * @return 新增后的笔记
     */
    @PostMapping
    public ResponseResult<NoteResponse> create(@RequestBody NoteSaveRequest request) {
        NoteSaveRequest body = request == null ? new NoteSaveRequest() : request;
        NoteDTO note = noteCoreService.create(CurrentUser.id(), body.getTitle(), body.getContent(),
                body.getAttachmentId());
        return result(NoteConverter.toResponse(note));
    }

    /**
     * 更新笔记。
     *
     * @param id      笔记 id
     * @param request 笔记内容
     * @return 更新后的笔记
     */
    @PutMapping("/{id}")
    public ResponseResult<NoteResponse> update(@PathVariable Long id, @RequestBody NoteSaveRequest request) {
        NoteSaveRequest body = request == null ? new NoteSaveRequest() : request;
        NoteDTO note = noteCoreService.update(CurrentUser.id(), id, body.getTitle(), body.getContent(),
                body.getAttachmentId());
        return result(NoteConverter.toResponse(note));
    }

    /**
     * 删除笔记。
     *
     * @param id 笔记 id
     * @return 空响应
     */
    @DeleteMapping("/{id}")
    public ResponseResult<Void> delete(@PathVariable Long id) {
        noteCoreService.remove(CurrentUser.id(), id);
        return result();
    }
}
