package cn.fish.cloud.classbuddy.core.note.support;

import cn.fish.cloud.classbuddy.core.note.entity.NoteDTO;
import cn.fish.cloud.classbuddy.infrastructure.repository.note.entity.NoteEntity;

/**
 * 笔记对象转换器。
 */
public final class NoteConverter {

    private NoteConverter() {
    }

    /**
     * 实体转业务对象。
     *
     * @param entity 笔记实体
     * @return 笔记业务对象；入参为空时返回 null
     */
    public static NoteDTO toDto(NoteEntity entity) {
        if (entity == null) {
            return null;
        }
        NoteDTO dto = new NoteDTO();
        dto.setId(entity.getId());
        dto.setUserId(entity.getUserId());
        dto.setTitle(entity.getTitle());
        dto.setContent(entity.getContent());
        dto.setAttachmentId(entity.getAttachmentId());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());
        return dto;
    }
}
