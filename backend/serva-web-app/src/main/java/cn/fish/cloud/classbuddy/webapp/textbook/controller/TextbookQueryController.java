package cn.fish.cloud.classbuddy.webapp.textbook.controller;

import cn.fish.cloud.classbuddy.core.textbook.TextbookCoreService;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.textbook.converter.TextbookConverter;
import cn.fish.cloud.classbuddy.webapp.textbook.entity.TextbookDetailResponse;
import cn.fish.cloud.classbuddy.webapp.textbook.entity.TextbookResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 学生侧课本浏览接口。
 */
@RestController
@RequestMapping("/api/v1/textbooks")
@RequiredArgsConstructor
public class TextbookQueryController extends BaseController {

    private final TextbookCoreService textbookCoreService;

    /**
     * 查询课本列表，可按年级筛选。
     *
     * @param grade 年级，可为空；非空时必须为 1~6
     * @return 课本列表
     */
    @GetMapping
    public ResponseResult<List<TextbookResponse>> list(@RequestParam(required = false) Integer grade) {
        return result(textbookCoreService.listForStudent(grade).stream()
                .map(TextbookConverter::toResponse)
                .toList());
    }

    /**
     * 查询课本详情与课文摘要列表。
     *
     * @param id 课本 id
     * @return 课本详情
     */
    @GetMapping("/{id}/lessons")
    public ResponseResult<TextbookDetailResponse> detail(@PathVariable Long id) {
        return result(TextbookConverter.toDetailResponse(textbookCoreService.detail(id)));
    }
}
