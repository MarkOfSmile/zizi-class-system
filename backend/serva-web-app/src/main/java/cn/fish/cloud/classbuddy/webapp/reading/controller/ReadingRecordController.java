package cn.fish.cloud.classbuddy.webapp.reading.controller;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.core.reading.ReadingRecordCoreService;
import cn.fish.cloud.classbuddy.core.reading.entity.ReadingRecordDetailDTO;
import cn.fish.cloud.classbuddy.core.reading.entity.ReadingRecordSummaryDTO;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.common.CurrentUser;
import cn.fish.cloud.classbuddy.webapp.reading.converter.ReadingRecordConverter;
import cn.fish.cloud.classbuddy.webapp.reading.entity.ReadingRecordAggregateResponse;
import cn.fish.cloud.classbuddy.webapp.reading.entity.ReadingRecordDetailResponse;
import cn.fish.cloud.classbuddy.webapp.reading.entity.ReadingRecordSaveRequest;
import cn.fish.cloud.classbuddy.webapp.reading.entity.ReadingRecordSummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 朗读记录接口：创建、按课文聚合、历史分页与详情。
 */
@RestController
@RequestMapping("/api/v1/reading-records")
@RequiredArgsConstructor
public class ReadingRecordController extends BaseController {

    private final ReadingRecordCoreService readingRecordCoreService;

    /**
     * 创建一次朗读记录：服务端计算总分并保存句子快照。
     *
     * @param request 本次已练句子快照
     * @return 记录详情
     */
    @PostMapping
    public ResponseResult<ReadingRecordDetailResponse> create(
            @RequestBody(required = false) ReadingRecordSaveRequest request) {
        ReadingRecordDetailDTO record = readingRecordCoreService.create(CurrentUser.id(),
                ReadingRecordConverter.toCommand(request));
        return result(ReadingRecordConverter.toDetailResponse(record));
    }

    /**
     * 查询当前用户按课文聚合的朗读记录。
     *
     * @return 聚合列表，按最近练习时间倒序
     */
    @GetMapping("/summary")
    public ResponseResult<List<ReadingRecordAggregateResponse>> summary() {
        return result(readingRecordCoreService.summary(CurrentUser.id()).stream()
                .map(ReadingRecordConverter::toAggregateResponse)
                .toList());
    }

    /**
     * 分页查询当前用户在指定课文下的历史练习记录。
     *
     * @param lessonId 课文 id
     * @param pageNum  页码
     * @param pageSize 每页记录数
     * @return 分页列表，按练习时间倒序
     */
    @GetMapping
    public ResponseResult<List<ReadingRecordSummaryResponse>> list(
            @RequestParam(required = false) Long lessonId,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        PageData<ReadingRecordSummaryDTO> page = readingRecordCoreService.queryPage(CurrentUser.id(),
                lessonId, pageNum, pageSize);
        return resultPage(page.map(ReadingRecordConverter::toSummaryResponse));
    }

    /**
     * 查询单次朗读记录详情。
     *
     * @param id 记录 id
     * @return 记录详情（含句子快照）
     */
    @GetMapping("/{id}")
    public ResponseResult<ReadingRecordDetailResponse> detail(@PathVariable Long id) {
        return result(ReadingRecordConverter.toDetailResponse(readingRecordCoreService.detail(CurrentUser.id(), id)));
    }
}
