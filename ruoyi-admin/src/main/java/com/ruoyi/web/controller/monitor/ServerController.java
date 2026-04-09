// 包名，指定类所在的包路径
package com.ruoyi.web.controller.monitor;

// 引入Spring Security权限预授权注解
import org.springframework.security.access.prepost.PreAuthorize;
// 引入REST接口GET请求映射注解
import org.springframework.web.bind.annotation.GetMapping;
// 引入请求路径映射注解
import org.springframework.web.bind.annotation.RequestMapping;
// 引入REST控制器注解
import org.springframework.web.bind.annotation.RestController;
// 引入统一响应结果封装类
import com.ruoyi.common.core.domain.AjaxResult;
// 引入服务器信息实体类
import com.ruoyi.framework.web.domain.Server;

/**
 * 服务器监控
 *
 * @author ruoyi
 */
// 标识为REST风格控制器
@RestController
// 定义请求路径前缀
@RequestMapping("/monitor/server")
public class ServerController
{
    // 权限校验，要求当前用户拥有monitor:server:list权限
    @PreAuthorize("@ss.hasPermi('monitor:server:list')")
    // 映射GET请求
    @GetMapping()
    // 获取服务器信息
    public AjaxResult getInfo() throws Exception
    {
        // 创建服务器信息对象
        Server server = new Server();
        // 复制系统信息到对象
        server.copyTo();
        // 返回成功结果
        return AjaxResult.success(server);
    }
}
