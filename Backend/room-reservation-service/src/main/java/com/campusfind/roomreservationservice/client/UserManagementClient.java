package com.campusfind.roomreservationservice.client;

import com.campusfind.roomreservationservice.security.KeycloakFeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-management-service", configuration = KeycloakFeignConfig.class)
public interface UserManagementClient {
    @GetMapping("/api/users/{id}")
    UserResponse findById(@PathVariable("id") Long id);
}
