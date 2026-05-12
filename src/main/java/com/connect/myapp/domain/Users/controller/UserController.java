package com.connect.myapp.domain.Users.controller;

import com.connect.myapp.domain.Users.dto.UserPortfolioDTO;
import com.connect.myapp.domain.Users.dto.UserRegistrationDTO;
import com.connect.myapp.domain.Users.entity.User;
import com.connect.myapp.domain.Users.mapper.UserMapper;
import com.connect.myapp.domain.Users.service.UserService;
import com.connect.myapp.domain.Users.entity.enums.AcademicLevel;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.web.multipart.MultipartFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final UserMapper userMapper;
    private final com.connect.myapp.domain.Users.service.ProfileViewService profileViewService;

    private String frontendUrl;

    @Autowired
    public UserController(UserService userService, UserMapper userMapper,
            com.connect.myapp.domain.Users.service.ProfileViewService profileViewService,
            @org.springframework.beans.factory.annotation.Value("${app.frontend-url}") String frontendUrl) {
        this.userService = userService;
        this.userMapper = userMapper;
        this.profileViewService = profileViewService;
        // Take only the first URL for redirects
        this.frontendUrl = frontendUrl.split(",")[0].trim();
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
        return userService.getUserDtoByUsername(username)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * GET /profile — alias for /me. Returns the currently authenticated user's profile.
     * Prevents 500 errors from any frontend component that calls the bare /profile path.
     */
    @GetMapping("/profile")
    public ResponseEntity<UserPortfolioDTO> getMyProfile(
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.core.user.OAuth2User principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        String email = principal.getAttribute("email");
        return userService.getUserDtoByEmail(email)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    /**
     * Update own profile.
     */
    @PutMapping("/profile")
    public ResponseEntity<UserPortfolioDTO> updateProfile(
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.core.user.OAuth2User principal,
            @RequestHeader(value = "X-User-Id", required = false) UUID headerUserId,
            @RequestBody UserPortfolioDTO updateDTO) {
        
        User user;
        if (principal != null) {
            String email = principal.getAttribute("email");
            user = userService.getUserByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found"));
        } else if (headerUserId != null) {
            user = userService.getUserById(headerUserId)
                    .orElseThrow(() -> new RuntimeException("User not found"));
        } else {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UserPortfolioDTO updatedUserDto = userService.updateProfile(user.getEmail(), updateDTO);
        return ResponseEntity.ok(updatedUserDto);
    }

    /**
     * Upload profile picture with compression.
     */
    @PostMapping("/profile/upload")
    public ResponseEntity<String> uploadProfilePic(
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.core.user.OAuth2User principal,
            @RequestHeader(value = "X-User-Id", required = false) UUID headerUserId,
            @RequestParam("file") MultipartFile file) {

        if (file.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }

        try {
            User user;
            if (principal != null) {
                String email = principal.getAttribute("email");
                user = userService.getUserByEmail(email)
                        .orElseThrow(() -> new RuntimeException("User not found"));
            } else if (headerUserId != null) {
                user = userService.getUserById(headerUserId)
                        .orElseThrow(() -> new RuntimeException("User not found"));
            } else {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            String fileUrl = compressAndSaveImage(file, "profile_pics");

            // Save to user profile
            user.setProfilePicUrl(fileUrl);
            userService.saveRawUser(user);

            return ResponseEntity.ok(fileUrl);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to upload image: " + e.getMessage());
        }
    }

    /**
     * Upload profile banner with compression.
     */
    @PostMapping("/profile/banner/upload")
    public ResponseEntity<String> uploadBanner(
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.core.user.OAuth2User principal,
            @RequestHeader(value = "X-User-Id", required = false) UUID headerUserId,
            @RequestParam("file") MultipartFile file) {

        if (file.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }

        try {
            User user;
            if (principal != null) {
                String email = principal.getAttribute("email");
                user = userService.getUserByEmail(email)
                        .orElseThrow(() -> new RuntimeException("User not found"));
            } else if (headerUserId != null) {
                user = userService.getUserById(headerUserId)
                        .orElseThrow(() -> new RuntimeException("User not found"));
            } else {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            String fileUrl = compressAndSaveImage(file, "banners");

            // Save to user profile
            user.setBannerUrl(fileUrl);
            userService.saveRawUser(user);

            return ResponseEntity.ok(fileUrl);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to upload banner: " + e.getMessage());
        }
    }

    private String compressAndSaveImage(MultipartFile file, String subDir) throws java.io.IOException {
        String fileName = UUID.randomUUID().toString() + ".jpg";
        Path uploadDir = Paths.get("uploads", subDir);

        if (!Files.exists(uploadDir)) {
            Files.createDirectories(uploadDir);
        }

        Path filePath = uploadDir.resolve(fileName);

        java.awt.image.BufferedImage image = javax.imageio.ImageIO.read(file.getInputStream());
        if (image == null) {
            throw new java.io.IOException("Invalid image file format");
        }

        // Create a new image with white background (to handle transparency in PNGs when converting to JPG)
        java.awt.image.BufferedImage newImage = new java.awt.image.BufferedImage(
                image.getWidth(), image.getHeight(), java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = newImage.createGraphics();
        g.drawImage(image, 0, 0, java.awt.Color.WHITE, null);
        g.dispose();

        // Write compressed JPG
        java.io.File outputFile = filePath.toFile();
        java.util.Iterator<javax.imageio.ImageWriter> writers = javax.imageio.ImageIO.getImageWritersByFormatName("jpg");
        if (!writers.hasNext()) {
            throw new java.io.IOException("No JPG writer found");
        }
        
        javax.imageio.ImageWriter writer = writers.next();
        try (java.io.FileOutputStream fos = new java.io.FileOutputStream(outputFile);
             javax.imageio.stream.ImageOutputStream ios = javax.imageio.ImageIO.createImageOutputStream(fos)) {
            writer.setOutput(ios);
            javax.imageio.ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(javax.imageio.ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(0.6f); // 60% quality
            writer.write(null, new javax.imageio.IIOImage(newImage, null, null), param);
        } finally {
            writer.dispose();
        }

        return "/uploads/" + subDir + "/" + fileName;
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
     * Get paginated users for the community directory.
     */
    @GetMapping("/directory")
    public ResponseEntity<com.connect.myapp.domain.Users.dto.PaginatedResponse<UserPortfolioDTO>> getPaginatedDirectory(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String filter,
            @RequestParam(required = false) String meState,
            @org.springframework.data.web.PageableDefault(size = 20) org.springframework.data.domain.Pageable pageable) {
        return ResponseEntity.ok(userService.getPaginatedDirectoryUsers(pageable, search, filter, meState));
    }

    /**
     * Legacy endpoint for compatibility (if needed)
     */
    @GetMapping("/directory/all")
    public ResponseEntity<List<UserPortfolioDTO>> getAllDirectoryUsers() {
        return ResponseEntity.ok(userService.getAllDirectoryUsers());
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
    public ResponseEntity<UserPortfolioDTO> getMe(
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.core.user.OAuth2User principal,
            @RequestHeader(value = "X-User-Id", required = false) String headerUserIdStr) {
        
        UUID headerUserId = null;
        if (headerUserIdStr != null && !headerUserIdStr.isBlank() && !"null".equalsIgnoreCase(headerUserIdStr) && !"undefined".equalsIgnoreCase(headerUserIdStr)) {
            try {
                headerUserId = UUID.fromString(headerUserIdStr);
            } catch (IllegalArgumentException e) {
                System.err.println(">>> [UserController] Invalid UUID format in X-User-Id header: " + headerUserIdStr);
            }
        }

        System.out.println(">>> [UserController] /me | Principal: " + (principal != null ? principal.getAttribute("email") : "null") + " | Header ID: " + headerUserId);

        if (principal == null && headerUserId != null) {
            // Fallback: search by ID if cookie session is missing but header is present
            return userService.getUserDtoById(headerUserId)
                    .map(dto -> {
                        System.out.println(">>> [UserController] Session restored via X-User-Id fallback for: " + dto.getUserName());
                        return ResponseEntity.ok(dto);
                    })
                    .orElseGet(() -> {
                        System.out.println(">>> [UserController] Fallback failed: User not found for ID " + headerUserIdStr);
                        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
                    });
        }

        final String email = (principal != null) ? principal.getAttribute("email") : null;

        if (email == null) {
            System.out.println(">>> [UserController] No principal and no header fallback. Returning 401.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        System.out.println(">>> [UserController] Using session principal for: " + email);

        return userService.getUserDtoByEmail(email)
                .map(ResponseEntity::ok)
                .orElseGet(() -> {
                    // If user is logged in but not in DB yet, return Google data as a 404
                    // This tells the frontend that onboarding is required while providing data.
                    UserPortfolioDTO partialDto = UserPortfolioDTO.builder()
                            .email(email)
                            .firstName(principal.getAttribute("given_name"))
                            .lastName(principal.getAttribute("family_name"))
                            .profilePicUrl(principal.getAttribute("picture"))
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(partialDto);
                });
    }

    @GetMapping("/save-profile")
    public void saveProfile(
            @RequestParam String academic_level,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String linkedin,
            @RequestParam(required = false) String github,
            @RequestParam(required = false) String instagram,
            @RequestParam(required = false) String website,
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.core.user.OAuth2User principal,
            jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException {

        if (principal == null) {
            response.sendRedirect(frontendUrl + "/");
            return;
        }

        String email = principal.getAttribute("email");
        String firstName = principal.getAttribute("given_name");
        String lastName = principal.getAttribute("family_name");
        String providerId = principal.getAttribute("sub");
        String picture = principal.getAttribute("picture");

        java.util.Optional<User> userOpt = userService.getUserByEmail(email);
        AcademicLevel level = AcademicLevel.fromString(academic_level);
        if (level == null) {
            response.sendRedirect(frontendUrl + "/onboarding?error=invalid_academic_level");
            return;
        }

        if (userOpt.isEmpty()) {
            UserRegistrationDTO regDto = UserRegistrationDTO.builder()
                    .email(email)
                    .firstName(firstName)
                    .lastName(lastName)
                    .providerId(providerId)
                    .authProvider("GOOGLE")
                    .academicLevel(level)
                    .state(state)
                    .city(city)
                    .linkedin(linkedin)
                    .github(github)
                    .instagram(instagram)
                    .website(website)
                    .profilePicUrl(picture)
                    .build();
            userService.registerUser(regDto);
        } else {
            // Update existing user with onboarding data
            User user = userOpt.get();
            UserPortfolioDTO updateDTO = userMapper.toPortfolioDTO(user);
            updateDTO.setAcademicLevel(level.name());
            updateDTO.setState(state);
            updateDTO.setCity(city);
            
            // Map onboarding social links to DTO
            List<com.connect.myapp.domain.Users.dto.SocialLinkDTO> socialLinks = new ArrayList<>();
            if (linkedin != null && !linkedin.isBlank()) {
                socialLinks.add(com.connect.myapp.domain.Users.dto.SocialLinkDTO.builder()
                    .platform("LINKEDIN")
                    .url(linkedin)
                    .label("LinkedIn")
                    .build());
            }
            if (github != null && !github.isBlank()) {
                socialLinks.add(com.connect.myapp.domain.Users.dto.SocialLinkDTO.builder()
                    .platform("GITHUB")
                    .url(github)
                    .label("GitHub")
                    .build());
            }
            if (instagram != null && !instagram.isBlank()) {
                socialLinks.add(com.connect.myapp.domain.Users.dto.SocialLinkDTO.builder()
                    .platform("INSTAGRAM")
                    .url(instagram)
                    .label("Instagram")
                    .build());
            }
            if (website != null && !website.isBlank()) {
                socialLinks.add(com.connect.myapp.domain.Users.dto.SocialLinkDTO.builder()
                    .platform("PORTFOLIO")
                    .url(website)
                    .label("Portfolio")
                    .build());
            }

            if (!socialLinks.isEmpty()) {
                updateDTO.setSocialLinks(socialLinks);
            }
            
            userService.updateProfile(user.getEmail(), updateDTO);
        }
        response.sendRedirect(frontendUrl + "/dashboard/users/home");
    }

    /**
     * Record a profile view.
     */
    @PostMapping("/profile/{targetId}/view")
    public ResponseEntity<Void> recordProfileView(
            @RequestHeader("X-User-Id") UUID viewerId,
            @PathVariable UUID targetId) {
        profileViewService.recordView(viewerId, targetId);
        return ResponseEntity.ok().build();
    }

    /**
     * Get unseen profile view notifications.
     */
    @GetMapping("/notifications/profile-views")
    public ResponseEntity<List<com.connect.myapp.domain.Users.dto.ProfileViewDTO>> getProfileViewNotifications(
            @RequestHeader("X-User-Id") UUID userId) {
        return ResponseEntity.ok(profileViewService.getUnseenViews(userId));
    }

    /**
     * Mark all profile views as seen.
     */
    @PostMapping("/notifications/profile-views/mark-seen")
    public ResponseEntity<Void> markProfileViewsAsSeen(
            @RequestHeader("X-User-Id") UUID userId) {
        profileViewService.markAllAsSeen(userId);
        return ResponseEntity.ok().build();
    }
    /**
     * Mark a single profile view as seen.
     */
    @PostMapping("/notifications/profile-views/{viewId}/mark-seen")
    public ResponseEntity<Void> markSingleProfileViewAsSeen(
            @PathVariable UUID viewId) {
        profileViewService.markAsSeen(viewId);
        return ResponseEntity.ok().build();
    }
}
