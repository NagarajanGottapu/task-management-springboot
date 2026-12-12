
package com.example.taskmanagement.service;

import com.example.taskmanagement.dto.UserRequest;
import com.example.taskmanagement.dto.UserResponse;
import com.example.taskmanagement.entity.Task;
import com.example.taskmanagement.entity.TaskStatus;
import com.example.taskmanagement.entity.User;
import com.example.taskmanagement.exception.BusinessRuleException;
import com.example.taskmanagement.exception.DuplicateResourceException;
import com.example.taskmanagement.exception.ResourceNotFoundException;
import com.example.taskmanagement.mapper.UserMapper;
import com.example.taskmanagement.repository.TaskRepository;
import com.example.taskmanagement.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserServiceImpl userService;

    private User sampleUser;

    @BeforeEach
    void setUp() {

        sampleUser = new User();
        sampleUser.setId(1L);
        sampleUser.setName("Alice Johnson");
        sampleUser.setEmail("alice@example.com");
        sampleUser.setCreatedAt(LocalDateTime.now());

        // Configure the mocked mapper
        lenient().when(userMapper.toResponse(any(User.class)))
                .thenAnswer(invocation -> {

                    User user = invocation.getArgument(0);

                    return new UserResponse(
                            user.getId(),
                            user.getName(),
                            user.getEmail(),
                            user.getCreatedAt()
                    );
                });
    }

    @Test
    void createUser_Success() {

        UserRequest request = new UserRequest();
        request.setName("Alice Johnson");
        request.setEmail("alice@example.com");

        when(userRepository.existsByEmailIgnoreCase(
                "alice@example.com")).thenReturn(false);

        when(userRepository.save(any(User.class)))
                .thenReturn(sampleUser);

        UserResponse response = userService.createUser(request);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Alice Johnson", response.getName());
        assertEquals("alice@example.com", response.getEmail());

        verify(userRepository).save(any(User.class));
    }

    @Test
    void createUser_DuplicateEmail_ThrowsException() {

        UserRequest request = new UserRequest();
        request.setName("Alice Johnson");
        request.setEmail("alice@example.com");

        when(userRepository.existsByEmailIgnoreCase(
                "alice@example.com")).thenReturn(true);

        assertThrows(
                DuplicateResourceException.class,
                () -> userService.createUser(request)
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void getAllUsers_ReturnsList() {

        when(userRepository.findAll())
                .thenReturn(List.of(sampleUser));

        List<UserResponse> users = userService.getAllUsers();

        assertEquals(1, users.size());
        assertEquals("Alice Johnson", users.get(0).getName());
    }

    @Test
    void getUserById_Found_ReturnsUser() {

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(sampleUser));

        UserResponse response = userService.getUserById(1L);

        assertEquals(1L, response.getId());
        assertEquals("alice@example.com", response.getEmail());
    }

    @Test
    void getUserById_NotFound_ThrowsException() {

        when(userRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> userService.getUserById(99L)
        );
    }

    @Test
    void updateUser_Success() {

        UserRequest request = new UserRequest();
        request.setName("Alice Updated");
        request.setEmail("alice.new@example.com");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(sampleUser));

        when(userRepository.existsByEmailIgnoreCaseAndIdNot(
                "alice.new@example.com", 1L)).thenReturn(false);

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = userService.updateUser(1L, request);

        assertEquals("Alice Updated", response.getName());
        assertEquals("alice.new@example.com", response.getEmail());
    }

    @Test
    void updateUser_DuplicateEmail_ThrowsException() {

        UserRequest request = new UserRequest();
        request.setName("Alice Updated");
        request.setEmail("bob@example.com");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(sampleUser));

        when(userRepository.existsByEmailIgnoreCaseAndIdNot(
                "bob@example.com", 1L)).thenReturn(true);

        assertThrows(
                DuplicateResourceException.class,
                () -> userService.updateUser(1L, request)
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void deleteUser_WithInProgressTask_ThrowsBusinessRuleException() {

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(sampleUser));

        when(taskRepository.existsByUserIdAndStatus(
                1L, TaskStatus.IN_PROGRESS)).thenReturn(true);

        assertThrows(
                BusinessRuleException.class,
                () -> userService.deleteUser(1L)
        );

        verify(userRepository, never()).delete(any(User.class));
    }

    @Test
    void deleteUser_WithTodoAndDoneTasks_KeepsTodoUnassignedAndDeletesDone() {

        Task todoTask = new Task();
        todoTask.setId(10L);
        todoTask.setTitle("Pending Task");
        todoTask.setStatus(TaskStatus.TODO);
        todoTask.setUser(sampleUser);

        Task doneTask = new Task();
        doneTask.setId(11L);
        doneTask.setTitle("Completed Task");
        doneTask.setStatus(TaskStatus.DONE);
        doneTask.setUser(sampleUser);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(sampleUser));

        when(taskRepository.existsByUserIdAndStatus(
                1L, TaskStatus.IN_PROGRESS)).thenReturn(false);

        when(taskRepository.findByUserId(1L))
                .thenReturn(List.of(todoTask, doneTask));

        userService.deleteUser(1L);

        assertNull(todoTask.getUser(),
                "TODO task should be unassigned (user = null)");

        verify(taskRepository).saveAll(List.of(todoTask));
        verify(taskRepository).deleteAll(List.of(doneTask));
        verify(taskRepository).flush();
        verify(userRepository).delete(sampleUser);
    }
}
