package com.challange.test1.service

import com.challange.test1.dto.CreateTaskRequest
import com.challange.test1.dto.TaskFilter
import com.challange.test1.enum.TaskStatus
import com.challange.test1.enum.TaskType
import com.challange.test1.model.TaskModel
import com.challange.test1.repository.TaskRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.domain.Specification
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.*
import jakarta.persistence.criteria.Predicate

@Service
class TaskService(private val taskRepository: TaskRepository) {

    @Transactional
    fun createTask(request: CreateTaskRequest): TaskModel {
        val task = TaskModel(
            type = request.type,
            status = TaskStatus.CREATED,
            filePath = request.filePath,
            metadata = request.metadata,
            priority = request.priority
        )
        return taskRepository.save(task)
    }

    fun getTask(id: UUID): TaskModel {
        return taskRepository.findById(id).orElseThrow { NoSuchElementException("Task not found: $id") }
    }

    fun getTasks(filter: TaskFilter, pageable: Pageable): Page<TaskModel> {
        val spec = buildSpecification(filter)
        return taskRepository.findAll(spec, pageable)
    }

    @Transactional
    fun cancelTask(id: UUID): TaskModel {
        val task = getTask(id)
        if (task.status in setOf(TaskStatus.SUCCEEDED, TaskStatus.FAILED, TaskStatus.CANCELLED)) {
            throw IllegalStateException("Cannot cancel task in status ${task.status}")
        }
        task.status = TaskStatus.CANCELLED
        task.finishedAt = Instant.now()
        return taskRepository.save(task)
    }

    @Transactional
    fun markAsQueued(id: UUID) {
        taskRepository.updateStatusIfIn(id, TaskStatus.QUEUED, listOf(TaskStatus.CREATED))
    }

    @Transactional
    fun markAsRunning(id: UUID) {
        taskRepository.updateStatusIfIn(id, TaskStatus.RUNNING, listOf(TaskStatus.QUEUED))
    }

    @Transactional
    fun markAsSucceeded(id: UUID, result: String) {
        val task = getTask(id)
        task.status = TaskStatus.SUCCEEDED
        task.result = result
        task.finishedAt = Instant.now()
        taskRepository.save(task)
    }

    @Transactional
    fun markAsFailed(id: UUID, errorMessage: String) {
        val task = getTask(id)
        task.status = TaskStatus.FAILED
        task.errorMessage = errorMessage
        task.finishedAt = Instant.now()
        taskRepository.save(task)
    }

    private fun buildSpecification(filter: TaskFilter): Specification<TaskModel> {
        return Specification { root, _, cb ->
            val predicates = mutableListOf<Predicate>()
            filter.status?.let { predicates.add(cb.equal(root.get<TaskStatus>("status"), it)) }
            filter.type?.let { predicates.add(cb.equal(root.get<TaskType>("type"), it)) }
            filter.createdAfter?.let { predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), it)) }
            filter.createdBefore?.let { predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), it)) }
            cb.and(*predicates.toTypedArray())
        }
    }
}