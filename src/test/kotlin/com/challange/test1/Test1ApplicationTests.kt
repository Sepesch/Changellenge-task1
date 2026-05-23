package com.challange.test1

import com.challange.test1.dto.CreateTaskRequest
import com.challange.test1.dto.TaskFilter
import com.challange.test1.enum.TaskStatus
import com.challange.test1.enum.TaskType
import com.challange.test1.model.TaskModel
import com.challange.test1.repository.TaskRepository
import com.challange.test1.service.TaskService
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.data.domain.PageRequest
import org.springframework.data.jpa.domain.Specification
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.utility.DockerImageName
import java.time.Instant
import jakarta.persistence.criteria.Predicate

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class Test1ApplicationTests {

    companion object {
        private val postgres = PostgreSQLContainer(DockerImageName.parse("postgres:15"))
            .apply {
                withDatabaseName("testdb")
                withUsername("test")
                withPassword("test")
                start()
            }

        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url", postgres::getJdbcUrl)
            registry.add("spring.datasource.username", postgres::getUsername)
            registry.add("spring.datasource.password", postgres::getPassword)
        }
    }

    @Autowired
    lateinit var taskRepository: TaskRepository

    @Autowired
    lateinit var taskService: TaskService

    private lateinit var objectMapper: ObjectMapper

    @BeforeEach
    fun clean() {
        taskRepository.deleteAll()
        objectMapper = ObjectMapper().registerModule(JavaTimeModule())
    }

    @Test
    fun testRepositoryCrud() {
        val task = TaskModel(type = TaskType.TRANSFORM, status = TaskStatus.CREATED, filePath = "/a")
        val saved = taskRepository.save(task)
        val found = taskRepository.findById(saved.id!!).get()
        assertThat(found.status).isEqualTo(TaskStatus.CREATED)
        assertThat(found.type).isEqualTo(TaskType.TRANSFORM)
    }

    @Test
    fun testUpdateStatusIfIn() {
        val task = TaskModel(type = TaskType.IMPORT, status = TaskStatus.CREATED, filePath = "/b")
        taskRepository.save(task)
        val updated = taskRepository.updateStatusIfIn(task.id!!, TaskStatus.QUEUED, listOf(TaskStatus.CREATED))
        assertThat(updated).isEqualTo(1)
        val after = taskRepository.findById(task.id!!).get()
        assertThat(after.status).isEqualTo(TaskStatus.QUEUED)
    }

    @Test
    fun testFindNextQueuedTasksOrdered() {
        val t1 = TaskModel(type = TaskType.EXPORT, status = TaskStatus.QUEUED, filePath = "/1", priority = 10)
        val t2 = TaskModel(type = TaskType.EXPORT, status = TaskStatus.QUEUED, filePath = "/2", priority = 5)
        val t3 = TaskModel(type = TaskType.EXPORT, status = TaskStatus.QUEUED, filePath = "/3", priority = 10)
        t3.createdAt = Instant.now().minusSeconds(10)
        taskRepository.saveAll(listOf(t1, t2, t3))
        val next = taskRepository.findNextTasks(listOf(TaskStatus.QUEUED), PageRequest.of(0, 10))
        assertThat(next).hasSize(3)
        assertThat(next[0].priority).isEqualTo(10)
    }

    @Test
    fun testRequeueStuckTasks() {
        val stuck = TaskModel(type = TaskType.VALIDATION, status = TaskStatus.RUNNING, filePath = "/stuck")
        stuck.startedAt = Instant.now().minusSeconds(600)
        taskRepository.save(stuck)
        val normal = TaskModel(type = TaskType.VALIDATION, status = TaskStatus.RUNNING, filePath = "/normal")
        normal.startedAt = Instant.now()
        taskRepository.save(normal)
        val requeued = taskRepository.requeueStuckTasks(Instant.now().minusSeconds(300))
        assertThat(requeued).isEqualTo(1)
        val changed = taskRepository.findById(stuck.id!!).get()
        assertThat(changed.status).isEqualTo(TaskStatus.QUEUED)
    }

    @Test
    fun testCreateTaskThroughService() {
        val request = CreateTaskRequest(TaskType.TRANSFORM, "/file", "meta", 7)
        val task = taskService.createTask(request)
        assertThat(task.status).isEqualTo(TaskStatus.CREATED)
        assertThat(task.priority).isEqualTo(7)
        assertThat(task.filePath).isEqualTo("/file")
        val saved = taskRepository.findById(task.id!!).get()
        assertThat(saved.metadata).isEqualTo("meta")
    }

    @Test
    fun testGetTask() {
        val task = taskRepository.save(TaskModel(type = TaskType.IMPORT, status = TaskStatus.CREATED, filePath = "/x"))
        val found = taskService.getTask(task.id!!)
        assertThat(found.id).isEqualTo(task.id)
        assertThat(found.status).isEqualTo(TaskStatus.CREATED)
    }

    @Test
    fun testListTasksWithFilters() {
        val t1 = taskRepository.save(TaskModel(type = TaskType.EXPORT, status = TaskStatus.SUCCEEDED, filePath = "/a", createdAt = Instant.now().minusSeconds(3600)))
        taskRepository.save(TaskModel(type = TaskType.EXPORT, status = TaskStatus.FAILED, filePath = "/b", createdAt = Instant.now()))
        val filter = TaskFilter(status = TaskStatus.SUCCEEDED, createdAfter = Instant.now().minusSeconds(7200))
        val page = taskService.getTasks(filter, PageRequest.of(0, 10))
        assertThat(page.content).hasSize(1)
        assertThat(page.content[0].id).isEqualTo(t1.id)
    }

    @Test
    fun testCancelTask() {
        val task = taskRepository.save(TaskModel(type = TaskType.TRANSFORM, status = TaskStatus.QUEUED, filePath = "/c"))
        val cancelled = taskService.cancelTask(task.id!!)
        assertThat(cancelled.status).isEqualTo(TaskStatus.CANCELLED)
        val updated = taskRepository.findById(task.id!!).get()
        assertThat(updated.status).isEqualTo(TaskStatus.CANCELLED)
    }

    @Test
    fun testCannotCancelFinishedTask() {
        val task = taskRepository.save(TaskModel(type = TaskType.TRANSFORM, status = TaskStatus.SUCCEEDED, filePath = "/d"))
        org.junit.jupiter.api.assertThrows<IllegalStateException> {
            taskService.cancelTask(task.id!!)
        }
    }

    @Test
    fun testPriorityOrder() {
        val high = taskRepository.save(TaskModel(type = TaskType.TRANSFORM, status = TaskStatus.QUEUED, filePath = "/high", priority = 100))
        val low = taskRepository.save(TaskModel(type = TaskType.TRANSFORM, status = TaskStatus.QUEUED, filePath = "/low", priority = 1))
        val next = taskRepository.findNextTasks(listOf(TaskStatus.QUEUED), PageRequest.of(0, 10))
        assertThat(next.first().id).isEqualTo(high.id)
    }
}