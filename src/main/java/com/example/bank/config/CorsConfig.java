
package com.example.bank.config;

import org.springframework.context.annotation.Configuration;

@Configuration
public class CorsConfig {
    // CORS origins are consolidated in WebConfig to avoid duplicate /api/** mappings overriding each other.
}
