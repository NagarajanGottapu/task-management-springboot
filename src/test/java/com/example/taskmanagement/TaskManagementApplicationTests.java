package com.example.taskmanagement;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
@SpringBootTest(
        useMainMethod = SpringBootTest.UseMainMethod.ALWAYS
)
@ActiveProfiles("test")
class TaskManagementApplicationTests {

    @Test
    void contextLoads() {
    }

}
