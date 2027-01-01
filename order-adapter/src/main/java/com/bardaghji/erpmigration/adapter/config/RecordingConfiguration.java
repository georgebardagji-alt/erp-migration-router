package com.bardaghji.erpmigration.adapter.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class RecordingConfiguration {

    /**
     * Small on purpose. The queue is bounded: with the database down, an unbounded one would fill the memory.
     * DependsOn: at shutdown, the waiting rows are written before the database connections are closed.
     */
    @Bean
    @DependsOn("entityManagerFactory")
    public ThreadPoolTaskExecutor erpCallExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(1000);
        executor.setThreadNamePrefix("erp-call-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(5);
        return executor;
    }
}
