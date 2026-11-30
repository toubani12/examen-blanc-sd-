package ma.enset.sdia.customer.command.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import ma.enset.sdia.common.customer.CustomerCommands.CreateCustomerCommand;
import ma.enset.sdia.common.customer.CustomerCommands.UpdateCustomerCommand;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Partie Command : les requetes HTTP sont traduites en commandes envoyees sur le Command Bus (Axon Server). */
@RestController
@RequestMapping("/api/customers/commands")
public class CustomerCommandController {

    private final CommandGateway commandGateway;

    public CustomerCommandController(CommandGateway commandGateway) {
        this.commandGateway = commandGateway;
    }

    public record CustomerRequest(@NotBlank String name, String address, @NotBlank @Email String email, String phone) {}

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public CompletableFuture<Map<String, String>> create(@Valid @RequestBody CustomerRequest r) {
        String id = "C-" + UUID.randomUUID().toString().substring(0, 8);
        return commandGateway.<String>send(new CreateCustomerCommand(id, r.name(), r.address(), r.email(), r.phone()))
                .thenApply(createdId -> Map.of("id", createdId));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CompletableFuture<Map<String, String>> update(@PathVariable String id, @Valid @RequestBody CustomerRequest r) {
        return commandGateway.send(new UpdateCustomerCommand(id, r.name(), r.address(), r.email(), r.phone()))
                .thenApply(x -> Map.of("id", id, "result", "updated"));
    }
}
