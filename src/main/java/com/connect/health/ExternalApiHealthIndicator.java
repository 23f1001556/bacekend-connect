package com.connect.health;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Component
public class ExternalApiHealthIndicator implements HealthIndicator {

    @Override
    public Health health() {
        boolean isApiUp = checkExternalApi();

        if (isApiUp) {
            return Health.up()
                    .withDetail("External API", "Reachable")
                    .build();
        } else {
            return Health.down()
                    .withDetail("External API", "Unreachable")
                    .withException(new RuntimeException("API Connection Timeout"))
                    .build();
        }
    }

    private boolean checkExternalApi() {

        return true;
    }
}