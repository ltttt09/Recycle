package com.ruoyi.business.controller;

import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.domain.AjaxResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Anonymous
@RestController
@RequestMapping("/business")
public class BusinessHealthController
{
    @GetMapping("/health")
    public AjaxResult health()
    {
        return AjaxResult.success("ruoyi-business ok");
    }
}
