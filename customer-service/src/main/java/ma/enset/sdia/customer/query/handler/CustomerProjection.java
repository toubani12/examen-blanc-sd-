package ma.enset.sdia.customer.query.handler;

import lombok.extern.slf4j.Slf4j;
import ma.enset.sdia.common.customer.CustomerEvents.CustomerCreatedEvent;
import ma.enset.sdia.common.customer.CustomerEvents.CustomerUpdatedEvent;
import ma.enset.sdia.common.customer.CustomerQueries.CustomerDTO;
import ma.enset.sdia.common.customer.CustomerQueries.CustomerList;
import ma.enset.sdia.common.customer.CustomerQueries.GetAllCustomersQuery;
import ma.enset.sdia.common.customer.CustomerQueries.GetCustomerByIdQuery;
import ma.enset.sdia.customer.query.entity.Customer;
import ma.enset.sdia.customer.query.repository.CustomerRepository;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.ResetHandler;
import org.axonframework.eventhandling.Timestamp;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Partie Query : met a jour la base de lecture a chaque evenement et repond aux requetes du Query Bus.
 * Le tracking processor "customers" peut etre rejoue (reset) pour reconstruire la base depuis l'Event Store.
 */
@Service
@Slf4j
@ProcessingGroup("customers")
@Transactional
public class CustomerProjection {

    private final CustomerRepository repository;

    public CustomerProjection(CustomerRepository repository) {
        this.repository = repository;
    }

    @EventHandler
    public void on(CustomerCreatedEvent e, @Timestamp Instant ts) {
        log.info("Projection <- CustomerCreatedEvent {}", e.id());
        repository.save(Customer.builder().id(e.id()).name(e.name()).address(e.address())
                .email(e.email()).phone(e.phone()).createdAt(ts).updatedAt(ts).build());
    }

    @EventHandler
    public void on(CustomerUpdatedEvent e, @Timestamp Instant ts) {
        log.info("Projection <- CustomerUpdatedEvent {}", e.id());
        Customer c = repository.findById(e.id()).orElseThrow();
        c.setName(e.name());
        c.setAddress(e.address());
        c.setEmail(e.email());
        c.setPhone(e.phone());
        c.setUpdatedAt(ts);
    }

    @ResetHandler
    public void reset() {
        repository.deleteAll();
    }

    @QueryHandler
    @Transactional(readOnly = true)
    public CustomerList handle(GetAllCustomersQuery q) {
        return new CustomerList(repository.findAll().stream().map(CustomerProjection::toDto).toList());
    }

    @QueryHandler
    @Transactional(readOnly = true)
    public CustomerDTO handle(GetCustomerByIdQuery q) {
        return repository.findById(q.id()).map(CustomerProjection::toDto)
                .orElseThrow(() -> new IllegalArgumentException("Client introuvable : " + q.id()));
    }

    private static CustomerDTO toDto(Customer c) {
        return new CustomerDTO(c.getId(), c.getName(), c.getAddress(), c.getEmail(), c.getPhone());
    }
}
