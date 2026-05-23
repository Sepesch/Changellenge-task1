package com.challange.test1.model

import jakarta.persistence.*
import com.challange.test1.enum.TaskStatus
import com.challange.test1.enum.TaskType
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp
import org.hibernate.annotations.OptimisticLocking
import org.hibernate.annotations.OptimisticLockType
import java.time.Instant
import java.util.*

@Entity
@Table(name = "task")
@OptimisticLocking(type = OptimisticLockType.NONE)
class TaskModel(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    var id: UUID? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var type: TaskType,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: TaskStatus,

    @Column(nullable = false)
    var filePath: String,

    @Column(columnDefinition = "TEXT")
    var metadata: String? = null,

    @Column(columnDefinition = "TEXT")
    var result: String? = null,

    @Column(columnDefinition = "TEXT")
    var errorMessage: String? = null,

    var attempts: Int = 0,

    var priority: Int = 0,

    @CreationTimestamp
    var createdAt: Instant = Instant.now(),

    @UpdateTimestamp
    var updatedAt: Instant = Instant.now(),

    var startedAt: Instant? = null,

    var finishedAt: Instant? = null
    
)