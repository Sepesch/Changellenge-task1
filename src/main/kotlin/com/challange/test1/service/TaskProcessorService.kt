package com.challange.test1.service

import com.challange.test1.config.TaskProcessorProperties
import com.challange.test1.enum.TaskStatus
import com.challange.test1.repository.TaskRepository
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.data.domain.PageRequest
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.*
import java.util.concurrent.Executor
import java.util.concurrent.Semaphore

@Service
class TaskProcessorService(
    private val taskRepository: TaskRepository,
    private val taskService: TaskService,
    private val properties: TaskProcessorProperties,
    @Qualifier("taskExecutor") private val executor: Executor,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val semaphore = Semaphore(properties.concurrency)

    @Scheduled(fixedDelayString = "\${task.processor.poll-interval-ms:5000}")
    fun dispatchTasks() {
        val tasks = taskRepository.findNextTasks(
            listOf(TaskStatus.CREATED, TaskStatus.QUEUED),
            PageRequest.of(0, properties.concurrency * 2)
        )
        tasks.forEach { task ->
            if (semaphore.tryAcquire()) {
                executor.execute {
                    try {
                        processTask(task.id!!)
                    } finally {
                        semaphore.release()
                    }
                }
            }
        }
    }

fun processTask(taskId: UUID) {
    try {
        taskService.markAsRunning(taskId)
        val result = executeTaskLogic(taskId)
        taskService.markAsSucceeded(taskId, result)
    } catch (e: Exception) {
        log.error("Error processing task $taskId", e)
        handleFailure(taskId, e.message ?: "Unknown error")
    }
}

    private fun executeTaskLogic(taskId: UUID): String {
        Thread.sleep(2000)
        if (Random().nextInt(10) < 2) throw RuntimeException("Simulated task failure")
        return "Result for task $taskId at ${Instant.now()}"
    }

    private fun handleFailure(taskId: UUID, errorMessage: String) {
        val task = taskService.getTask(taskId)
        val newAttempts = task.attempts + 1
        if (newAttempts <= properties.maxRetries) {
            task.attempts = newAttempts
            task.status = TaskStatus.QUEUED
            task.errorMessage = errorMessage
            taskRepository.save(task)
            log.warn("Task $taskId failed, retry $newAttempts/${properties.maxRetries}")
        } else {
            taskService.markAsFailed(taskId, errorMessage)
            log.error("Task $taskId failed permanently after $newAttempts attempts")
        }
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional
    fun requeueStuckTasks() {
        val timeoutThreshold = Instant.now().minusSeconds(properties.taskTimeoutSeconds)
        val requeued = taskRepository.requeueStuckTasks(timeoutThreshold)
        if (requeued > 0) {
            log.info("Requeued $requeued stuck tasks")
        }
    }
}