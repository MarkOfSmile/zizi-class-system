package cn.fish.cloud.classbuddy.webadmin.user.controller;

import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webadmin.common.WebAdminGuard;
import cn.fish.cloud.classbuddy.webadmin.user.converter.WebAdminUserConverter;
import cn.fish.cloud.classbuddy.webadmin.user.entity.WebAdminTeacherRequest;
import cn.fish.cloud.classbuddy.webadmin.user.entity.WebAdminUserDetailResponse;
import cn.fish.cloud.classbuddy.webadmin.user.entity.WebAdminUserResponse;
import cn.fish.cloud.classbuddy.core.operations.OperationsCoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Web 管理端用户管理接口。
 */
@RestController
@RequestMapping("/api/v1/web-admin/users")
@RequiredArgsConstructor
public class WebAdminUserController extends BaseController {

    private final OperationsCoreService operationsCoreService;

    private final WebAdminGuard webAdminGuard;

    /**
     * 用户分页列表。
     *
     * @param keyword  手机号/昵称模糊关键字
     * @param pageNum  页码
     * @param pageSize 每页记录数
     * @return 用户分页
     */
    @GetMapping
    public ResponseResult<List<WebAdminUserResponse>> list(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "pageNum", defaultValue = "1") long pageNum,
            @RequestParam(value = "pageSize", defaultValue = "20") long pageSize) {
        webAdminGuard.requireAdmin();
        return resultPage(operationsCoreService.listUsers(keyword, pageNum, pageSize)
                .map(WebAdminUserConverter::toResponse));
    }

    /**
     * 用户详情：基础信息、所在班级名称与任教班级名称。
     *
     * @param id 用户 id
     * @return 用户详情
     */
    @GetMapping("/{id}")
    public ResponseResult<WebAdminUserDetailResponse> detail(@PathVariable Long id) {
        webAdminGuard.requireAdmin();
        return result(WebAdminUserConverter.toDetailResponse(operationsCoreService.userDetail(id)));
    }

    /**
     * 设置/取消教师标记。
     *
     * @param id      用户 id
     * @param request 教师标记
     * @return 更新后的用户
     */
    @PutMapping("/{id}/teacher")
    public ResponseResult<WebAdminUserResponse> setTeacher(@PathVariable Long id,
                                                           @RequestBody(required = false) WebAdminTeacherRequest request) {
        webAdminGuard.requireAdmin();
        boolean teacher = request != null && Boolean.TRUE.equals(request.getTeacher());
        return result(WebAdminUserConverter.toResponse(operationsCoreService.setTeacher(id, teacher)));
    }

    /**
     * 删除用户。
     *
     * @param id 用户 id
     * @return 空响应
     */
    @DeleteMapping("/{id}")
    public ResponseResult<Void> delete(@PathVariable Long id) {
        webAdminGuard.requireAdmin();
        operationsCoreService.deleteUser(id);
        return result();
    }
}
