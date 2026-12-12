
package com.example.taskmanagement.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UserEntityTest {

    @Test
    void userConstructor_ShouldInitializeEmptyTaskList() {

        User user = new User();

        assertNull(user.getId());
        assertNull(user.getName());
        assertNull(user.getEmail());
        assertNull(user.getCreatedAt());
        assertNotNull(user.getTasks());
        assertTrue(user.getTasks().isEmpty());
    }

    @Test
    void userGettersAndSetters_ShouldWorkCorrectly() {

        User user = new User();

        LocalDateTime createdAt = LocalDateTime.now();

        user.setId(1L);
        user.setName("Aravind");
        user.setEmail("aravind@example.com");
        user.setCreatedAt(createdAt);

        List<Task> tasks = new ArrayList<>();
        user.setTasks(tasks);

        assertEquals(1L, user.getId());
        assertEquals("Aravind", user.getName());
        assertEquals("aravind@example.com", user.getEmail());
        assertEquals(createdAt, user.getCreatedAt());
        assertSame(tasks, user.getTasks());
    }

    @Test
    void onCreate_ShouldAutomaticallySetCreatedAt() {

        User user = new User();

        assertNull(user.getCreatedAt());

        user.onCreate();

        assertNotNull(user.getCreatedAt());
    }
}
