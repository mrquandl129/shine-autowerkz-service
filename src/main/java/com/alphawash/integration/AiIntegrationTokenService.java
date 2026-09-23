package com.alphawash.integration;

import com.alphawash.exception.BusinessException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class AiIntegrationTokenService {
    private final String configuredToken;

    public AiIntegrationTokenService(@Value("${AI_INTEGRATION_TOKEN:}") String configuredToken) {
        this.configuredToken = configuredToken == null ? "" : configuredToken;
    }

    public void requireValid(String token) {
        if (configuredToken.isBlank()
                || token == null
                || !MessageDigest.isEqual(
                        configuredToken.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8))) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "Invalid AI integration token");
        }
    }
}
