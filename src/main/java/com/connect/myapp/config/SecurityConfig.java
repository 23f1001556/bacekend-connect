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
                        .authorizationEndpoint(authorization -> authorization
                                .authorizationRequestRepository(new com.connect.myapp.security.HttpCookieOAuth2AuthorizationRequestRepository()))
                        .successHandler(oauth2AuthenticationSuccessHandler(allowedOrigins)))
                .logout(logout -> logout.logoutSuccessUrl(primaryOrigin + "/").permitAll())
                .headers(headers -> headers.frameOptions(frame -> frame.disable()));

        return http.build();
    }

    @Bean
    public AuthenticationSuccessHandler oauth2AuthenticationSuccessHandler(java.util.List<String> allowedOrigins) {
        return (request, response, authentication) -> {
            OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
            String email = oAuth2User.getAttribute("email");

            // Dynamically determine the best origin for redirection
            String requestOrigin = request.getHeader("Origin");
            String referer = request.getHeader("Referer");
            String primaryOrigin = allowedOrigins.get(0); // Fallback

            for (String origin : allowedOrigins) {
                if ((requestOrigin != null && requestOrigin.startsWith(origin)) || 
                    (referer != null && referer.startsWith(origin))) {
                    primaryOrigin = origin;
                    break;
                }
            }

            if (email == null) {
                response.sendRedirect(primaryOrigin + "/login?error=no_email");
                return;
            }

            Optional<User> existingUser = userRepository.findByEmail(email);

            boolean isAllowed = (adminEmail != null && email.equalsIgnoreCase(adminEmail));
            if (!isAllowed && allowedDomains != null) {
                String[] domains = allowedDomains.split(",");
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

            String targetUrl;
            if (existingUser.isEmpty()) {
                if (adminEmail != null && email.equalsIgnoreCase(adminEmail)) {
                    userService.autoRegisterAdmin(
                        email,
                        oAuth2User.getAttribute("given_name"),
                        oAuth2User.getAttribute("family_name"),
                        oAuth2User.getAttribute("sub"),
                        oAuth2User.getAttribute("picture")
                    );
                    targetUrl = "/admin/dashboard";
                } else {
                    targetUrl = "/onboarding";
                }
            } else {
                User user = existingUser.get();
                if (user.getRole() == com.connect.myapp.domain.Users.entity.enums.UserRole.ADMIN) {
                    targetUrl = "/admin/dashboard";
                } else {
                    targetUrl = "/dashboard/users/home";
                }
            }

            // Set a persistent fallback cookie for session restoration
            if (userRepository.findByEmail(email).isPresent()) {
                String userId = userRepository.findByEmail(email).get().getId().toString();
                jakarta.servlet.http.Cookie fallbackCookie = new jakarta.servlet.http.Cookie("fallback_user_id", userId);
                fallbackCookie.setPath("/");
                fallbackCookie.setMaxAge(604800); // 7 days
                fallbackCookie.setHttpOnly(false); // Accessible by frontend
                fallbackCookie.setSecure(true);
                fallbackCookie.setAttribute("SameSite", "Lax");
                
                // Set domain to .bsconnect.app for cross-subdomain support
                if (primaryOrigin.contains("bsconnect.app")) {
                    fallbackCookie.setDomain(".bsconnect.app");
                    System.out.println(">>> [SecurityConfig] Setting fallback cookie domain to .bsconnect.app");
                } else {
                    System.out.println(">>> [SecurityConfig] Skipping domain attribute for origin: " + primaryOrigin);
                }
                
                response.addCookie(fallbackCookie);
                System.out.println(">>> [SecurityConfig] Fallback cookie added for user: " + userId);
            }

            System.out.println(">>> [SecurityConfig] Redirecting to: " + primaryOrigin + targetUrl);
            response.sendRedirect(primaryOrigin + targetUrl);
        };
    }
}
