package com.connect.myapp.config;

import com.connect.myapp.domain.Users.entity.User;
import com.connect.myapp.domain.Users.repository.UserRepository;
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

    private final UserRepository userRepository;
    private final com.connect.myapp.domain.Users.service.UserService userService;

    private String frontendUrl;

    @org.springframework.beans.factory.annotation.Value("${app.admin-email}")
    private String adminEmail;

    @org.springframework.beans.factory.annotation.Value("${app.allowed-domains}")
    private String allowedDomains;

    public SecurityConfig(UserRepository userRepository,
            com.connect.myapp.domain.Users.service.UserService userService,
            @org.springframework.beans.factory.annotation.Value("${app.frontend-url}") String frontendUrl) {
        this.userRepository = userRepository;
        this.userService = userService;
        this.frontendUrl = frontendUrl.trim();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // Use the full list for CORS
        String[] origins = frontendUrl.split(",");
        java.util.List<String> allowedOrigins = java.util.Arrays.stream(origins)
                .map(String::trim)
                .collect(java.util.stream.Collectors.toList());
        
        // Use only the first one as the primary redirect target
        String primaryOrigin = allowedOrigins.get(0);

        http
                .cors(cors -> cors.configurationSource(request -> {
                    var config = new org.springframework.web.cors.CorsConfiguration();
                    config.setAllowedOrigins(allowedOrigins);
                    config.setAllowedMethods(java.util.List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
                    config.setAllowedHeaders(java.util.List.of("*"));
                    config.setAllowCredentials(true);
                    return config;
                }))
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .anyRequest().permitAll())
                .oauth2Login(oauth2 -> oauth2
                        .successHandler(oauth2AuthenticationSuccessHandler(primaryOrigin)))
                .logout(logout -> logout.logoutSuccessUrl(primaryOrigin + "/").permitAll())
                .headers(headers -> headers.frameOptions(frame -> frame.disable()));

        return http.build();
    }

    @Bean
    public AuthenticationSuccessHandler oauth2AuthenticationSuccessHandler(String primaryOrigin) {
        return (request, response, authentication) -> {
            OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
            String email = oAuth2User.getAttribute("email");

            Optional<User> existingUser = userRepository.findByEmail(email);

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
                request.getSession().invalidate();
                response.sendRedirect(primaryOrigin + "/login?error=unauthorized_domain");
                return;
            }

            if (existingUser.isEmpty()) {
                if (email.equalsIgnoreCase(adminEmail)) {
                    // Auto-register admin and reclaim data
                    userService.autoRegisterAdmin(
                        email,
                        oAuth2User.getAttribute("given_name"),
                        oAuth2User.getAttribute("family_name"),
                        oAuth2User.getAttribute("sub"),
                        oAuth2User.getAttribute("picture")
                    );
                    response.sendRedirect(primaryOrigin + "/admin/dashboard");
                } else {
                    response.sendRedirect(primaryOrigin + "/onboarding");
                }
            } else {
                User user = existingUser.get();
                if (user.getRole() == com.connect.myapp.domain.Users.entity.enums.UserRole.ADMIN) {
                    response.sendRedirect(primaryOrigin + "/admin/dashboard");
                } else {
                    response.sendRedirect(primaryOrigin + "/dashboard/users/flow");
                }
            }
        };
    }
}
