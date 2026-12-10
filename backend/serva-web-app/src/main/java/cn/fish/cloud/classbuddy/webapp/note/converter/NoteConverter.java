package cn.fish.cloud.classbuddy.webapp.note.converter;

import cn.fish.cloud.classbuddy.core.note.entity.NoteDTO;
import cn.fish.cloud.classbuddy.webapp.note.entity.NoteResponse;

/**
 * 笔记响应转换器。
 */
public final class NoteConverter {

    private NoteConverter() {
    }

    /**
     * 业务对象转响应。
     *
     * @param dto 笔记业务对象
     * @return 笔记响应；入参为空时返回 null
     */
    public static NoteResponse toResponse(NoteDTO dto) {
        if (dto == null) {
            return null;
        }
        NoteResponse response = new NoteResponse();
        response.setId(dto.getId());
        response.setTitle(dto.getTitle());
        response.setContent(dto.getContent());
        response.setAttachmentId(dto.getAttachmentId());
        response.setCreatedAt(dto.getCreatedAt());
        response.setUpdatedAt(dto.getUpdatedAt());
        return response;
    }
}
