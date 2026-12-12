
package com.example.taskmanagement.controller;

import com.example.taskmanagement.dto.TaskRequest;
import com.example.taskmanagement.dto.TaskResponse;
import com.example.taskmanagement.entity.TaskStatus;
import com.example.taskmanagement.exception.GlobalExceptionHandler;
import com.example.taskmanagement.service.TaskService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class TaskControllerTest {

    @Mock
    private TaskService taskService;

    @InjectMocks
    private TaskController taskController;

    private MockMvc mockMvc;
    private LocalValidatorFactoryBean validator;

    @BeforeEach
    void setUp() {

        validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders.standaloneSetup(taskController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    private TaskResponse sampleTask() {

        return new TaskResponse(
                1L,
                "Prepare report",
                "Monthly report",
                TaskStatus.TODO,
                LocalDate.of(2026, 12, 20),
                LocalDateTime.of(2026, 12, 10, 10, 0),
                10L,
                "Alex"
        );
    }

    @Test
    void createTask_Success() throws Exception {

        when(taskService.createTask(any(TaskRequest.class)))
                .thenReturn(sampleTask());

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Prepare report",
                                    "description": "Monthly report",
                                    "status": "TODO",
                                    "dueDate": "2026-12-20",
                                    "userId": 10
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Prepare report"));
    }

    @Test
    void createTask_InvalidRequest_ReturnsBadRequest() throws Exception {

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "",
                                    "description": "Monthly report",
                                    "status": "TODO",
                                    "dueDate": "2026-12-20",
                                    "userId": 10
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"));
    }

    @Test
    void getAllTasks_Success() throws Exception {

        when(taskService.getAllTasks())
                .thenReturn(List.of(sampleTask()));

        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].title").value("Prepare report"));
    }

    @Test
    void getTaskById_Success() throws Exception {

        when(taskService.getTaskById(1L))
                .thenReturn(sampleTask());

        mockMvc.perform(get("/api/tasks/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Prepare report"));
    }

    @Test
    void updateTask_Success() throws Exception {

        when(taskService.updateTask(eq(1L), any(TaskRequest.class)))
                .thenReturn(sampleTask());

        mockMvc.perform(put("/api/tasks/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Prepare report",
                                    "description": "Monthly report",
                                    "status": "TODO",
                                    "dueDate": "2026-12-20",
                                    "userId": 10
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void updateTaskStatus_Success() throws Exception {

        TaskResponse doneTask = new TaskResponse(
                1L,
                "Prepare report",
                "Monthly report",
                TaskStatus.DONE,
                LocalDate.of(2026, 12, 20),
                LocalDateTime.of(2026, 12, 10, 10, 0),
                10L,
                "Alex"
        );

        when(taskService.updateTaskStatus(1L, TaskStatus.DONE))
                .thenReturn(doneTask);

        mockMvc.perform(patch("/api/tasks/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "DONE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"));
    }

    @Test
    void updateTaskStatus_MissingStatus_ReturnsBadRequest() throws Exception {

        mockMvc.perform(patch("/api/tasks/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"));
    }

    @Test
    void deleteTask_Success() throws Exception {

        doNothing().when(taskService).deleteTask(1L);

        mockMvc.perform(delete("/api/tasks/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message")
                        .value("Task with ID 1 deleted successfully"));

        verify(taskService).deleteTask(1L);
    }

    @Test
    void searchTasks_NoFilters() throws Exception {

        when(taskService.searchTasks(null, null))
                .thenReturn(List.of(sampleTask()));

        mockMvc.perform(get("/api/tasks/search"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void searchTasks_ByStatus() throws Exception {

        when(taskService.searchTasks(TaskStatus.TODO, null))
                .thenReturn(List.of(sampleTask()));

        mockMvc.perform(get("/api/tasks/search")
                        .param("status", "TODO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("TODO"));
    }

    @Test
    void searchTasks_ByUserId() throws Exception {

        when(taskService.searchTasks(null, 10L))
                .thenReturn(List.of(sampleTask()));

        mockMvc.perform(get("/api/tasks/search")
                        .param("userId", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(10));
    }

    @Test
    void searchTasks_ByStatusAndUserId() throws Exception {

        when(taskService.searchTasks(TaskStatus.TODO, 10L))
                .thenReturn(List.of(sampleTask()));

        mockMvc.perform(get("/api/tasks/search")
                        .param("status", "TODO")
                        .param("userId", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }
}
