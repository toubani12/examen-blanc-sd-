package ma.enset.sdia.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Routes statiques vers les micro-services enregistres dans Eureka (lb:// = load balancing cote client).
 * Le jeton JWT (header Authorization) est transmis tel quel aux services, qui le valident eux-memes.
 */
@Configuration
public class GatewayConfig {

    @Bean
    RouteLocator routes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("customer-service", r -> r.path("/api/customers/**").uri("lb://CUSTOMER-SERVICE"))
                .route("inventory-service", r -> r.path("/api/products/**", "/api/categories/**").uri("lb://INVENTORY-SERVICE"))
                .route("order-service", r -> r.path("/api/orders/**").uri("lb://ORDER-SERVICE"))
                .route("analytics-service", r -> r.path("/api/analytics/**").uri("lb://ANALYTICS-SERVICE"))
                .build();
    }

    @Bean
    CorsWebFilter corsWebFilter(@Value("${ecom.cors.allowed-origins:http://localhost:4200}") List<String> origins) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(origins);
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("*"));
        cors.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return new CorsWebFilter(source);
    }
}
