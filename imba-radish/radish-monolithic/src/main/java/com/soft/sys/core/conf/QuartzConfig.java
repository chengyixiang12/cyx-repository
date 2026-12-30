package com.soft.sys.core.conf;

import com.soft.sys.quartz.listener.LoggingJobListener;
import org.jspecify.annotations.NonNull;
import org.quartz.spi.TriggerFiredBundle;
import org.springframework.beans.factory.config.AutowireCapableBeanFactory;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.quartz.SchedulerFactoryBean;
import org.springframework.scheduling.quartz.SpringBeanJobFactory;

/**
 * @auther cyx
 *  将quartz的任务逻辑类注入到spring容器
 * @date 2025/7/14 17:12
 **/
@Configuration
public class QuartzConfig {

    @Bean
    public SpringBeanJobFactory jobFactory(ApplicationContext applicationContext) {
        AutowiringSpringBeanJobFactory factory = new AutowiringSpringBeanJobFactory();
        factory.setApplicationContext(applicationContext);
        return factory;
    }

    @Bean
    @DependsOnDatabaseInitialization
    public SchedulerFactoryBean schedulerFactoryBean(SpringBeanJobFactory jobFactory,
                                                     LoggingJobListener loggingJobListener) {
        SchedulerFactoryBean factory = new SchedulerFactoryBean();
        factory.setJobFactory(jobFactory);
        // 全局注册一次，运行时动态创建的任务同样会被监听
        factory.setGlobalJobListeners(loggingJobListener);
        return factory;
    }

    /**
     * 所有受信任的 Job 类均为 Spring Bean，直接复用容器单例，避免反射新建与 Spring 托管两套实例并存。
     */
    static class AutowiringSpringBeanJobFactory extends SpringBeanJobFactory implements ApplicationContextAware {
        private transient AutowireCapableBeanFactory beanFactory;

        @Override
        public void setApplicationContext(ApplicationContext applicationContext) {
            this.beanFactory = applicationContext.getAutowireCapableBeanFactory();
        }

        @Override
        protected @NonNull Object createJobInstance(@NonNull TriggerFiredBundle bundle) throws Exception {
            return beanFactory.getBean(bundle.getJobDetail().getJobClass());
        }
    }
}
