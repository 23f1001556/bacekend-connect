package com.connect.myapp.config;

import com.connect.myapp.domain.Users.dto.UserRegistrationDTO;
import com.connect.myapp.domain.Users.entity.User;
import com.connect.myapp.domain.Users.repository.UserRepository;
import com.connect.myapp.domain.Users.service.UserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import java.util.Optional;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final UserService userService;
    private final UserRepository userRepository;

    public SecurityConfig(UserService userService, UserRepository userRepository) {
        this.userService = userService;
        this.userRepository = userRepository;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(request -> {
                    var config = new org.springframework.web.cors.CorsConfiguration();
                    config.setAllowedOrigins(java.util.List.of("http://localhost:3000"));
                    config.setAllowedMethods(java.util.List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
                    config.setAllowedHeaders(java.util.List.of("*"));
                    config.setAllowCredentials(true);
                    return config;
                }))
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/login", "/error", "/h2-console/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .oauth2Login(oauth2 -> oauth2
                        .successHandler(oauth2AuthenticationSuccessHandler()))
                .logout(logout -> logout.logoutSuccessUrl("/").permitAll())
                .headers(headers -> headers.frameOptions(frame -> frame.disable())); // For H2 Console

        return http.build();
    }

    @Bean
    public AuthenticationSuccessHandler oauth2AuthenticationSuccessHandler() {
        return (request, response, authentication) -> {
            OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
            String email = oAuth2User.getAttribute("email");
            String firstName = oAuth2User.getAttribute("given_name");
            String lastName = oAuth2User.getAttribute("family_name");
            String providerId = oAuth2User.getAttribute("sub");

            Optional<User> existingUser = userRepository.findByEmail(email);

            if (existingUser.isEmpty()) {
                // First time login - Register the user
                try {
                    UserRegistrationDTO regDto = UserRegistrationDTO.builder()
                            .email(email)
                            .firstName(firstName)
                            .lastName(lastName)
                            .providerId(providerId)
                            .authProvider("GOOGLE")
                            .build();

                    userService.registerUser(regDto);
                    // Redirect to onboarding on frontend
                    response.sendRedirect("http://localhost:3000/onboarding");
                } catch (RuntimeException e) {
                    // Domain validation failed
                    response.sendRedirect("http://localhost:3000/auth?error=invalid_domain");
                    return;
                }
            } else {
                // Existing user - Redirect to dashboard
                response.sendRedirect("http://localhost:3000/dashboard");
            }
        };
    }
}
