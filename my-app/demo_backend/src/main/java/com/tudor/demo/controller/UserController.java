package com.tudor.demo.controller;

import com.tudor.demo.dto.UserCreateDTO;
import com.tudor.demo.dto.UserUpdateDTO;
import com.tudor.demo.exception.ResourceNotFoundException;
import com.tudor.demo.model.User;
import com.tudor.demo.service.UserService;
import com.tudor.demo.utils.CurrentUser;
import com.tudor.demo.utils.JwtUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class UserController {

    /** Role of an account that has not chosen artist or listener yet. */
    private static final String PENDING_ROLE = "pending";

    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final CurrentUser currentUser;

    @GetMapping("/users")
    public List<User> getUsers() {
        return userService.getUsers();
    }

    @GetMapping("/users/{id}")
    public User getUserById(@PathVariable Integer id) {
        return userService.getUserById(id);
    }

    @GetMapping("/users/fullName/{fullName}")
    public User getUserByFullName(@PathVariable String fullName) {
        return userService.getProfile(fullName)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with fullName: " + fullName));
    }

    @GetMapping("/users/{userId}/role")
    public Map<String, String> getUserRole(@PathVariable Integer userId) {
        return userService.getUserRoleById(userId)
                .map(role -> Map.of("role", role))
                .orElseThrow(() -> new ResourceNotFoundException("Role not found"));
    }

    @PutMapping("/users/{id}")
    public User updateUser(@PathVariable Integer id, @Valid @RequestBody UserUpdateDTO dto) {
        currentUser.requireSelf(id);
        return userService.updateUser(id, dto);
    }

    @DeleteMapping("/users/{id}")
    public void deleteUser(@PathVariable Integer id) {
        currentUser.requireSelf(id);
        userService.deleteUser(id);
    }

    @PostMapping("/create-account")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createAccount(@Valid @RequestBody UserCreateDTO dto) {
        User user = userService.createAccount(dto);
        Map<String, Object> body = accountDetails(user);
        body.put("token", createToken(user));
        return body;
    }

    /** The account comes from the token, so nobody can claim someone else's by sending their email. */
    @PostMapping("/add-account-type")
    public Map<String, String> addAccountType(@RequestBody Map<String, String> body) {
        String email = currentUser.get().getEmail();
        String message = userService.addAccountType(email, body.get("accountType"));
        return Map.of("message", message, "token", createToken(currentUser.get()));
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> credentials) {
        return accountDetails(authenticate(credentials));
    }

    @PostMapping("/token")
    public Map<String, String> getToken(@RequestBody Map<String, String> credentials) {
        return Map.of("token", createToken(authenticate(credentials)));
    }

    private User authenticate(Map<String, String> credentials) {
        return userService.login(credentials.get("email"), credentials.get("password"))
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
    }

    private String createToken(User user) {
        return jwtUtil.createToken(user.getEmail(), user.getRole() == null ? PENDING_ROLE : user.getRole());
    }

    /** What an account owner may see about themselves; other users never receive the email. */
    private Map<String, Object> accountDetails(User user) {
        Map<String, Object> details = new HashMap<>();
        details.put("userId", user.getUserId());
        details.put("fullName", user.getFullName());
        details.put("email", user.getEmail());
        details.put("role", user.getRole());
        details.put("imagePath", user.getImagePath());
        details.put("wallpaperPath", user.getWallpaperPath());
        details.put("description", user.getDescription());
        return details;
    }
}
