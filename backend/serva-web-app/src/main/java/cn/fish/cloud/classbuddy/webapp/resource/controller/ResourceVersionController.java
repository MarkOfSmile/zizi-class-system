package cn.fish.cloud.classbuddy.webapp.resource.controller;

import cn.fish.cloud.classbuddy.core.resource.ResourceVersionCoreService;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.resource.entity.ResourceVersionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 资源版本接口：客户端据此判断本地文字与音频缓存是否仍然有效。
 */
@RestController
@RequestMapping("/api/v1/resources")
@RequiredArgsConstructor
public class ResourceVersionController extends BaseController {

    private final ResourceVersionCoreService resourceVersionCoreService;

    /**
     * 查询当前资源版本号；需登录。
     *
     * @return 资源版本号
     */
    @GetMapping("/version")
    public ResponseResult<ResourceVersionResponse> version() {
        return result(new ResourceVersionResponse(resourceVersionCoreService.currentVersion()));
    }
}
