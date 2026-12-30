package com.ruoyi.business.controller.app;

import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.domain.R;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Anonymous
@RestController
@RequestMapping("/app/v1")
public class BusinessHealthController
{
    @GetMapping("/health")
    public R<String> health()
    {
        return R.ok("ruoyi-business ok");
    }
}
