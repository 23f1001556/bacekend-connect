package com.connect.myapp.domain.Users.controller;

import com.connect.myapp.domain.Users.dto.UserPortfolioDTO;
import com.connect.myapp.domain.Users.dto.UserRegistrationDTO;
import com.connect.myapp.domain.Users.entity.User;
import com.connect.myapp.domain.Users.mapper.UserMapper;
import com.connect.myapp.domain.Users.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final UserMapper userMapper;

    @Autowired
    public UserController(UserService userService, UserMapper userMapper) {
        this.userService = userService;
        this.userMapper = userMapper;
    }

    /**
     * Register a new user (Onboarding).
     */
    @PostMapping("/register")
    public ResponseEntity<UserPortfolioDTO> registerUser(@Valid @RequestBody UserRegistrationDTO registrationDTO) {
        User user = userService.registerUser(registrationDTO);
        return new ResponseEntity<>(userMapper.toPortfolioDTO(user), HttpStatus.CREATED);
    }

    /**
     * Get user profile by username.
     */
    @GetMapping("/profile/{username}")
    public ResponseEntity<UserPortfolioDTO> getProfile(@PathVariable String username) {
        return userService.getUserByUsername(username)
                .map(user -> ResponseEntity.ok(userMapper.toPortfolioDTO(user)))
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Update own profile.
     * In a real app, the UUID would come from the Security Context (token).
     * For now, passing it as a header for testing.
     */
    @PutMapping("/profile")
    public ResponseEntity<UserPortfolioDTO> updateProfile(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestBody UserPortfolioDTO updateDTO) {
        User updatedUser = userService.updateProfile(userId, updateDTO);
        return ResponseEntity.ok(userMapper.toPortfolioDTO(updatedUser));
    }

    /**
     * Search for users.
     */
    @GetMapping("/search")
    public ResponseEntity<List<UserPortfolioDTO>> searchUsers(@RequestParam String query) {
        List<UserPortfolioDTO> results = userService.searchUsers(query).stream()
                .map(userMapper::toPortfolioDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(results);
    }

    /**
     * Check if username is available.
     */
    @GetMapping("/check-username")
    public ResponseEntity<Boolean> checkUsername(@RequestParam String username) {
        boolean isTaken = userService.isUsernameTaken(username);
        return ResponseEntity.ok(!isTaken);
    }

    /**
     * Get currently logged in user.
     */
    @GetMapping("/me")
    public ResponseEntity<UserPortfolioDTO> getMe(@org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.core.user.OAuth2User principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        String email = principal.getAttribute("email");
        return userService.getUserByEmail(email)
                .map(user -> ResponseEntity.ok(userMapper.toPortfolioDTO(user)))
                .orElse(ResponseEntity.notFound().build());
    }
}
