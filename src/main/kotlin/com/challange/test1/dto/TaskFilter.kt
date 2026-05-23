package com.challange.test1.dto

import com.challange.test1.enum.TaskStatus
import com.challange.test1.enum.TaskType
import java.time.Instant

data class TaskFilter(
    val status: TaskStatus? = null,
    val type: TaskType? = null,
    val createdAfter: Instant? = null,
    val createdBefore: Instant? = null
)
