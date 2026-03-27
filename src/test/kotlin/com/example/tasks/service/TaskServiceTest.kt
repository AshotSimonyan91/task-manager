package com.example.tasks.service

import com.example.tasks.dto.CreateTaskRequest
import com.example.tasks.dto.UpdateStatusRequest
import com.example.tasks.exception.TaskNotFoundException
import com.example.tasks.model.Task
import com.example.tasks.model.TaskStatus
import com.example.tasks.repository.TaskRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import reactor.test.StepVerifier
import java.time.LocalDateTime

class TaskServiceTest {

    private val taskRepository: TaskRepository = mockk()
    private lateinit var taskService: TaskService

    @BeforeEach
    fun setUp() {
        taskService = TaskService(taskRepository)
    }

    private fun task(
        id: Long = 1L,
        title: String = "Test Task",
        description: String? = "Desc",
        status: TaskStatus = TaskStatus.NEW
    ) = Task(
        id = id,
        title = title,
        description = description,
        status = status,
        createdAt = LocalDateTime.of(2026, 3, 26, 12, 0),
        updatedAt = LocalDateTime.of(2026, 3, 26, 12, 0)
    )

    @Test
    fun `createTask - should save task and return response`() {
        val request = CreateTaskRequest(title = "Test Task", description = "Desc")
        val saved = task()

        every { taskRepository.save(any()) } returns saved

        StepVerifier.create(taskService.createTask(request))
            .assertNext { response ->
                assert(response.id == 1L)
                assert(response.title == "Test Task")
                assert(response.description == "Desc")
                assert(response.status == TaskStatus.NEW)
            }
            .verifyComplete()

        verify(exactly = 1) { taskRepository.save(any()) }
    }

    @Test
    fun `getTaskById - should return response when task exists`() {
        every { taskRepository.findById(1L) } returns task()

        StepVerifier.create(taskService.getTaskById(1L))
            .assertNext { response ->
                assert(response.id == 1L)
                assert(response.title == "Test Task")
            }
            .verifyComplete()
    }

    @Test
    fun `getTaskById - should emit TaskNotFoundException when task not found`() {
        every { taskRepository.findById(99L) } returns null

        StepVerifier.create(taskService.getTaskById(99L))
            .expectError(TaskNotFoundException::class.java)
            .verify()
    }

    @Test
    fun `getTasks - should return paged response without status filter`() {
        val tasks = listOf(task(id = 1L), task(id = 2L))
        every { taskRepository.findAll(0, 10, null) } returns tasks
        every { taskRepository.count(null) } returns 2L

        StepVerifier.create(taskService.getTasks(0, 10, null))
            .assertNext { page ->
                assert(page.content.size == 2)
                assert(page.page == 0)
                assert(page.size == 10)
                assert(page.totalElements == 2L)
                assert(page.totalPages == 1)
            }
            .verifyComplete()
    }

    @Test
    fun `getTasks - should filter by status`() {
        val tasks = listOf(task(status = TaskStatus.DONE))
        every { taskRepository.findAll(0, 10, TaskStatus.DONE) } returns tasks
        every { taskRepository.count(TaskStatus.DONE) } returns 1L

        StepVerifier.create(taskService.getTasks(0, 10, TaskStatus.DONE))
            .assertNext { page ->
                assert(page.content.size == 1)
                assert(page.content.first().status == TaskStatus.DONE)
                assert(page.totalElements == 1L)
                assert(page.totalPages == 1)
            }
            .verifyComplete()
    }

    @Test
    fun `getTasks - should compute totalPages correctly for multiple pages`() {
        val tasks = (1L..5L).map { task(id = it) }
        every { taskRepository.findAll(0, 5, null) } returns tasks
        every { taskRepository.count(null) } returns 11L

        StepVerifier.create(taskService.getTasks(0, 5, null))
            .assertNext { page ->
                assert(page.totalPages == 3)
            }
            .verifyComplete()
    }

    @Test
    fun `updateStatus - should update and return updated task`() {
        val updated = task(status = TaskStatus.DONE)
        every { taskRepository.updateStatus(1L, TaskStatus.DONE) } returns updated

        StepVerifier.create(taskService.updateStatus(1L, UpdateStatusRequest(TaskStatus.DONE)))
            .assertNext { response ->
                assert(response.id == 1L)
                assert(response.status == TaskStatus.DONE)
            }
            .verifyComplete()
    }

    @Test
    fun `updateStatus - should emit TaskNotFoundException when task not found`() {
        every { taskRepository.updateStatus(99L, TaskStatus.DONE) } returns null

        StepVerifier.create(taskService.updateStatus(99L, UpdateStatusRequest(TaskStatus.DONE)))
            .expectError(TaskNotFoundException::class.java)
            .verify()
    }

    @Test
    fun `deleteTask - should complete without error when task exists`() {
        every { taskRepository.deleteById(1L) } returns true

        StepVerifier.create(taskService.deleteTask(1L))
            .verifyComplete()

        verify(exactly = 1) { taskRepository.deleteById(1L) }
    }

    @Test
    fun `deleteTask - should emit TaskNotFoundException when task not found`() {
        every { taskRepository.deleteById(99L) } returns false

        StepVerifier.create(taskService.deleteTask(99L))
            .expectError(TaskNotFoundException::class.java)
            .verify()
    }
}
