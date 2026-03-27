package com.example.tasks.controller

import com.example.tasks.dto.CreateTaskRequest
import com.example.tasks.dto.PageResponse
import com.example.tasks.dto.TaskResponse
import com.example.tasks.dto.UpdateStatusRequest
import com.example.tasks.model.TaskStatus
import com.example.tasks.service.TaskService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import reactor.core.publisher.Mono

@RestController
@RequestMapping("/api/tasks")
@Validated
class TaskController(private val taskService: TaskService) {

    @PostMapping
    fun createTask(
        @Valid @RequestBody request: CreateTaskRequest
    ): Mono<ResponseEntity<TaskResponse>> =
        taskService.createTask(request)
            .map { ResponseEntity.status(HttpStatus.CREATED).body(it) }

    @GetMapping
    fun getTasks(
        @RequestParam page: Int,
        @RequestParam size: Int,
        @RequestParam(required = false) status: TaskStatus?
    ): Mono<ResponseEntity<PageResponse<TaskResponse>>> =
        taskService.getTasks(page, size, status)
            .map { ResponseEntity.ok(it) }

    @GetMapping("/{id}")
    fun getTaskById(
        @PathVariable id: Long
    ): Mono<ResponseEntity<TaskResponse>> =
        taskService.getTaskById(id)
            .map { ResponseEntity.ok(it) }

    @PatchMapping("/{id}/status")
    fun updateStatus(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateStatusRequest
    ): Mono<ResponseEntity<TaskResponse>> =
        taskService.updateStatus(id, request)
            .map { ResponseEntity.ok(it) }

    @DeleteMapping("/{id}")
    fun deleteTask(
        @PathVariable id: Long
    ): Mono<ResponseEntity<Void>> =
        taskService.deleteTask(id)
            .thenReturn(ResponseEntity.noContent().build<Void>())
}
