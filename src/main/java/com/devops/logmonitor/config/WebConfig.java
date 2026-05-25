package com.devops.logmonitor.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * Web MVC configuration for the Log Monitoring system.
 *
 * <p>Configures Cross-Origin Resource Sharing (CORS) so that frontend
 * dashboards, Postman, and external monitoring tools can reach the API
 * without browser-level CORS blocks during development. In production,
 * restrict {@code allowedOrigins} to your actual frontend domain.</p>
 *
 * <p>Additional configuration (Jackson date format, OpenAPI, etc.)
 * can be added here as the project grows.</p>
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    /**
     * Global CORS filter applied before Spring Security or any servlet filter chain.
     *
     * <p><b>Development settings (current):</b> all origins, all headers, common HTTP methods.</p>
     * <p><b>Production recommendation:</b> replace {@code *} origins with explicit allowed domains
     * and tighten {@code allowedMethods} to only what the API exposes.</p>
     *
     * @return configured {@link CorsFilter} bean
     */
    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();

        // Allow requests from any origin (restrict in production)
        config.setAllowedOriginPatterns(List.of("*"));

        // HTTP methods exposed by this API
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));

        // Allow all request headers (e.g. Content-Type, Authorization)
        config.setAllowedHeaders(List.of("*"));

        // Expose response headers to JavaScript clients
        config.setExposedHeaders(List.of("Content-Disposition", "X-Total-Count"));

        // Allow cookies / credentials to be sent with cross-origin requests
        config.setAllowCredentials(true);

        // Cache preflight responses for 1 hour to reduce OPTIONS round-trips
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);

        return new CorsFilter(source);
    }
}
