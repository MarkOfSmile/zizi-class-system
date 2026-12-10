package cn.fish.cloud.classbuddy.core.reading;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.core.reading.entity.CreateReadingRecordCommand;
import cn.fish.cloud.classbuddy.core.reading.entity.ReadingRecordAggregateDTO;
import cn.fish.cloud.classbuddy.core.reading.entity.ReadingRecordDetailDTO;
import cn.fish.cloud.classbuddy.core.reading.entity.ReadingRecordSummaryDTO;
import cn.fish.cloud.classbuddy.core.reading.entity.SnapshotSentenceDTO;
import cn.fish.cloud.classbuddy.core.reading.entity.WordIssueDTO;
import cn.fish.cloud.classbuddy.core.reading.impl.ReadingRecordCoreServiceImpl;
import cn.fish.cloud.classbuddy.infrastructure.repository.reading.ReadingRecordDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.reading.entity.ReadingRecordAggregateRow;
import cn.fish.cloud.classbuddy.infrastructure.repository.reading.entity.ReadingRecordEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 朗读记录核心服务单元测试：总分计算、完成状态、快照、归属与分页校验。
 */
@ExtendWith(MockitoExtension.class)
class ReadingRecordCoreServiceImplTest {

    private static final long USER_ID = 10L;

    private static final long LESSON_ID = 5L;

    private static final String SNAPSHOT = "[{\"seq\":1,\"text\":\"Hello.\",\"score\":90,\"errorWords\":[]}]";

    @Mock
    private ReadingRecordDb readingRecordDb;

    private ReadingRecordCoreServiceImpl readingRecordCoreService;

    @BeforeEach
    void setUp() {
        readingRecordCoreService = new ReadingRecordCoreServiceImpl(readingRecordDb);
    }

