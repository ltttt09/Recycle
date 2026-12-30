package com.ruoyi.auth.controller;

import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.model.LoginBody;
import com.ruoyi.framework.web.service.SysLoginService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 统一认证入口
 */
@Tag(name = "统一认证")
@RestController
@RequestMapping("/auth/v1")
public class AuthController
{
    @Autowired
    private SysLoginService loginService;

    @Operation(summary = "账号密码登录")
    @PostMapping("/login")
    public R<Map<String, Object>> login(@RequestBody LoginBody loginBody)
    {
        String token = loginService.login(loginBody.getUsername(), loginBody.getPassword(), loginBody.getCode(),
                loginBody.getUuid());
        Map<String, Object> data = new HashMap<>();
        data.put(Constants.TOKEN, token);
        return R.ok(data);
    }
}
