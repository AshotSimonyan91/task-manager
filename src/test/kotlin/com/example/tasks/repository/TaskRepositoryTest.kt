package com.example.tasks.repository

import com.example.tasks.model.Task
import com.example.tasks.model.TaskStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@Import(TaskRepository::class)
@Transactional
class TaskRepositoryTest {

    @Autowired
    private lateinit var taskRepository: TaskRepository

    private fun newTask(
        title: String = "Test Task",
        description: String? = "Test description",
        status: TaskStatus = TaskStatus.NEW
    ) = Task(
        title = title,
        description = description,
        status = status,
        createdAt = LocalDateTime.now(),
        updatedAt = LocalDateTime.now()
    )

    @Test
    fun `save - should persist task and return with generated id`() {
        val saved = taskRepository.save(newTask())

        assertTrue(saved.id > 0)
        assertEquals("Test Task", saved.title)
        assertEquals("Test description", saved.description)
        assertEquals(TaskStatus.NEW, saved.status)
    }

    @Test
    fun `save - should persist task without description`() {
        val saved = taskRepository.save(newTask(description = null))

        assertTrue(saved.id > 0)
        assertNull(saved.description)
    }

    @Test
    fun `findById - should return task when it exists`() {
        val saved = taskRepository.save(newTask())

        val found = taskRepository.findById(saved.id)

        assertNotNull(found)
        assertEquals(saved.id, found!!.id)
        assertEquals(saved.title, found.title)
        assertEquals(saved.status, found.status)
    }

    @Test
    fun `findById - should return null when task does not exist`() {
        val result = taskRepository.findById(999L)
        assertNull(result)
    }

    @Test
    fun `findAll - should return tasks sorted by createdAt DESC`() {
        taskRepository.save(newTask(title = "First"))
        Thread.sleep(5)
        taskRepository.save(newTask(title = "Second"))

        val results = taskRepository.findAll(page = 0, size = 10, status = null)

        assertEquals(2, results.size)
        assertEquals("Second", results[0].title)
        assertEquals("First", results[1].title)
    }

    @Test
    fun `findAll - should apply pagination correctly`() {
        repeat(5) { taskRepository.save(newTask(title = "Task $it")) }

        val page0 = taskRepository.findAll(page = 0, size = 2, status = null)
        val page1 = taskRepository.findAll(page = 1, size = 2, status = null)
        val page2 = taskRepository.findAll(page = 2, size = 2, status = null)

        assertEquals(2, page0.size)
        assertEquals(2, page1.size)
        assertEquals(1, page2.size)
    }

    @Test
    fun `findAll - should filter by status`() {
        taskRepository.save(newTask(status = TaskStatus.NEW))
        taskRepository.save(newTask(status = TaskStatus.DONE))
        taskRepository.save(newTask(status = TaskStatus.DONE))

        val done = taskRepository.findAll(page = 0, size = 10, status = TaskStatus.DONE)
        val new = taskRepository.findAll(page = 0, size = 10, status = TaskStatus.NEW)

        assertEquals(2, done.size)
        assertEquals(1, new.size)
        assertTrue(done.all { it.status == TaskStatus.DONE })
    }

    @Test
    fun `findAll - should return empty list when no tasks match filter`() {
        taskRepository.save(newTask(status = TaskStatus.NEW))

        val result = taskRepository.findAll(page = 0, size = 10, status = TaskStatus.CANCELLED)

        assertTrue(result.isEmpty())
    }

    @Test
    fun `count - should return total number of tasks`() {
        taskRepository.save(newTask())
        taskRepository.save(newTask())
        taskRepository.save(newTask())

        assertEquals(3L, taskRepository.count(null))
    }

    @Test
    fun `count - should count tasks filtered by status`() {
        taskRepository.save(newTask(status = TaskStatus.NEW))
        taskRepository.save(newTask(status = TaskStatus.NEW))
        taskRepository.save(newTask(status = TaskStatus.DONE))

        assertEquals(2L, taskRepository.count(TaskStatus.NEW))
        assertEquals(1L, taskRepository.count(TaskStatus.DONE))
        assertEquals(0L, taskRepository.count(TaskStatus.CANCELLED))
    }

    @Test
    fun `updateStatus - should update task status and return updated task`() {
        val saved = taskRepository.save(newTask(status = TaskStatus.NEW))
        Thread.sleep(5)

        val updated = taskRepository.updateStatus(saved.id, TaskStatus.IN_PROGRESS)

        assertNotNull(updated)
        assertEquals(TaskStatus.IN_PROGRESS, updated!!.status)
        assertTrue(updated.updatedAt >= saved.updatedAt)
    }

    @Test
    fun `updateStatus - should return null when task does not exist`() {
        val result = taskRepository.updateStatus(999L, TaskStatus.DONE)
        assertNull(result)
    }

    @Test
    fun `deleteById - should delete task and return true`() {
        val saved = taskRepository.save(newTask())

        val deleted = taskRepository.deleteById(saved.id)

        assertTrue(deleted)
        assertNull(taskRepository.findById(saved.id))
    }

    @Test
    fun `deleteById - should return false when task does not exist`() {
        val result = taskRepository.deleteById(999L)
        assertFalse(result)
    }
}
