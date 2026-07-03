package com.asyncmsg.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * AsyncConfig - Configures the thread pool executor used by @Async methods.
 *
 * Objective 4: Asynchronous programming techniques to send messages
 * without blocking the client thread.
 */
@Configuration
public class AsyncConfig {

    @Value("${async.core-pool-size:5}")
    private int corePoolSize;

    @Value("${async.max-pool-size:10}")
    private int maxPoolSize;

    @Value("${async.queue-capacity:50}")
    private int queueCapacity;

    @Value("${async.thread-name-prefix:AsyncMsg-}")
    private String threadNamePrefix;

    /**
     * Custom thread pool for processing messages asynchronously.
     * Named "messageTaskExecutor" - used by @Async("messageTaskExecutor").
     */
    @Bean(name = "messageTaskExecutor")
    public Executor messageTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(corePoolSize);       // always-alive threads
        executor.setMaxPoolSize(maxPoolSize);          // burst capacity
        executor.setQueueCapacity(queueCapacity);      // backlog before rejection
        executor.setThreadNamePrefix(threadNamePrefix);
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        System.out.println("[AsyncConfig] Thread pool initialized: core=" + corePoolSize
                + ", max=" + maxPoolSize + ", queue=" + queueCapacity);
        return executor;
    }
}
