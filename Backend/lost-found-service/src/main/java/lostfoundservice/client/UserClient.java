
package lostfoundservice.client;

import lostfoundservice.dto.UserResponse;
import lostfoundservice.security.KeycloakFeignConfig;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.List;
@FeignClient(
        name = "USER-MANAGEMENT-SERVICE",
        configuration = KeycloakFeignConfig.class
)
public interface UserClient {

    @GetMapping("/api/users/{id}")
    UserResponse findById(@PathVariable("id") Long id);
    @GetMapping("/api/users")
    List<UserResponse> findAll();
}
