package com.challange.test1.config

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableAsync
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor
import java.util.concurrent.Executor

@Configuration
@EnableAsync
@EnableScheduling
class TaskProcessorConfig {
    @Bean
    fun taskExecutor(properties: TaskProcessorProperties): Executor {
        val executor = ThreadPoolTaskExecutor()
        executor.corePoolSize = properties.concurrency
        executor.maxPoolSize = properties.concurrency
        executor.setQueueCapacity(100)
        executor.setThreadNamePrefix("task-processor-")
        executor.initialize()
        return executor
    }
}

@ConfigurationProperties(prefix = "task.processor")
data class TaskProcessorProperties(
    var concurrency: Int = 4,
    var pollIntervalMs: Long = 5000L,
    var maxRetries: Int = 3,
    var taskTimeoutSeconds: Long = 300L
)
