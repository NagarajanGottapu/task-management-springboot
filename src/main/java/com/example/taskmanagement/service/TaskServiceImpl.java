package com.example.taskmanagement.service;

import com.example.taskmanagement.dto.TaskRequest;
import com.example.taskmanagement.dto.TaskResponse;
import com.example.taskmanagement.entity.Task;
import com.example.taskmanagement.entity.TaskStatus;
import com.example.taskmanagement.entity.User;
import com.example.taskmanagement.exception.ResourceNotFoundException;
import com.example.taskmanagement.repository.TaskRepository;
import com.example.taskmanagement.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.taskmanagement.mapper.TaskMapper;

import java.util.List;

@Service
@Transactional
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final TaskMapper taskMapper;

    public TaskServiceImpl(TaskRepository taskRepository, UserRepository userRepository, TaskMapper taskMapper) {
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.taskMapper = taskMapper;
    }
    @Override
    public TaskResponse createTask(TaskRequest request) {
        User user = findUser(request.getUserId());

        Task task = new Task();
        task.setTitle(request.getTitle().trim());
        task.setDescription(request.getDescription());
        task.setStatus(request.getStatus() != null ? request.getStatus() : TaskStatus.TODO);
        task.setDueDate(request.getDueDate());
        task.setUser(user);

        return taskMapper.toResponse(taskRepository.save(task));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskResponse> getAllTasks() {
        return taskRepository.findAll().stream()
                .map(taskMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Long id) {
        return taskMapper.toResponse(findTask(id));
    }

    @Override
    public TaskResponse updateTask(Long id, TaskRequest request) {
        Task existing = findTask(id);
        User user = findUser(request.getUserId());

        existing.setTitle(request.getTitle().trim());
        existing.setDescription(request.getDescription());
        if (request.getStatus() != null) {
            existing.setStatus(request.getStatus());
        }
        existing.setDueDate(request.getDueDate());
        existing.setUser(user);

        return taskMapper.toResponse(taskRepository.save(existing));
    }

    @Override
    public TaskResponse updateTaskStatus(Long id, TaskStatus status) {
        Task existing = findTask(id);
        existing.setStatus(status);
        return taskMapper.toResponse(taskRepository.save(existing));
    }

    @Override
    public void deleteTask(Long id) {
        Task existing = findTask(id);
        taskRepository.delete(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskResponse> searchTasks(TaskStatus status, Long userId) {
        if (userId != null && !userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User not found with ID: " + userId);
        }

        List<Task> results;
        if (status != null && userId != null) {
            results = taskRepository.findByStatusAndUserId(status, userId);
        } else if (status != null) {
            results = taskRepository.findByStatus(status);
        } else if (userId != null) {
            results = taskRepository.findByUserId(userId);
        } else {
            results = taskRepository.findAll();
        }

        return results.stream().map(taskMapper::toResponse).toList();
    }

    private Task findTask(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with ID: " + id));
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
    }
}