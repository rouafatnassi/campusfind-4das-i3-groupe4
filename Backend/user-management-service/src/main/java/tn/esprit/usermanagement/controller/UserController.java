package tn.esprit.usermanagement.controller;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.usermanagement.service.UserService;
import tn.esprit.usermanagement.web.CreateUserRequest;
import tn.esprit.usermanagement.web.UpdateOwnProfileRequest;
import tn.esprit.usermanagement.web.UpdateUserRequest;
import tn.esprit.usermanagement.web.UserResponse;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public UserResponse currentProfile(@AuthenticationPrincipal Jwt token) {
        return userService.currentProfile(token);
    }

    @PutMapping("/me")
    public UserResponse updateCurrentProfile(@AuthenticationPrincipal Jwt token,
                                             @Valid @RequestBody UpdateOwnProfileRequest request) {
        return userService.updateCurrentProfile(token, request);
    }

    @PostMapping
    public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
        UserResponse user = userService.create(request);
        return ResponseEntity.created(URI.create("/api/users/" + user.id())).body(user);
    }

    @GetMapping
    public List<UserResponse> findAll() {
        return userService.findAll();
    }

    @GetMapping("/{id}")
    public UserResponse findById(@PathVariable Long id) {
        return userService.findById(id);
    }

    @GetMapping("/internal/{id}")
    public ResponseEntity<Void> verifyUserExists(@PathVariable Long id) {
        userService.findById(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    public UserResponse findByEmail(@RequestParam String email) {
        return userService.findByEmail(email);
    }

    @PutMapping("/{id}")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        return userService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
