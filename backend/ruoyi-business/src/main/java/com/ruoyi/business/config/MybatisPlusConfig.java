package com.ruoyi.business.config;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.mybatis.spring.boot.autoconfigure.SpringBootVFS;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.beans.factory.support.BeanDefinitionRegistryPostProcessor;
import org.springframework.beans.factory.config.RuntimeBeanReference;
import org.springframework.beans.factory.support.RootBeanDefinition;
import org.springframework.context.EnvironmentAware;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.spring.MybatisSqlSessionFactoryBean;
import com.ruoyi.framework.config.MyBatisConfig;

@Configuration(proxyBeanMethods = false)
public class MybatisPlusConfig implements BeanDefinitionRegistryPostProcessor, EnvironmentAware
{
    private Environment environment;

    @Override
    public void setEnvironment(Environment environment)
    {
        this.environment = environment;
    }

    @Override
    public void postProcessBeanDefinitionRegistry(BeanDefinitionRegistry registry) throws BeansException
    {
        if (registry.containsBeanDefinition("sqlSessionFactory"))
        {
            registry.removeBeanDefinition("sqlSessionFactory");
        }
        RootBeanDefinition definition = new RootBeanDefinition(MybatisSqlSessionFactoryBean.class);
        definition.getPropertyValues().add("dataSource", new RuntimeBeanReference("dynamicDataSource"));
        definition.getPropertyValues().add("typeAliasesPackage",
                MyBatisConfig.setTypeAliasesPackage(environment.getProperty("mybatis.typeAliasesPackage")));
        definition.getPropertyValues().add("mapperLocations",
                resolveMapperLocations(environment.getProperty("mybatis.mapperLocations")));
        definition.getPropertyValues().add("configLocation",
                new DefaultResourceLoader().getResource(environment.getProperty("mybatis.configLocation")));
        definition.getPropertyValues().add("vfs", SpringBootVFS.class);
        definition.getPropertyValues().add("globalConfig", buildGlobalConfig());
        registry.registerBeanDefinition("sqlSessionFactory", definition);
    }

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) throws BeansException
    {
    }

    private GlobalConfig buildGlobalConfig()
    {
        GlobalConfig.DbConfig dbConfig = new GlobalConfig.DbConfig();
        dbConfig.setIdType(IdType.ASSIGN_ID);
        dbConfig.setLogicDeleteField("deleted");
        dbConfig.setLogicDeleteValue("1");
        dbConfig.setLogicNotDeleteValue("0");
        GlobalConfig globalConfig = new GlobalConfig();
        globalConfig.setDbConfig(dbConfig);
        globalConfig.setMetaObjectHandler(new DataFillInterceptor());
        return globalConfig;
    }

    private Resource[] resolveMapperLocations(String mapperLocations)
    {
        ResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        List<Resource> resources = new ArrayList<>();
        if (mapperLocations != null)
        {
            for (String mapperLocation : mapperLocations.split(","))
            {
                try
                {
                    resources.addAll(Arrays.asList(resolver.getResources(mapperLocation.trim())));
                }
                catch (IOException e)
                {
                    throw new IllegalStateException("无法解析 Mapper 资源: " + mapperLocation, e);
                }
            }
        }
        return resources.toArray(new Resource[0]);
    }
}
