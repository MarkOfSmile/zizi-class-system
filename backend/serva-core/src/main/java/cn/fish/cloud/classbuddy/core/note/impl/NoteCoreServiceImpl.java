package cn.fish.cloud.classbuddy.core.note.impl;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.core.errorcode.ExampleErrorCode;
import cn.fish.cloud.classbuddy.core.note.NoteCoreService;
import cn.fish.cloud.classbuddy.core.note.entity.NoteDTO;
import cn.fish.cloud.classbuddy.core.note.support.NoteConverter;
import cn.fish.cloud.classbuddy.infrastructure.repository.note.NoteDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.note.entity.NoteEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 笔记核心服务实现。
 */
@Service
@RequiredArgsConstructor
public class NoteCoreServiceImpl implements NoteCoreService {

    private static final int TITLE_MAX_LENGTH = 100;

    private static final int CONTENT_MAX_LENGTH = 5000;

    private static final int ATTACHMENT_MAX_LENGTH = 128;

    private static final long MAX_PAGE_SIZE = 100;

    private final NoteDb noteDb;

    @Override
    public PageData<NoteDTO> queryPage(Long userId, long pageNum, long pageSize) {
        requireUserId(userId);
        if (pageNum < 1 || pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw ExampleErrorCode.NOTE_PAGE_INVALID.toException();
        }
        return noteDb.queryPage(userId, pageNum, pageSize).map(NoteConverter::toDto);
    }

    @Override
    public NoteDTO queryById(Long userId, Long id) {
        requireUserId(userId);
        return NoteConverter.toDto(requireOwnedNote(userId, id));
    }

    @Override
    public NoteDTO create(Long userId, String title, String content, String attachmentId) {
        requireUserId(userId);
        NoteEntity entity = new NoteEntity();
        entity.setUserId(userId);
        entity.setTitle(normalizeTitle(title));
        entity.setContent(normalizeContent(content));
        entity.setAttachmentId(normalizeAttachmentId(attachmentId));
        return NoteConverter.toDto(noteDb.add(entity));
    }

    @Override
    public NoteDTO update(Long userId, Long id, String title, String content, String attachmentId) {
        requireUserId(userId);
        NoteEntity entity = requireOwnedNote(userId, id);
        entity.setTitle(normalizeTitle(title));
        entity.setContent(normalizeContent(content));
        entity.setAttachmentId(normalizeAttachmentId(attachmentId));
        if (noteDb.update(entity) == 0) {
            throw ExampleErrorCode.NOTE_NOT_FOUND.toException();
        }
        return NoteConverter.toDto(noteDb.queryById(id));
    }

    @Override
    public void remove(Long userId, Long id) {
        requireUserId(userId);
        requireOwnedNote(userId, id);
        if (noteDb.remove(id) == 0) {
            throw ExampleErrorCode.NOTE_NOT_FOUND.toException();
        }
    }

    /**
     * 查询并校验笔记归属，避免越权访问。
     */
    private NoteEntity requireOwnedNote(Long userId, Long id) {
        NoteEntity entity = id == null ? null : noteDb.queryById(id);
        if (entity == null || !userId.equals(entity.getUserId())) {
            throw ExampleErrorCode.NOTE_NOT_FOUND.toException();
        }
        return entity;
    }

    private void requireUserId(Long userId) {
        if (userId == null) {
            throw ExampleErrorCode.USER_NOT_FOUND.toException();
        }
    }

    private String normalizeTitle(String title) {
        String value = title == null ? "" : title.trim();
        if (value.isEmpty() || value.length() > TITLE_MAX_LENGTH) {
            throw ExampleErrorCode.NOTE_TITLE_INVALID.toException();
        }
        return value;
    }

    private String normalizeContent(String content) {
        String value = content == null ? "" : content;
        if (value.length() > CONTENT_MAX_LENGTH) {
            throw ExampleErrorCode.NOTE_CONTENT_TOO_LONG.toException();
        }
        return value;
    }

    private String normalizeAttachmentId(String attachmentId) {
        String value = attachmentId == null ? "" : attachmentId.trim();
        if (value.length() > ATTACHMENT_MAX_LENGTH) {
            throw ExampleErrorCode.NOTE_ATTACHMENT_INVALID.toException();
        }
        return value;
    }
}
