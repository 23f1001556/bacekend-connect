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

    @org.springframework.beans.factory.annotation.Value("${app.admin-email}")
    private String adminEmail;

    @org.springframework.beans.factory.annotation.Value("${app.allowed-domains}")
    private String allowedDomains;

    public SecurityConfig(UserService userService, UserRepository userRepository,
            @org.springframework.beans.factory.annotation.Value("${app.frontend-url}") String frontendUrl) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.frontendUrl = frontendUrl.trim();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(request -> {
                    var config = new org.springframework.web.cors.CorsConfiguration();
                    config.setAllowedOrigins(java.util.List.of(frontendUrl));
                    config.setAllowedMethods(java.util.List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
                    config.setAllowedHeaders(java.util.List.of("*"));
                    config.setAllowCredentials(true);
                    return config;
                }))
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .anyRequest().permitAll())
                .oauth2Login(oauth2 -> oauth2
                        .successHandler(oauth2AuthenticationSuccessHandler()))
                .logout(logout -> logout.logoutSuccessUrl(frontendUrl + "/").permitAll())
                .headers(headers -> headers.frameOptions(frame -> frame.disable())); // For H2 Console

        return http.build();
    }

    @Bean
    public AuthenticationSuccessHandler oauth2AuthenticationSuccessHandler() {
        return (request, response, authentication) -> {
            OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
            String email = oAuth2User.getAttribute("email");

            Optional<User> existingUser = userRepository.findByEmail(email);

            // Domain Restriction Check (Externalized)
            String[] domains = allowedDomains.split(",");
            boolean isAllowed = email.equalsIgnoreCase(adminEmail);
            if (!isAllowed) {
                for (String d : domains) {
                    if (email.endsWith(d.trim())) {
                        isAllowed = true;
                        break;
                    }
                }
            }

            if (!isAllowed) {
                // Unauthorized domain - Invalidate and redirect to login with error
                request.getSession().invalidate();
                response.sendRedirect(frontendUrl + "/login?error=unauthorized_domain");
                return;
            }

            if (existingUser.isEmpty()) {
                // First time login - Redirect to onboarding
                response.sendRedirect(frontendUrl + "/onboarding");
            } else {
                User user = existingUser.get();
                // Role-based redirection
                if (user.getRole() == com.connect.myapp.domain.Users.entity.enums.UserRole.ADMIN) {
                    response.sendRedirect(frontendUrl + "/admin/dashboard");
                } else {
                    response.sendRedirect(frontendUrl + "/dashboard/users/flow");
                }
            }
        };
    }
}
