
package com.example.taskmanagement.service;

import com.example.taskmanagement.dto.UserRequest;
import com.example.taskmanagement.dto.UserResponse;

import java.util.List;

public interface UserService {

    UserResponse createUser(UserRequest request);

    List<UserResponse> getAllUsers();

    UserResponse getUserById(Long id);

    UserResponse updateUser(Long id, UserRequest request);

    void deleteUser(Long id);
}
