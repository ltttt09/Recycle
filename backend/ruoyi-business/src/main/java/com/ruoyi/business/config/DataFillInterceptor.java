package com.ruoyi.business.config;

import java.util.Date;
import org.apache.ibatis.reflection.MetaObject;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.ruoyi.common.utils.SecurityUtils;

/**
 * 公共字段自动填充
 */
public class DataFillInterceptor implements MetaObjectHandler
{
    @Override
    public void insertFill(MetaObject metaObject)
    {
        if (metaObject.hasSetter("id") && getFieldValByName("id", metaObject) == null)
        {
            setFieldValByName("id", IdWorker.getId(), metaObject);
        }
        String operator = currentOperator();
        Date now = new Date();
        strictInsertFill(metaObject, "creator", String.class, operator);
        strictInsertFill(metaObject, "createTime", Date.class, now);
        strictInsertFill(metaObject, "updater", String.class, operator);
        strictInsertFill(metaObject, "updateTime", Date.class, now);
        strictInsertFill(metaObject, "deleted", Integer.class, 0);
    }

    @Override
    public void updateFill(MetaObject metaObject)
    {
        String operator = currentOperator();
        Date now = new Date();
        if (metaObject.hasSetter("updater"))
        {
            setFieldValByName("updater", operator, metaObject);
        }
        if (metaObject.hasSetter("updateTime"))
        {
            setFieldValByName("updateTime", now, metaObject);
        }
    }

    private String currentOperator()
    {
        try
        {
            String username = SecurityUtils.getUsername();
            return username == null || username.isEmpty() ? "system" : username;
        }
        catch (Exception e)
        {
            return "system";
        }
    }
}
