package ma.enset.sdia.common.customer;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

/** Commandes du micro-service Customer-Service (partie Command). */
public final class CustomerCommands {
    private CustomerCommands() {}

    public record CreateCustomerCommand(@TargetAggregateIdentifier String id, String name, String address,
                                        String email, String phone) {}

    public record UpdateCustomerCommand(@TargetAggregateIdentifier String id, String name, String address,
                                        String email, String phone) {}
}
