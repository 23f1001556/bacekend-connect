package com.connect.myapp.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.session.web.http.DefaultCookieSerializer;

/**
 * Explicit configuration for Spring Session cookies to ensure persistence.
 */
@Configuration
@org.springframework.session.jdbc.config.annotation.web.http.EnableJdbcHttpSession
public class SessionConfig {

    @org.springframework.beans.factory.annotation.Value("${server.servlet.session.cookie.secure:false}")
    private boolean isSecure;

    @Bean
    public CookieSerializer cookieSerializer() {
        DefaultCookieSerializer serializer = new DefaultCookieSerializer();
        
        serializer.setCookieName("SESSION"); 
        serializer.setCookiePath("/");
        serializer.setCookieMaxAge(604800); 
        serializer.setSameSite("Lax");
        serializer.setUseHttpOnlyCookie(true);
        serializer.setUseSecureCookie(isSecure);
        
        return serializer;
    }
}
