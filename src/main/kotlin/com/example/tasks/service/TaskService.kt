package com.example.tasks.service

import com.example.tasks.dto.CreateTaskRequest
import com.example.tasks.dto.PageResponse
import com.example.tasks.dto.TaskResponse
import com.example.tasks.dto.UpdateStatusRequest
import com.example.tasks.exception.TaskNotFoundException
import com.example.tasks.model.Task
import com.example.tasks.model.TaskStatus
import com.example.tasks.repository.TaskRepository
import org.springframework.stereotype.Service
import reactor.core.publisher.Mono
import reactor.core.scheduler.Schedulers
import java.time.LocalDateTime

@Service
class TaskService(private val taskRepository: TaskRepository) {

    fun createTask(request: CreateTaskRequest): Mono<TaskResponse> {
        val now = LocalDateTime.now()
        val task = Task(
            title = request.title,
            description = request.description,
            status = TaskStatus.NEW,
            createdAt = now,
            updatedAt = now
        )
        return Mono.fromCallable { taskRepository.save(task) }
            .subscribeOn(Schedulers.boundedElastic())
            .map { it.toResponse() }
    }

    fun getTaskById(id: Long): Mono<TaskResponse> =
        Mono.fromCallable { taskRepository.findById(id) }
            .subscribeOn(Schedulers.boundedElastic())
            .switchIfEmpty(Mono.error(TaskNotFoundException(id)))
            .map { it!!.toResponse() }

    fun getTasks(page: Int, size: Int, status: TaskStatus?): Mono<PageResponse<TaskResponse>> =
        Mono.fromCallable {
            val tasks = taskRepository.findAll(page, size, status)
            val total = taskRepository.count(status)
            val totalPages = if (total == 0L) 0 else ((total + size - 1) / size).toInt()
            PageResponse(
                content = tasks.map { it.toResponse() },
                page = page,
                size = size,
                totalElements = total,
                totalPages = totalPages
            )
        }.subscribeOn(Schedulers.boundedElastic())

    fun updateStatus(id: Long, request: UpdateStatusRequest): Mono<TaskResponse> =
        Mono.fromCallable { taskRepository.updateStatus(id, request.status) }
            .subscribeOn(Schedulers.boundedElastic())
            .switchIfEmpty(Mono.error(TaskNotFoundException(id)))
            .map { it!!.toResponse() }

    fun deleteTask(id: Long): Mono<Void> =
        Mono.fromCallable { taskRepository.deleteById(id) }
            .subscribeOn(Schedulers.boundedElastic())
            .flatMap { deleted ->
                if (deleted) Mono.empty()
                else Mono.error(TaskNotFoundException(id))
            }
}

private fun Task.toResponse() = TaskResponse(
    id = id,
    title = title,
    description = description,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt
)
