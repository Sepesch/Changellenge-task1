package com.challange.test1.dto

import com.challange.test1.enum.TaskStatus
import com.challange.test1.enum.TaskType
import java.time.Instant
import java.util.*

data class CreateTaskRequest(
    val type: TaskType,
    val filePath: String,
    val metadata: String? = null,
    val priority: Int = 0
)

data class TaskResponse(
    val id: UUID,
    val type: TaskType,
    val status: TaskStatus,
    val filePath: String,
    val metadata: String?,
    val result: String?,
    val errorMessage: String?,
    val attempts: Int,
    val priority: Int,
    val createdAt: Instant,
    val updatedAt: Instant,
    val startedAt: Instant?,
    val finishedAt: Instant?
)

data class CancelTaskResponse(
    val id: UUID,
    val status: TaskStatus,
    val message: String
)
