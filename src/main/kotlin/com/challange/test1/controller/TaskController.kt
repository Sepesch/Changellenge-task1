package com.challange.test1.controller

import com.challange.test1.dto.*
import com.challange.test1.enum.TaskStatus
import com.challange.test1.enum.TaskType
import com.challange.test1.model.TaskModel
import com.challange.test1.service.TaskService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import java.time.Instant
import java.util.*

@RestController
@RequestMapping("/api/tasks")
@Tag(name = "Task API")
class TaskController(private val taskService: TaskService) {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new task")
    fun createTask(@RequestBody request: CreateTaskRequest): TaskResponse {
        val task = taskService.createTask(request)
        return task.toResponse()
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get task by ID")
    fun getTask(@PathVariable id: UUID): TaskResponse {
        return taskService.getTask(id).toResponse()
    }

    @GetMapping
    @Operation(summary = "List of tasks with filtering and pagination")
    fun getTasks(
        @RequestParam(required = false) status: TaskStatus?,
        @RequestParam(required = false) type: TaskType?,
        @RequestParam(required = false) createdAfter: Instant?,
        @RequestParam(required = false) createdBefore: Instant?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "10") size: Int,
    ): Page<TaskResponse> {
        val filter = TaskFilter(status, type, createdAfter, createdBefore)
        val pageable = PageRequest.of(page, size, Sort.by("createdAt").descending())
        return taskService.getTasks(filter, pageable).map { it.toResponse() }
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a task")
    fun cancelTask(@PathVariable id: UUID): CancelTaskResponse {
        val task = taskService.cancelTask(id)
        return CancelTaskResponse(task.id!!, task.status, "Task cancelled")
    }

    private fun TaskModel.toResponse(): TaskResponse {
        return TaskResponse(
            id = this.id!!,
            type = this.type,
            status = this.status,
            filePath = this.filePath,
            metadata = this.metadata,
            result = this.result,
            errorMessage = this.errorMessage,
            attempts = this.attempts,
            priority = this.priority,
            createdAt = this.createdAt,
            updatedAt = this.updatedAt,
            startedAt = this.startedAt,
            finishedAt = this.finishedAt
        )
    }
}