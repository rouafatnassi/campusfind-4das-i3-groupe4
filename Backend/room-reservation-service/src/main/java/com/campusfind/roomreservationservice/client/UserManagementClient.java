package com.campusfind.roomreservationservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

@FeignClient(name = "user-management-service")
public interface UserManagementClient {
    @GetMapping("/internal/users/{id}")
    Map<String, Object> findById(@PathVariable("id") String id);
}
