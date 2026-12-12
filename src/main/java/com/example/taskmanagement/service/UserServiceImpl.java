package com.example.taskmanagement.service;

import com.example.taskmanagement.dto.UserRequest;
import com.example.taskmanagement.dto.UserResponse;
import com.example.taskmanagement.entity.TaskStatus;
import com.example.taskmanagement.entity.User;
import com.example.taskmanagement.exception.DuplicateResourceException;
import com.example.taskmanagement.exception.ResourceNotFoundException;
import com.example.taskmanagement.exception.BusinessRuleException;
import com.example.taskmanagement.repository.UserRepository;
import com.example.taskmanagement.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.taskmanagement.entity.Task;
import java.util.ArrayList;
import java.util.List;
import com.example.taskmanagement.mapper.UserMapper;

@Service // Spring automatically detects this class and creates an object (bean) that can be injected into other classes.
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final UserMapper userMapper;

    public UserServiceImpl(UserRepository userRepository , TaskRepository taskRepository, UserMapper userMapper) {
        this.userRepository = userRepository;
        this.taskRepository = taskRepository;
        this.userMapper = userMapper;
    }

    @Override
    public UserResponse createUser(UserRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.getEmail().trim())) {
            throw new DuplicateResourceException("Email already in use: " + request.getEmail());
        }
        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(request.getEmail().trim());
        return userMapper.toResponse(userRepository.save(user));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(userMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        return userMapper.toResponse(findUserEntity(id));
    }

    @Override
    public UserResponse updateUser(Long id, UserRequest request) {
        User existing = findUserEntity(id);
        String trimmedEmail = request.getEmail().trim();

        if (userRepository.existsByEmailIgnoreCaseAndIdNot(trimmedEmail, id)) {
            throw new DuplicateResourceException("Email already in use: " + trimmedEmail);
        }

        existing.setName(request.getName().trim());
        existing.setEmail(trimmedEmail);
        return userMapper.toResponse(userRepository.save(existing));
    }

    @Override
    public void deleteUser(Long id) {
        User existing = findUserEntity(id);

        if (taskRepository.existsByUserIdAndStatus(id, TaskStatus.IN_PROGRESS)) {
            throw new BusinessRuleException(
                    "Cannot delete user ID " + id + " because they have IN_PROGRESS tasks");
        }

        List<Task> userTasks = taskRepository.findByUserId(id);
        List<Task> tasksToUnassign = new ArrayList<>();
        List<Task> tasksToDelete = new ArrayList<>();

        for (Task task : userTasks) {
            if (task.getStatus() == TaskStatus.DONE) {
                tasksToDelete.add(task);   // DONE tasks -> delete
            } else {
                task.setUser(null);        // TODO tasks -> keep unassigned
                tasksToUnassign.add(task);
            }
        }

        taskRepository.saveAll(tasksToUnassign);
        taskRepository.deleteAll(tasksToDelete);
        taskRepository.flush();

        userRepository.delete(existing);
    }

    @Transactional(readOnly = true)
    public User findUserEntity(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + id));
    }
}