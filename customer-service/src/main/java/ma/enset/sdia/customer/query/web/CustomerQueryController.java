package ma.enset.sdia.customer.query.web;

import ma.enset.sdia.common.customer.CustomerQueries.CustomerDTO;
import ma.enset.sdia.common.customer.CustomerQueries.CustomerList;
import ma.enset.sdia.common.customer.CustomerQueries.GetAllCustomersQuery;
import ma.enset.sdia.common.customer.CustomerQueries.GetCustomerByIdQuery;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Partie Query : les lectures passent par le Query Bus, jamais par l'agregat. */
@RestController
@RequestMapping("/api/customers/queries")
public class CustomerQueryController {

    private final QueryGateway queryGateway;

    public CustomerQueryController(QueryGateway queryGateway) {
        this.queryGateway = queryGateway;
    }

    @GetMapping
    public CompletableFuture<List<CustomerDTO>> all() {
        return queryGateway.query(new GetAllCustomersQuery(), ResponseTypes.instanceOf(CustomerList.class))
                .thenApply(CustomerList::items);
    }

    @GetMapping("/{id}")
    public CompletableFuture<CustomerDTO> byId(@PathVariable String id) {
        return queryGateway.query(new GetCustomerByIdQuery(id), ResponseTypes.instanceOf(CustomerDTO.class));
    }
}
