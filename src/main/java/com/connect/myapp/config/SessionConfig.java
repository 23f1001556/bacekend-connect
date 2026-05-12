package com.connect.myapp.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.session.web.http.DefaultCookieSerializer;

/**
 * Explicit configuration for Spring Session cookies to ensure persistence.
 */
@Configuration
public class SessionConfig {

    @Bean
    public CookieSerializer cookieSerializer() {
        DefaultCookieSerializer serializer = new DefaultCookieSerializer();
        
        // Ensure the cookie name matches what we expect
        serializer.setCookieName("SESSION"); 
        serializer.setCookiePath("/");
        
        // This makes the cookie persistent even after browser/PWA closure
        // 60 seconds * 60 minutes * 24 hours * 7 days = 604800 seconds
        serializer.setCookieMaxAge(604800); 
        
        // Use Lax for SameSite to allow normal navigation while staying secure
        serializer.setSameSite("Lax");
        
        // Dynamic domain handling: if we don't set this, it defaults to the request domain.
        // This is usually what we want for PWA and local testing.
        
        // Ensure HttpOnly for security
        serializer.setUseHttpOnlyCookie(true);
        
        return serializer;
    }
}
