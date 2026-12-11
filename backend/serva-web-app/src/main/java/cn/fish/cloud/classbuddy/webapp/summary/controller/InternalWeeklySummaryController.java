package cn.fish.cloud.classbuddy.webapp.summary.controller;

import cn.fish.cloud.classbuddy.core.summary.WeeklySummaryGenerateCoreService;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.summary.entity.WeeklySummaryRunRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 测试专用周汇总触发接口；默认关闭，需开启配置。
 */
@RestController
@RequestMapping("/api/v1/internal/weekly-summaries")
@RequiredArgsConstructor
public class InternalWeeklySummaryController extends BaseController {

    private final WeeklySummaryGenerateCoreService weeklySummaryGenerateCoreService;

    /**
     * 按指定周触发汇总。
     *
     * @param request 触发请求
     * @return 生成或更新的汇总数
     */
    @PostMapping("/run")
    public ResponseResult<Integer> run(@RequestBody(required = false) WeeklySummaryRunRequest request) {
        return result(weeklySummaryGenerateCoreService.trigger(
                request == null ? null : request.getWeekStart(),
                request == null ? null : request.getFinalize(),
                request == null ? null : request.getClassId()));
    }
}
