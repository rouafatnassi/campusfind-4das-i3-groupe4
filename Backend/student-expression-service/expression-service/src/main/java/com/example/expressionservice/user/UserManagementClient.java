package com.example.expressionservice.user;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-management-service", path = "/api/users")
public interface UserManagementClient {

    @GetMapping("/internal/{id}")
    void getUserById(@PathVariable("id") Long id);
}
