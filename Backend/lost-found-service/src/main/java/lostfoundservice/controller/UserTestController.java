package lostfoundservice.controller;

import lostfoundservice.client.UserClient;
import lostfoundservice.dto.UserDTO;
import org.springframework.web.bind.annotation.*;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import java.util.Map;
@RestController
@RequestMapping("/api/test/users")

public class UserTestController {

    private final UserClient userClient;
    private final DiscoveryClient discoveryClient;

    public UserTestController(UserClient userClient,DiscoveryClient discoveryClient) {
        this.userClient = userClient;
        this.discoveryClient = discoveryClient;
    }

    @GetMapping("/{id}")
    public UserDTO getUser(@PathVariable Long id) {
        return userClient.findById(id);
    }
    @GetMapping("/instances")
    public Object getInstances() {
        return Map.of(
                "implementation", discoveryClient.getClass().getName(),
                "services", discoveryClient.getServices(),
                "instancesMajuscules", discoveryClient.getInstances("USER-MANAGEMENT"),
                "instancesMinuscules", discoveryClient.getInstances("user-management")
        );
    }
}