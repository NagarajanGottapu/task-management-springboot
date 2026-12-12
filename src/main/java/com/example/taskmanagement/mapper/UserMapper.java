
package com.example.taskmanagement.mapper;

import com.example.taskmanagement.dto.UserResponse;
import com.example.taskmanagement.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserResponse toResponse(User user) {

        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getCreatedAt()
        );
    }
}
