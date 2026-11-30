package ma.enset.sdia.customer.command.aggregate;

import lombok.NoArgsConstructor;
import ma.enset.sdia.common.customer.CustomerCommands.CreateCustomerCommand;
import ma.enset.sdia.common.customer.CustomerCommands.UpdateCustomerCommand;
import ma.enset.sdia.common.customer.CustomerEvents.CustomerCreatedEvent;
import ma.enset.sdia.common.customer.CustomerEvents.CustomerUpdatedEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

/**
 * Agregat Client (partie Command). Son etat n'est jamais stocke tel quel :
 * il est reconstruit a partir des evenements lus dans Axon Server (Event Sourcing).
 */
@Aggregate
@NoArgsConstructor
public class CustomerAggregate {

    @AggregateIdentifier
    private String id;
    private String name;
    private String address;
    private String email;
    private String phone;

    @CommandHandler
    public CustomerAggregate(CreateCustomerCommand cmd) {
        validate(cmd.name(), cmd.email());
        apply(new CustomerCreatedEvent(cmd.id(), cmd.name().trim(), cmd.address(), cmd.email().trim(), cmd.phone()));
    }

    @CommandHandler
    public void handle(UpdateCustomerCommand cmd) {
        validate(cmd.name(), cmd.email());
        if (cmd.name().equals(name) && cmd.email().equals(email) && eq(cmd.address(), address) && eq(cmd.phone(), phone)) {
            throw new IllegalStateException("Aucune modification pour le client " + id);
        }
        apply(new CustomerUpdatedEvent(id, cmd.name().trim(), cmd.address(), cmd.email().trim(), cmd.phone()));
    }

    @EventSourcingHandler
    public void on(CustomerCreatedEvent e) {
        this.id = e.id();
        this.name = e.name();
        this.address = e.address();
        this.email = e.email();
        this.phone = e.phone();
    }

    @EventSourcingHandler
    public void on(CustomerUpdatedEvent e) {
        this.name = e.name();
        this.address = e.address();
        this.email = e.email();
        this.phone = e.phone();
    }

    private static void validate(String name, String email) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Le nom du client est obligatoire");
        if (email == null || !email.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$"))
            throw new IllegalArgumentException("Adresse mail invalide : " + email);
    }

    private static boolean eq(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }
}