    @Test
    void shouldCreateRecordWithRoundedAverageAndSnapshot() {
        when(readingRecordDb.add(any(ReadingRecordEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ReadingRecordDetailDTO detail = readingRecordCoreService.create(USER_ID, command(3, List.of(
                sentence(1, "Hello.", 90, List.of(word("hello", "MISREAD"))),
                sentence(2, "How are you?", 81, List.of()))));

        assertEquals(86, detail.getTotalScore());
        assertEquals(2, detail.getPracticedCount());
        assertEquals(3, detail.getTotalCount());
        assertFalse(detail.isCompleted());
        assertEquals(2, detail.getSentences().size());

        ArgumentCaptor<ReadingRecordEntity> captor = ArgumentCaptor.forClass(ReadingRecordEntity.class);
        verify(readingRecordDb).add(captor.capture());
        ReadingRecordEntity entity = captor.getValue();
        assertEquals(USER_ID, entity.getUserId());
        assertEquals(0, entity.getCompleted());
        assertNotNull(entity.getPracticedAt());
        assertTrue(entity.getSentenceSnapshot().contains("\"seq\":1"));
        assertTrue(entity.getSentenceSnapshot().contains("\"type\":\"MISREAD\""));
    }

    @Test
    void shouldMarkCompletedWhenAllSentencesPracticed() {
        when(readingRecordDb.add(any(ReadingRecordEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ReadingRecordDetailDTO detail = readingRecordCoreService.create(USER_ID, command(3, List.of(
                sentence(1, "Hello.", 77, List.of()),
                sentence(2, "How are you?", 78, List.of()),
                sentence(3, "I am fine.", 79, List.of()))));

        assertTrue(detail.isCompleted());
        assertEquals(3, detail.getPracticedCount());

        ArgumentCaptor<ReadingRecordEntity> captor = ArgumentCaptor.forClass(ReadingRecordEntity.class);
        verify(readingRecordDb).add(captor.capture());
        assertEquals(1, captor.getValue().getCompleted());
    }

    @Test
    void shouldRejectInvalidRecordPayload() {
        CreateReadingRecordCommand tooLongName = command(1, List.of(sentence(1, "Hello.", 90, List.of())));
        tooLongName.setTextbookName("x".repeat(21));

        assertCode("15007", () -> readingRecordCoreService.create(USER_ID, command(0, List.of())));
        assertCode("15007", () -> readingRecordCoreService.create(USER_ID, command(3, List.of())));
        assertCode("15007", () -> readingRecordCoreService.create(USER_ID, tooLongName));
        assertCode("15008", () -> readingRecordCoreService.create(USER_ID, command(1,
                List.of(sentence(1, " ", 90, List.of())))));
        assertCode("15008", () -> readingRecordCoreService.create(USER_ID, command(1,
                List.of(sentence(1, "Hello.", 101, List.of())))));
        assertCode("15008", () -> readingRecordCoreService.create(USER_ID, command(1,
                List.of(sentence(1, "Hello.", 90, List.of(word("hello", "NONE")))))));
        assertCode("15008", () -> readingRecordCoreService.create(USER_ID, command(2,
                List.of(sentence(1, "Hello.", 90, List.of()), sentence(1, "Again.", 90, List.of())))));
        assertCode("15008", () -> readingRecordCoreService.create(USER_ID, command(2,
                List.of(sentence(3, "Hello.", 90, List.of())))));

        verifyNoInteractions(readingRecordDb);
    }

    @Test
    void shouldReturnDetailAndRejectOtherUser() {
        ReadingRecordEntity entity = recordEntity(USER_ID);
        when(readingRecordDb.queryById(100L)).thenReturn(entity);

        ReadingRecordDetailDTO detail = readingRecordCoreService.detail(USER_ID, 100L);
        assertEquals(90, detail.getTotalScore());
        assertEquals(1, detail.getSentences().size());
        assertEquals("Hello.", detail.getSentences().get(0).getText());

        assertCode("15014", () -> readingRecordCoreService.detail(11L, 100L));
        assertCode("15014", () -> readingRecordCoreService.detail(USER_ID, 999L));
        assertCode("15014", () -> readingRecordCoreService.detail(USER_ID, null));
    }

    @Test
    void shouldValidatePageAndMapSummary() {
        when(readingRecordDb.queryPage(USER_ID, LESSON_ID, 1, 10))
                .thenReturn(PageData.of(List.of(recordEntity(USER_ID)), 1, 10, 1));

        PageData<ReadingRecordSummaryDTO> page = readingRecordCoreService.queryPage(USER_ID, LESSON_ID, 1, 10);
        assertEquals(1, page.getTotal());
        assertEquals(1, page.getRecords().size());
        assertEquals(90, page.getRecords().get(0).getTotalScore());

        assertCode("15013", () -> readingRecordCoreService.queryPage(USER_ID, null, 1, 10));
        assertCode("15013", () -> readingRecordCoreService.queryPage(USER_ID, LESSON_ID, 0, 10));
        assertCode("15013", () -> readingRecordCoreService.queryPage(USER_ID, LESSON_ID, 1, 101));
    }

    @Test
    void shouldMapAggregateSummary() {
        ReadingRecordAggregateRow row = new ReadingRecordAggregateRow();
        row.setLessonId(LESSON_ID);
        row.setTextbookName("六年级上册");
        row.setUnitName("Unit 1");
        row.setLessonTitle("Hello");
        row.setLastScore(78);
        row.setPracticeCount(2);
        row.setLastPracticedAt(LocalDateTime.now());
        when(readingRecordDb.aggregateByUser(USER_ID)).thenReturn(List.of(row));

        List<ReadingRecordAggregateDTO> aggregates = readingRecordCoreService.summary(USER_ID);

        assertEquals(1, aggregates.size());
        assertEquals(LESSON_ID, aggregates.get(0).getLessonId());
        assertEquals(78, aggregates.get(0).getLastScore());
        assertEquals(2, aggregates.get(0).getPracticeCount());
        assertNotNull(aggregates.get(0).getLastPracticedAt());
    }

    private CreateReadingRecordCommand command(int totalCount, List<SnapshotSentenceDTO> sentences) {
        CreateReadingRecordCommand command = new CreateReadingRecordCommand();
        command.setLessonId(LESSON_ID);
        command.setTextbookName("六年级上册");
        command.setUnitName("Unit 1");
        command.setLessonTitle("Hello");
        command.setTotalCount(totalCount);
        command.setSentences(sentences);
        return command;
    }

    private SnapshotSentenceDTO sentence(int seq, String text, int score, List<WordIssueDTO> errorWords) {
        SnapshotSentenceDTO sentence = new SnapshotSentenceDTO();
        sentence.setSeq(seq);
        sentence.setText(text);
        sentence.setScore(score);
        sentence.setErrorWords(errorWords);
        return sentence;
    }

    private WordIssueDTO word(String word, String type) {
        WordIssueDTO issue = new WordIssueDTO();
        issue.setWord(word);
        issue.setType(type);
        return issue;
    }

    private ReadingRecordEntity recordEntity(long userId) {
        ReadingRecordEntity entity = new ReadingRecordEntity();
        entity.setId(100L);
        entity.setUserId(userId);
        entity.setLessonId(LESSON_ID);
        entity.setTextbookName("六年级上册");
        entity.setUnitName("Unit 1");
        entity.setLessonTitle("Hello");
        entity.setTotalScore(90);
        entity.setPracticedCount(1);
        entity.setTotalCount(3);
        entity.setCompleted(0);
        entity.setSentenceSnapshot(SNAPSHOT);
        entity.setPracticedAt(LocalDateTime.now());
        return entity;
    }

    private static void assertCode(String code, Executable executable) {
        BusinessException exception = assertThrows(BusinessException.class, executable);
        assertEquals(code, exception.getCode());
    }
}
