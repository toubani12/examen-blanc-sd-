package ma.enset.sdia.common.customer;

/** Evenements metier publies dans l'Event Store (Axon Server). */
public final class CustomerEvents {
    private CustomerEvents() {}

    public record CustomerCreatedEvent(String id, String name, String address, String email, String phone) {}

    public record CustomerUpdatedEvent(String id, String name, String address, String email, String phone) {}
}
