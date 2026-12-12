package com.example.taskmanagement.repository;

import com.example.taskmanagement.entity.Task;
import com.example.taskmanagement.entity.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findByStatus(TaskStatus status);
    List<Task> findByUserId(Long userId);
    List<Task> findByStatusAndUserId(TaskStatus status, Long userId);

    boolean existsByTitleIgnoreCaseAndUserId(String title, Long userId);
    boolean existsByTitleIgnoreCaseAndUserIdAndIdNot(String title, Long userId, Long id);
    boolean existsByUserIdAndStatus(Long userId, TaskStatus status);
}