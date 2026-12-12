
package com.example.taskmanagement.integration;

import com.example.taskmanagement.entity.TaskStatus;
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
class UserIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TaskRepository taskRepository;

    private String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }

    private String createUser(String name, String email) throws Exception {
        String requestBody = """
                {
                    "name": "%s",
                    "email": "%s"
                }
                """.formatted(name, email);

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

    // 1. CREATE USER
    @Test
    void createUser_ShouldSaveUserInDatabase() throws Exception {

        String email = uniqueEmail();

        String requestBody = """
                {
                    "name": "Integration User",
                    "email": "%s"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("Integration User"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.createdAt").exists());

        assertTrue(userRepository.existsByEmailIgnoreCase(email));
    }

    // 2. GET ALL USERS
    @Test
    void getAllUsers_ShouldReturnUsers() throws Exception {

        createUser("User One", uniqueEmail());

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").exists());
    }

    // 3. GET USER BY ID
    @Test
    void getUserById_ShouldReturnUser() throws Exception {

        String email = uniqueEmail();
        String response = createUser("Test User", email);
        Long id = extractId(response);

        mockMvc.perform(get("/api/users/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Test User"))
                .andExpect(jsonPath("$.email").value(email));
    }

    // 4. GET NON-EXISTENT USER
    @Test
    void getUserById_ShouldReturn404_WhenUserDoesNotExist() throws Exception {

        mockMvc.perform(get("/api/users/{id}", 999999L))
                .andExpect(status().isNotFound());
    }

    // 5. UPDATE USER
    @Test
    void updateUser_ShouldUpdateExistingUser() throws Exception {

        String response = createUser("Old Name", uniqueEmail());
        Long id = extractId(response);

        String newEmail = uniqueEmail();

        String requestBody = """
                {
                    "name": "Updated Name",
                    "email": "%s"
                }
                """.formatted(newEmail);

        mockMvc.perform(put("/api/users/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Name"))
                .andExpect(jsonPath("$.email").value(newEmail));

        assertTrue(userRepository.existsByEmailIgnoreCase(newEmail));
    }

    // 6. UPDATE NON-EXISTENT USER
    @Test
    void updateUser_ShouldReturn404_WhenUserDoesNotExist() throws Exception {

        String requestBody = """
                {
                    "name": "Updated User",
                    "email": "updated@example.com"
                }
                """;

        mockMvc.perform(put("/api/users/{id}", 999999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isNotFound());
    }

    // 7. DUPLICATE EMAIL
    @Test
    void createUser_ShouldReturn409_WhenEmailAlreadyExists() throws Exception {

        String email = uniqueEmail();

        createUser("First User", email);

        String requestBody = """
                {
                    "name": "Second User",
                    "email": "%s"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isConflict());
    }

    // 8. INVALID USER DATA
    @Test
    void createUser_ShouldReturn400_WhenRequestIsInvalid() throws Exception {

        String requestBody = """
                {
                    "name": "",
                    "email": "invalid-email"
                }
                """;

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());
    }

    // 9. DELETE USER
    @Test
    void deleteUser_ShouldDeleteUser() throws Exception {

        String response = createUser("Delete User", uniqueEmail());
        Long id = extractId(response);

        mockMvc.perform(delete("/api/users/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").exists());

        assertFalse(userRepository.existsById(id));
    }

    // 10. DELETE NON-EXISTENT USER
    @Test
    void deleteUser_ShouldReturn404_WhenUserDoesNotExist() throws Exception {

        mockMvc.perform(delete("/api/users/{id}", 999999L))
                .andExpect(status().isNotFound());
    }

    // 11. DELETE USER HAVING IN_PROGRESS TASK
    @Test
    void deleteUser_ShouldReturn409_WhenUserHasInProgressTask() throws Exception {

        String userResponse = createUser("Task Owner", uniqueEmail());
        Long userId = extractId(userResponse);

        String taskRequest = """
                {
                    "title": "Active Task",
                    "description": "Task in progress",
                    "status": "IN_PROGRESS",
                    "userId": %d
                }
                """.formatted(userId);

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(taskRequest))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/users/{id}", userId))
                .andExpect(status().isConflict());

        assertTrue(userRepository.existsById(userId));
    }

    // 12. DELETE USER WITH TODO AND DONE TASKS
    // TODO tasks should become unassigned.
    // DONE tasks should be deleted.
    @Test
    void deleteUser_ShouldUnassignTodoAndDeleteDoneTasks() throws Exception {

        String userResponse = createUser("Cleanup User", uniqueEmail());
        Long userId = extractId(userResponse);

        String todoRequest = """
                {
                    "title": "Todo Task",
                    "description": "Keep this task",
                    "status": "TODO",
                    "userId": %d
                }
                """.formatted(userId);

        String doneRequest = """
                {
                    "title": "Done Task",
                    "description": "Delete this task",
                    "status": "DONE",
                    "userId": %d
                }
                """.formatted(userId);

        String todoResponse = mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(todoRequest))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String doneResponse = mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(doneRequest))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long todoId = extractId(todoResponse);
        Long doneId = extractId(doneResponse);

        mockMvc.perform(delete("/api/users/{id}", userId))
                .andExpect(status().isOk());

        assertFalse(userRepository.existsById(userId));

        mockMvc.perform(get("/api/tasks/{id}", todoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").doesNotExist());

        mockMvc.perform(get("/api/tasks/{id}", doneId))
                .andExpect(status().isNotFound());
    }

    // 13. GET TASKS BELONGING TO A USER
    @Test
    void getUserTasks_ShouldReturnTasksForUser() throws Exception {

        String userResponse = createUser("Task User", uniqueEmail());
        Long userId = extractId(userResponse);

        String taskRequest = """
                {
                    "title": "User Task",
                    "description": "Integration testing",
                    "status": "TODO",
                    "userId": %d
                }
                """.formatted(userId);

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(taskRequest))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/users/{id}/tasks", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].title").value("User Task"))
                .andExpect(jsonPath("$[0].userId").value(userId));
    }

    // 14. GET TASKS FOR NON-EXISTENT USER
    @Test
    void getUserTasks_ShouldReturn404_WhenUserDoesNotExist() throws Exception {

        mockMvc.perform(get("/api/users/{id}/tasks", 999999L))
                .andExpect(status().isNotFound());
    }
}
