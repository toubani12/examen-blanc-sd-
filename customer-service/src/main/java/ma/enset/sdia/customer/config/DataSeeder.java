package ma.enset.sdia.customer.config;

import lombok.extern.slf4j.Slf4j;
import ma.enset.sdia.common.customer.CustomerCommands.CreateCustomerCommand;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Jeu de donnees initial. Les identifiants sont fixes : au second demarrage, Axon Server refuse de recreer
 * un agregat deja present dans l'Event Store, donc les clients ne sont jamais dupliques.
 */
@Configuration
@Slf4j
public class DataSeeder {

    @Bean
    ApplicationRunner seedCustomers(CommandGateway gateway) {
        return args -> List.of(
                new CreateCustomerCommand("C-001", "Badr Eddine Toubani", "12 Bd Zerktouni, Casablanca", "badr@ecom.ma", "+212600000001"),
                new CreateCustomerCommand("C-002", "Salma Bennani", "45 Av. Hassan II, Rabat", "salma@ecom.ma", "+212600000002"),
                new CreateCustomerCommand("C-003", "Youssef Alaoui", "8 Rue de Fes, Mohammedia", "youssef@ecom.ma", "+212600000003"),
                new CreateCustomerCommand("C-004", "Imane El Idrissi", "3 Bd Mohammed V, Marrakech", "imane@ecom.ma", "+212600000004")
        ).forEach(cmd -> {
            try {
                gateway.sendAndWait(cmd);
                log.info("Client initial cree : {}", cmd.id());
            } catch (Exception e) {
                log.info("Client {} deja present dans l'Event Store", cmd.id());
            }
        });
    }
}
