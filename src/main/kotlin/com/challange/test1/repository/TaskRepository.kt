package com.challange.test1.repository

import com.challange.test1.model.TaskModel
import com.challange.test1.enum.TaskStatus
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.*

interface TaskRepository : JpaRepository<TaskModel, UUID>, JpaSpecificationExecutor<TaskModel> {

    @Modifying
    @Transactional
    @Query("UPDATE TaskModel t SET t.status = :newStatus WHERE t.id = :id AND t.status IN (:allowedStatuses)")
    fun updateStatusIfIn(
        @Param("id") id: UUID,
        @Param("newStatus") newStatus: TaskStatus,
        @Param("allowedStatuses") allowedStatuses: Collection<TaskStatus>
    ): Int

    @Query("SELECT t FROM TaskModel t WHERE t.status IN (:statuses) ORDER BY t.priority DESC, t.createdAt ASC")
    fun findNextTasks(@Param("statuses") statuses: List<TaskStatus>, pageable: Pageable): List<TaskModel>

    @Modifying
    @Transactional
    @Query("UPDATE TaskModel t SET t.status = 'QUEUED' WHERE t.status = 'RUNNING' AND t.startedAt < :timeoutThreshold")
    fun requeueStuckTasks(@Param("timeoutThreshold") timeoutThreshold: Instant): Int
}