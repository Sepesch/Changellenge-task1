package com.challange.test1.model

import jakarta.persistence.*
import com.challange.test1.enum.TaskStatus
import com.challange.test1.enum.TaskType
import org.hibernate.annotations.CreationTimestamp
import java.time.Instant
import java.util.*

@Entity
@Table(name = "task_history")
class TaskModelHistory(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    var id: UUID = UUID.randomUUID(),

    @Column(nullable = false)
    var taskId: UUID,

    @Enumerated(EnumType.STRING)
    var oldStatus: TaskStatus? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var newStatus: TaskStatus,

    @CreationTimestamp
    var changedAt: Instant = Instant.now()
)