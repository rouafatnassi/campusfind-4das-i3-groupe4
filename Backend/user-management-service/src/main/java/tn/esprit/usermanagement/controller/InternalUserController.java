package tn.esprit.usermanagement.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.usermanagement.service.UserService;
import tn.esprit.usermanagement.web.InternalUserResponse;

@RestController
@RequestMapping("/internal/users")
public class InternalUserController {

    private final UserService userService;

    public InternalUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/{id}")
    public InternalUserResponse findById(@PathVariable Long id) {
        return new InternalUserResponse(userService.findExistingId(id));
    }
}
