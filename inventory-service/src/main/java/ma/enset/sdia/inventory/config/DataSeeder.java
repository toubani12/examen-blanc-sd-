package ma.enset.sdia.inventory.config;

import lombok.extern.slf4j.Slf4j;
import ma.enset.sdia.common.inventory.InventoryCommands.CreateCategoryCommand;
import ma.enset.sdia.common.inventory.InventoryCommands.CreateProductCommand;
import ma.enset.sdia.common.inventory.ProductState;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.List;

/** Catalogue initial a identifiants fixes (idempotent grace a l'Event Store). */
@Configuration
@Slf4j
public class DataSeeder {

    @Bean
    ApplicationRunner seedInventory(CommandGateway gateway) {
        return args -> {
            List<Object> commands = List.of(
                    new CreateCategoryCommand("CAT-INFO", "Informatique", "Ordinateurs, ecrans et accessoires"),
                    new CreateCategoryCommand("CAT-TEL", "Telephonie", "Smartphones et objets connectes"),
                    new CreateCategoryCommand("CAT-MAISON", "Maison", "Electromenager et cuisine"),
                    new CreateProductCommand("P-001", "MacBook Pro 14 M4", new BigDecimal("21990.00"), 15, ProductState.DISPONIBLE, "CAT-INFO"),
                    new CreateProductCommand("P-002", "Ecran Dell 27 4K", new BigDecimal("3890.00"), 40, ProductState.DISPONIBLE, "CAT-INFO"),
                    new CreateProductCommand("P-003", "Clavier Logitech MX Keys", new BigDecimal("1190.00"), 120, ProductState.DISPONIBLE, "CAT-INFO"),
                    new CreateProductCommand("P-004", "iPhone 17", new BigDecimal("11490.00"), 25, ProductState.DISPONIBLE, "CAT-TEL"),
                    new CreateProductCommand("P-005", "Galaxy Watch 8", new BigDecimal("3290.00"), 0, ProductState.PRODUCTION, "CAT-TEL"),
                    new CreateProductCommand("P-006", "Machine a cafe Delonghi", new BigDecimal("4590.00"), 18, ProductState.DISPONIBLE, "CAT-MAISON"),
                    new CreateProductCommand("P-007", "Robot Moulinex i-Companion", new BigDecimal("6990.00"), 0, ProductState.ABANDON, "CAT-MAISON"));
            for (Object cmd : commands) {
                try {
                    gateway.sendAndWait(cmd);
                    log.info("Donnee initiale creee : {}", cmd);
                } catch (Exception e) {
                    log.info("Deja present dans l'Event Store : {}", cmd.getClass().getSimpleName());
                }
            }
        };
    }
}
