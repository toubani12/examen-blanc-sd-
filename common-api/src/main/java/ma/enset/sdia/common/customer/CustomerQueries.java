package ma.enset.sdia.common.customer;

import java.util.List;

/** Requetes traitees par la partie Query de Customer-Service. */
public final class CustomerQueries {
    private CustomerQueries() {}

    public record GetAllCustomersQuery() {}

    public record GetCustomerByIdQuery(String id) {}

    /**
     * Enveloppe des reponses multiples : un champ type List<CustomerDTO> garde l'information generique
     * lors de la serialisation Jackson a travers Axon Server (une List brute arrive en LinkedHashMap).
     */
    public record CustomerList(List<CustomerDTO> items) {}

    public record CustomerDTO(String id, String name, String address, String email, String phone) {}
}
