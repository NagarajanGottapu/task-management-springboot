
package com.example.taskmanagement.integration;

import com.example.taskmanagement.repository.TaskRepository;
import com.example.taskmanagement.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@Transactional
class TaskIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private UserRepository userRepository;

    private String createUser() throws Exception {

        String email = "task-user-" + UUID.randomUUID() + "@example.com";

        String requestBody = """
                {
                    "name": "Task Owner",
                    "email": "%s"
                }
                """.formatted(email);

        return mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private Long extractId(String response) throws Exception {
        return new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(response)
                .get("id")
                .asLong();
    }

    private String createTaskRequest(Long userId) {

        return """
                {
                    "title": "Integration Task",
                    "description": "Testing task endpoint",
                    "status": "TODO",
                    "dueDate": "2027-01-15",
                    "userId": %d
                }
                """.formatted(userId);
    }

    private String createTask(Long userId) throws Exception {

        return mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createTaskRequest(userId)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    // 1. CREATE TASK
    @Test
    void createTask_ShouldSaveTaskInDatabase() throws Exception {

        Long userId = extractId(createUser());

        String requestBody = createTaskRequest(userId);

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.title").value("Integration Task"))
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.userId").value(userId))
                .andExpect(jsonPath("$.userName").value("Task Owner"));

        assertEquals(1, taskRepository.count());
    }

    // 2. DEFAULT STATUS SHOULD BE TODO
    @Test
    void createTask_ShouldDefaultStatusToTodo_WhenStatusIsMissing() throws Exception {

        Long userId = extractId(createUser());

        String requestBody = """
                {
                    "title": "Default Status Task",
                    "description": "Status is omitted",
                    "userId": %d
                }
                """.formatted(userId);

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("TODO"));
    }

    // 3. CREATE TASK WITH INVALID USER
    @Test
    void createTask_ShouldReturn404_WhenUserDoesNotExist() throws Exception {

        String requestBody = createTaskRequest(999999L);

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isNotFound());
    }

    // 4. INVALID TASK REQUEST
    @Test
    void createTask_ShouldReturn400_WhenRequestIsInvalid() throws Exception {

        String requestBody = """
                {
                    "title": "",
                    "description": "Invalid task",
                    "userId": null
                }
                """;

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());
    }

    // 5. GET ALL TASKS
    @Test
    void getAllTasks_ShouldReturnAllTasks() throws Exception {

        Long userId = extractId(createUser());
        createTask(userId);

        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].title").value("Integration Task"));
    }

    // 6. GET TASK BY ID
    @Test
    void getTaskById_ShouldReturnTask() throws Exception {

        Long userId = extractId(createUser());
        Long taskId = extractId(createTask(userId));

        mockMvc.perform(get("/api/tasks/{id}", taskId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(taskId))
                .andExpect(jsonPath("$.title").value("Integration Task"))
                .andExpect(jsonPath("$.userId").value(userId));
    }

    // 7. GET NON-EXISTENT TASK
    @Test
    void getTaskById_ShouldReturn404_WhenTaskDoesNotExist() throws Exception {

        mockMvc.perform(get("/api/tasks/{id}", 999999L))
                .andExpect(status().isNotFound());
    }

    // 8. UPDATE TASK
    @Test
    void updateTask_ShouldUpdateExistingTask() throws Exception {

        Long userId = extractId(createUser());
        Long taskId = extractId(createTask(userId));

        String requestBody = """
                {
                    "title": "Updated Task",
                    "description": "Updated description",
                    "status": "IN_PROGRESS",
                    "dueDate": "2027-02-20",
                    "userId": %d
                }
                """.formatted(userId);

        mockMvc.perform(put("/api/tasks/{id}", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated Task"))
                .andExpect(jsonPath("$.description").value("Updated description"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.dueDate").value("2027-02-20"));
    }


    @Test
    void updateTask_ShouldKeepExistingStatus_WhenStatusIsNull() throws Exception {

        Long userId = extractId(createUser());
        Long taskId = extractId(createTask(userId));

        String requestBody = """
            {
                "title": "Updated Task",
                "description": "Updated without status",
                "dueDate": "2027-02-20",
                "userId": %d
            }
            """.formatted(userId);

        mockMvc.perform(put("/api/tasks/{id}", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated Task"))
                .andExpect(jsonPath("$.status").value("TODO"));
    }

    // 9. UPDATE NON-EXISTENT TASK
    @Test
    void updateTask_ShouldReturn404_WhenTaskDoesNotExist() throws Exception {

        Long userId = extractId(createUser());

        mockMvc.perform(put("/api/tasks/{id}", 999999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createTaskRequest(userId)))
                .andExpect(status().isNotFound());
    }

    // 10. UPDATE TASK STATUS
    @Test
    void updateTaskStatus_ShouldChangeStatus() throws Exception {

        Long userId = extractId(createUser());
        Long taskId = extractId(createTask(userId));

        String requestBody = """
                {
                    "status": "DONE"
                }
                """;

        mockMvc.perform(patch("/api/tasks/{id}/status", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"));
    }

    // 11. UPDATE STATUS OF NON-EXISTENT TASK
    @Test
    void updateTaskStatus_ShouldReturn404_WhenTaskDoesNotExist() throws Exception {

        String requestBody = """
                {
                    "status": "DONE"
                }
                """;

        mockMvc.perform(patch("/api/tasks/{id}/status", 999999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isNotFound());
    }

    // 12. INVALID TASK STATUS
    @Test
    void updateTaskStatus_ShouldReturn400_WhenStatusIsInvalid() throws Exception {

        Long userId = extractId(createUser());
        Long taskId = extractId(createTask(userId));

        String requestBody = """
                {
                    "status": "INVALID_STATUS"
                }
                """;

        mockMvc.perform(patch("/api/tasks/{id}/status", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());
    }

    // 13. DELETE TASK
    @Test
    void deleteTask_ShouldDeleteTask() throws Exception {

        Long userId = extractId(createUser());
        Long taskId = extractId(createTask(userId));

        mockMvc.perform(delete("/api/tasks/{id}", taskId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").exists());

        assertFalse(taskRepository.existsById(taskId));
    }

    // 14. DELETE NON-EXISTENT TASK
    @Test
    void deleteTask_ShouldReturn404_WhenTaskDoesNotExist() throws Exception {

        mockMvc.perform(delete("/api/tasks/{id}", 999999L))
                .andExpect(status().isNotFound());
    }

    // 15. SEARCH TASKS BY STATUS
    @Test
    void searchTasks_ShouldFilterByStatus() throws Exception {

        Long userId = extractId(createUser());
        Long taskId = extractId(createTask(userId));

        mockMvc.perform(patch("/api/tasks/{id}/status", taskId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"status":"DONE"}
                        """));

        mockMvc.perform(get("/api/tasks/search")
                        .param("status", "DONE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("DONE"));
    }

    // 16. SEARCH TASKS BY USER ID
    @Test
    void searchTasks_ShouldFilterByUserId() throws Exception {

        Long userId = extractId(createUser());
        createTask(userId);

        mockMvc.perform(get("/api/tasks/search")
                        .param("userId", userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(userId));
    }

    // 17. SEARCH TASKS BY STATUS AND USER ID
    @Test
    void searchTasks_ShouldFilterByStatusAndUserId() throws Exception {

        Long userId = extractId(createUser());
        Long taskId = extractId(createTask(userId));

        mockMvc.perform(patch("/api/tasks/{id}/status", taskId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"status":"IN_PROGRESS"}
                        """));

        mockMvc.perform(get("/api/tasks/search")
                        .param("status", "IN_PROGRESS")
                        .param("userId", userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$[0].userId").value(userId));
    }

    // 18. SEARCH WITHOUT FILTERS
    @Test
    void searchTasks_ShouldReturnAllTasks_WhenNoFiltersAreProvided() throws Exception {

        Long userId = extractId(createUser());
        createTask(userId);

        mockMvc.perform(get("/api/tasks/search"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].title").value("Integration Task"));
    }

    // 19. SEARCH WITH NON-EXISTENT USER
    @Test
    void searchTasks_ShouldReturn404_WhenUserDoesNotExist() throws Exception {

        mockMvc.perform(get("/api/tasks/search")
                        .param("userId", "999999"))
                .andExpect(status().isNotFound());
    }

    // 20. SEARCH WITH INVALID STATUS
    @Test
    void searchTasks_ShouldReturn400_WhenStatusIsInvalid() throws Exception {

        mockMvc.perform(get("/api/tasks/search")
                        .param("status", "INVALID"))
                .andExpect(status().isBadRequest());
    }
}
