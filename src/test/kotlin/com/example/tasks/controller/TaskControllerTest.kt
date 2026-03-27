package com.example.tasks.controller

import com.example.tasks.dto.CreateTaskRequest
import com.example.tasks.dto.PageResponse
import com.example.tasks.dto.TaskResponse
import com.example.tasks.dto.UpdateStatusRequest
import com.example.tasks.exception.GlobalExceptionHandler
import com.example.tasks.exception.TaskNotFoundException
import com.example.tasks.model.TaskStatus
import com.example.tasks.service.TaskService
import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.WebTestClient
import reactor.core.publisher.Mono
import java.time.LocalDateTime

@WebFluxTest(TaskController::class)
@Import(GlobalExceptionHandler::class)
class TaskControllerTest {

    @Autowired
    private lateinit var webTestClient: WebTestClient

    @MockkBean
    private lateinit var taskService: TaskService

    private fun taskResponse(
        id: Long = 1L,
        title: String = "Test Task",
        status: TaskStatus = TaskStatus.NEW
    ) = TaskResponse(
        id = id,
        title = title,
        description = "Desc",
        status = status,
        createdAt = LocalDateTime.of(2026, 3, 26, 12, 0),
        updatedAt = LocalDateTime.of(2026, 3, 26, 12, 0)
    )

    @Test
    fun `POST api-tasks - should return 201 with created task`() {
        every { taskService.createTask(any()) } returns Mono.just(taskResponse())

        webTestClient.post()
            .uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{"title":"Test Task","description":"Desc"}""")
            .exchange()
            .expectStatus().isCreated
            .expectBody()
            .jsonPath("$.id").isEqualTo(1)
            .jsonPath("$.title").isEqualTo("Test Task")
            .jsonPath("$.status").isEqualTo("NEW")
    }

    @Test
    fun `POST api-tasks - should return 400 when title is blank`() {
        webTestClient.post()
            .uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{"title":""}""")
            .exchange()
            .expectStatus().isBadRequest
            .expectBody()
            .jsonPath("$.message").isEqualTo("Validation failed")
    }

    @Test
    fun `POST api-tasks - should return 400 when title is too short`() {
        webTestClient.post()
            .uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{"title":"ab"}""")
            .exchange()
            .expectStatus().isBadRequest
            .expectBody()
            .jsonPath("$.message").isEqualTo("Validation failed")
    }

    @Test
    fun `POST api-tasks - should return 400 when title is too long`() {
        val longTitle = "a".repeat(101)
        webTestClient.post()
            .uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{"title":"$longTitle"}""")
            .exchange()
            .expectStatus().isBadRequest
    }

    @Test
    fun `GET api-tasks - should return 200 with paged response`() {
        val page = PageResponse(
            content = listOf(taskResponse()),
            page = 0,
            size = 10,
            totalElements = 1L,
            totalPages = 1
        )
        every { taskService.getTasks(0, 10, null) } returns Mono.just(page)

        webTestClient.get()
            .uri("/api/tasks?page=0&size=10")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.content[0].id").isEqualTo(1)
            .jsonPath("$.totalElements").isEqualTo(1)
            .jsonPath("$.page").isEqualTo(0)
            .jsonPath("$.totalPages").isEqualTo(1)
    }

    @Test
    fun `GET api-tasks - should filter by status`() {
        val page = PageResponse(
            content = listOf(taskResponse(status = TaskStatus.DONE)),
            page = 0,
            size = 10,
            totalElements = 1L,
            totalPages = 1
        )
        every { taskService.getTasks(0, 10, TaskStatus.DONE) } returns Mono.just(page)

        webTestClient.get()
            .uri("/api/tasks?page=0&size=10&status=DONE")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.content[0].status").isEqualTo("DONE")
    }

    @Test
    fun `GET api-tasks-id - should return 200 when task exists`() {
        every { taskService.getTaskById(1L) } returns Mono.just(taskResponse())

        webTestClient.get()
            .uri("/api/tasks/1")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.id").isEqualTo(1)
            .jsonPath("$.title").isEqualTo("Test Task")
    }

    @Test
    fun `GET api-tasks-id - should return 404 when task not found`() {
        every { taskService.getTaskById(99L) } returns Mono.error(TaskNotFoundException(99L))

        webTestClient.get()
            .uri("/api/tasks/99")
            .exchange()
            .expectStatus().isNotFound
            .expectBody()
            .jsonPath("$.message").isEqualTo("Task with id 99 not found")
    }

    @Test
    fun `PATCH api-tasks-id-status - should return 200 with updated task`() {
        val updated = taskResponse(status = TaskStatus.DONE)
        every { taskService.updateStatus(1L, UpdateStatusRequest(TaskStatus.DONE)) } returns Mono.just(updated)

        webTestClient.patch()
            .uri("/api/tasks/1/status")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{"status":"DONE"}""")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.status").isEqualTo("DONE")
    }

    @Test
    fun `PATCH api-tasks-id-status - should return 404 when task not found`() {
        every { taskService.updateStatus(99L, any()) } returns Mono.error(TaskNotFoundException(99L))

        webTestClient.patch()
            .uri("/api/tasks/99/status")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{"status":"DONE"}""")
            .exchange()
            .expectStatus().isNotFound
    }

    @Test
    fun `DELETE api-tasks-id - should return 204 when task deleted`() {
        every { taskService.deleteTask(1L) } returns Mono.empty()

        webTestClient.delete()
            .uri("/api/tasks/1")
            .exchange()
            .expectStatus().isNoContent
    }

    @Test
    fun `DELETE api-tasks-id - should return 404 when task not found`() {
        every { taskService.deleteTask(99L) } returns Mono.error(TaskNotFoundException(99L))

        webTestClient.delete()
            .uri("/api/tasks/99")
            .exchange()
            .expectStatus().isNotFound
    }
}
