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
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final UserMapper userMapper;

    @org.springframework.beans.factory.annotation.Value("${app.frontend-url}")
    private String frontendUrl;

    @Autowired
    public UserController(UserService userService, UserMapper userMapper,
            @org.springframework.beans.factory.annotation.Value("${app.frontend-url:http://localhost:3000}") String frontendUrl) {
        this.userService = userService;
        this.userMapper = userMapper;
        this.frontendUrl = (frontendUrl == null || frontendUrl.trim().isEmpty()) ? "http://localhost:3000"
                : frontendUrl.trim();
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
                .filter(user -> user.getStatus() != com.connect.myapp.domain.Users.entity.enums.UserStatus.DELETED && 
                               user.getStatus() != com.connect.myapp.domain.Users.entity.enums.UserStatus.DEACTIVATED)
                .map(user -> ResponseEntity.ok(userMapper.toPortfolioDTO(user)))
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Update own profile.
     */
    @PutMapping("/profile")
    public ResponseEntity<UserPortfolioDTO> updateProfile(
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.core.user.OAuth2User principal,
            @RequestBody UserPortfolioDTO updateDTO) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        String email = principal.getAttribute("email");
        User user = userService.getUserByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        User updatedUser = userService.updateProfile(user.getId(), updateDTO);
        return ResponseEntity.ok(userMapper.toPortfolioDTO(updatedUser));
    }

    /**
     * Upload profile picture with compression.
     */
    @PostMapping("/profile/upload")
    public ResponseEntity<String> uploadProfilePic(
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.core.user.OAuth2User principal,
            @RequestParam("file") MultipartFile file) {

        if (principal == null || file.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }

        try {
            String email = principal.getAttribute("email");
            User user = userService.getUserByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found"));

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
            @RequestParam("file") MultipartFile file) {

        if (principal == null || file.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }

        try {
            String email = principal.getAttribute("email");
            User user = userService.getUserByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found"));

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
     * Get all users for the community directory.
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
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.core.user.OAuth2User principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String email = principal.getAttribute("email");
        return userService.getUserByEmail(email)
                .filter(user -> user.getStatus() != com.connect.myapp.domain.Users.entity.enums.UserStatus.DELETED && 
                               user.getStatus() != com.connect.myapp.domain.Users.entity.enums.UserStatus.DEACTIVATED)
                .map(user -> ResponseEntity.ok(userMapper.toPortfolioDTO(user)))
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
        AcademicLevel level;
        try {
            level = AcademicLevel.valueOf(academic_level.toUpperCase());
        } catch (IllegalArgumentException e) {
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
            updateDTO.setAcademicLevel(level);
            updateDTO.setState(state);
            updateDTO.setCity(city);
            
            // Note: We might want to preserve existing social links or update them.
            // For simplicity in onboarding, we'll assume these are the primary ones.
            userService.updateProfile(user.getId(), updateDTO);
        }
        response.sendRedirect(frontendUrl + "/dashboard/users/flow");
    }
}
