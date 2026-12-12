
package com.example.taskmanagement.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class TaskEntityTest {

    @Test
    void taskConstructor_ShouldInitializeFieldsCorrectly() {

        Task task = new Task();

        assertNull(task.getId());
        assertNull(task.getTitle());
        assertNull(task.getDescription());
        assertNull(task.getStatus());
        assertNull(task.getDueDate());
        assertNull(task.getCreatedAt());
        assertNull(task.getUser());
    }

    @Test
    void taskGettersAndSetters_ShouldWorkCorrectly() {

        Task task = new Task();

        LocalDate dueDate = LocalDate.of(2027, 1, 15);
        LocalDateTime createdAt = LocalDateTime.now();

        User user = new User();
        user.setId(1L);
        user.setName("Test User");

        task.setId(1L);
        task.setTitle("Integration Testing");
        task.setDescription("Testing Task Entity");
        task.setStatus(TaskStatus.IN_PROGRESS);
        task.setDueDate(dueDate);
        task.setCreatedAt(createdAt);
        task.setUser(user);

        assertEquals(1L, task.getId());
        assertEquals("Integration Testing", task.getTitle());
        assertEquals("Testing Task Entity", task.getDescription());
        assertEquals(TaskStatus.IN_PROGRESS, task.getStatus());
        assertEquals(dueDate, task.getDueDate());
        assertEquals(createdAt, task.getCreatedAt());
        assertSame(user, task.getUser());
    }

    // BRANCH 1: Status is NULL
    @Test
    void onCreate_ShouldSetTodo_WhenStatusIsNull() {

        Task task = new Task();

        task.setStatus(null);

        task.onCreate();

        assertEquals(TaskStatus.TODO, task.getStatus());
        assertNotNull(task.getCreatedAt());
    }

    // BRANCH 2: Status is NOT NULL
    @Test
    void onCreate_ShouldKeepExistingStatus_WhenStatusIsNotNull() {

        Task task = new Task();

        task.setStatus(TaskStatus.IN_PROGRESS);

        task.onCreate();

        assertEquals(TaskStatus.IN_PROGRESS, task.getStatus());
        assertNotNull(task.getCreatedAt());
    }

    @Test
    void setUser_ShouldAllowNullUser() {

        Task task = new Task();

        task.setUser(null);

        assertNull(task.getUser());
    }
}
