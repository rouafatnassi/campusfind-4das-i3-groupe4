package lostfoundservice.client;

import lostfoundservice.dto.UserDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "USER-MANAGEMENT")
public interface UserClient {

    @GetMapping("/api/users/{id}")
    UserDTO findById(@PathVariable("id") Long id);
}