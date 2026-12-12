
package com.example.taskmanagement.service;

import com.example.taskmanagement.dto.TaskRequest;
import com.example.taskmanagement.dto.TaskResponse;
import com.example.taskmanagement.entity.Task;
import com.example.taskmanagement.entity.TaskStatus;
import com.example.taskmanagement.entity.User;
import com.example.taskmanagement.exception.ResourceNotFoundException;
import com.example.taskmanagement.mapper.TaskMapper;
import com.example.taskmanagement.repository.TaskRepository;
import com.example.taskmanagement.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TaskMapper taskMapper;

    @InjectMocks
    private TaskServiceImpl taskService;

    private User sampleUser;
    private Task sampleTask;

    @BeforeEach
    void setUp() {

        sampleUser = new User();
        sampleUser.setId(1L);
        sampleUser.setName("Alice Johnson");
        sampleUser.setEmail("alice@example.com");

        sampleTask = new Task();
        sampleTask.setId(10L);
        sampleTask.setTitle("Build REST API");
        sampleTask.setDescription("Implement endpoints");
        sampleTask.setStatus(TaskStatus.TODO);
        sampleTask.setDueDate(LocalDate.of(2026, 12, 20));
        sampleTask.setCreatedAt(LocalDateTime.now());
        sampleTask.setUser(sampleUser);

        // Configure mocked mapper
        lenient().when(taskMapper.toResponse(any(Task.class)))
                .thenAnswer(invocation -> {

                    Task task = invocation.getArgument(0);

                    Long userId = task.getUser() != null
                            ? task.getUser().getId() : null;

                    String userName = task.getUser() != null
                            ? task.getUser().getName() : null;

                    return new TaskResponse(
                            task.getId(),
                            task.getTitle(),
                            task.getDescription(),
                            task.getStatus(),
                            task.getDueDate(),
                            task.getCreatedAt(),
                            userId,
                            userName
                    );
                });
    }

    @Test
    void createTask_Success_DefaultsStatusToTodoWhenNull() {

        TaskRequest request = new TaskRequest();
        request.setTitle("Build REST API");
        request.setDescription("Implement endpoints");
        request.setStatus(null);
        request.setDueDate(LocalDate.of(2026, 12, 20));
        request.setUserId(1L);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(sampleUser));

        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponse response = taskService.createTask(request);

        assertNotNull(response);
        //assertEquals(10L, response.getId());
        assertEquals("Build REST API", response.getTitle());
        assertEquals(TaskStatus.TODO, response.getStatus());
        assertEquals(1L, response.getUserId());
        assertEquals("Alice Johnson", response.getUserName());
    }

    @Test
    void createTask_UserNotFound_ThrowsException() {

        TaskRequest request = new TaskRequest();
        request.setTitle("Build REST API");
        request.setUserId(99L);

        when(userRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.createTask(request)
        );

        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void getAllTasks_HandlesUnassignedTasksSafely() {

        Task unassignedTask = new Task();
        unassignedTask.setId(12L);
        unassignedTask.setTitle("Orphan TODO Task");
        unassignedTask.setStatus(TaskStatus.TODO);
        unassignedTask.setUser(null);

        when(taskRepository.findAll())
                .thenReturn(List.of(sampleTask, unassignedTask));

        List<TaskResponse> responses = taskService.getAllTasks();

        assertEquals(2, responses.size());
        assertEquals(1L, responses.get(0).getUserId());
        assertNull(responses.get(1).getUserId());
        assertNull(responses.get(1).getUserName());
    }

    @Test
    void getTaskById_Found_ReturnsTask() {

        when(taskRepository.findById(10L))
                .thenReturn(Optional.of(sampleTask));

        TaskResponse response = taskService.getTaskById(10L);

        assertEquals(10L, response.getId());
        assertEquals("Build REST API", response.getTitle());
    }

    @Test
    void getTaskById_NotFound_ThrowsException() {

        when(taskRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.getTaskById(99L)
        );
    }

    @Test
    void updateTask_Success() {

        TaskRequest request = new TaskRequest();
        request.setTitle("Updated API Task");
        request.setDescription("Updated desc");
        request.setStatus(TaskStatus.IN_PROGRESS);
        request.setUserId(1L);

        when(taskRepository.findById(10L))
                .thenReturn(Optional.of(sampleTask));

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(sampleUser));

        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponse response = taskService.updateTask(10L, request);

        assertEquals("Updated API Task", response.getTitle());
        assertEquals(TaskStatus.IN_PROGRESS, response.getStatus());
    }

    @Test
    void updateTaskStatus_Success() {

        when(taskRepository.findById(10L))
                .thenReturn(Optional.of(sampleTask));

        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponse response = taskService.updateTaskStatus(
                10L, TaskStatus.DONE
        );

        assertEquals(TaskStatus.DONE, response.getStatus());
    }

    @Test
    void deleteTask_Success() {

        when(taskRepository.findById(10L))
                .thenReturn(Optional.of(sampleTask));

        taskService.deleteTask(10L);

        verify(taskRepository).delete(sampleTask);
    }

    @Test
    void searchTasks_ByStatusAndUserId() {

        when(userRepository.existsById(1L)).thenReturn(true);

        when(taskRepository.findByStatusAndUserId(
                TaskStatus.TODO, 1L))
                .thenReturn(List.of(sampleTask));

        List<TaskResponse> results =
                taskService.searchTasks(TaskStatus.TODO, 1L);

        assertEquals(1, results.size());

        verify(taskRepository)
                .findByStatusAndUserId(TaskStatus.TODO, 1L);
    }

    @Test
    void searchTasks_ByStatusOnly() {

        when(taskRepository.findByStatus(TaskStatus.TODO))
                .thenReturn(List.of(sampleTask));

        List<TaskResponse> results =
                taskService.searchTasks(TaskStatus.TODO, null);

        assertEquals(1, results.size());

        verify(taskRepository).findByStatus(TaskStatus.TODO);
    }

    @Test
    void searchTasks_ByUserIdOnly() {

        when(userRepository.existsById(1L)).thenReturn(true);

        when(taskRepository.findByUserId(1L))
                .thenReturn(List.of(sampleTask));

        List<TaskResponse> results =
                taskService.searchTasks(null, 1L);

        assertEquals(1, results.size());

        verify(taskRepository).findByUserId(1L);
    }

    @Test
    void searchTasks_InvalidUserId_ThrowsException() {

        when(userRepository.existsById(99L)).thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.searchTasks(null, 99L)
        );
    }

    @Test
    void searchTasks_NoFilters_ReturnsAll() {

        when(taskRepository.findAll())
                .thenReturn(List.of(sampleTask));

        List<TaskResponse> results =
                taskService.searchTasks(null, null);

        assertEquals(1, results.size());

        verify(taskRepository).findAll();
    }
}
