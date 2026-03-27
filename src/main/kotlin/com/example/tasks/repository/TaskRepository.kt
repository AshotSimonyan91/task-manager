package com.example.tasks.repository

import com.example.tasks.model.Task
import com.example.tasks.model.TaskStatus
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.jdbc.support.GeneratedKeyHolder
import org.springframework.stereotype.Repository
import java.time.LocalDateTime

@Repository
class TaskRepository(private val jdbcClient: JdbcClient) {

    private val rowMapper = { rs: java.sql.ResultSet, _: Int ->
        Task(
            id = rs.getLong("id"),
            title = rs.getString("title"),
            description = rs.getString("description"),
            status = TaskStatus.valueOf(rs.getString("status")),
            createdAt = rs.getTimestamp("created_at").toLocalDateTime(),
            updatedAt = rs.getTimestamp("updated_at").toLocalDateTime()
        )
    }

    fun save(task: Task): Task {
        val keyHolder = GeneratedKeyHolder()
        jdbcClient.sql(
            """
            INSERT INTO tasks (title, description, status, created_at, updated_at)
            VALUES (:title, :description, :status, :createdAt, :updatedAt)
            """
        )
            .param("title", task.title)
            .param("description", task.description)
            .param("status", task.status.name)
            .param("createdAt", task.createdAt)
            .param("updatedAt", task.updatedAt)
            .update(keyHolder)

        return task.copy(id = keyHolder.key!!.toLong())
    }

    fun findById(id: Long): Task? =
        jdbcClient.sql("SELECT * FROM tasks WHERE id = :id")
            .param("id", id)
            .query(rowMapper)
            .optional()
            .orElse(null)

    fun findAll(page: Int, size: Int, status: TaskStatus?): List<Task> {
        val offset = page * size
        return if (status != null) {
            jdbcClient.sql(
                """
                SELECT * FROM tasks
                WHERE status = :status
                ORDER BY created_at DESC
                LIMIT :size OFFSET :offset
                """
            )
                .param("status", status.name)
                .param("size", size)
                .param("offset", offset)
                .query(rowMapper)
                .list()
        } else {
            jdbcClient.sql(
                """
                SELECT * FROM tasks
                ORDER BY created_at DESC
                LIMIT :size OFFSET :offset
                """
            )
                .param("size", size)
                .param("offset", offset)
                .query(rowMapper)
                .list()
        }
    }

    fun count(status: TaskStatus?): Long =
        if (status != null) {
            jdbcClient.sql("SELECT COUNT(*) FROM tasks WHERE status = :status")
                .param("status", status.name)
                .query(Long::class.java)
                .single()
        } else {
            jdbcClient.sql("SELECT COUNT(*) FROM tasks")
                .query(Long::class.java)
                .single()
        }

    fun updateStatus(id: Long, status: TaskStatus): Task? {
        val updatedRows = jdbcClient.sql(
            """
            UPDATE tasks
            SET status = :status, updated_at = :updatedAt
            WHERE id = :id
            """
        )
            .param("status", status.name)
            .param("updatedAt", LocalDateTime.now())
            .param("id", id)
            .update()

        return if (updatedRows > 0) findById(id) else null
    }

    fun deleteById(id: Long): Boolean =
        jdbcClient.sql("DELETE FROM tasks WHERE id = :id")
            .param("id", id)
            .update() > 0
}
