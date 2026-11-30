package ma.enset.sdia.customer.command.web;

import org.axonframework.eventhandling.DomainEventMessage;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Event Sourcing : relit depuis Axon Server l'historique complet des evenements d'un agregat. */
@RestController
public class EventStoreController {

    private final EventStore eventStore;

    public EventStoreController(EventStore eventStore) {
        this.eventStore = eventStore;
    }

    @GetMapping("/api/customers/commands/{id}/events")
    public List<Map<String, Object>> events(@PathVariable String id) {
        return eventStore.readEvents(id).asStream()
                .map(m -> {
                    Map<String, Object> e = new LinkedHashMap<>();
                    e.put("sequence", m.getSequenceNumber());
                    e.put("type", m.getPayloadType().getSimpleName());
                    e.put("aggregateType", m.getType());
                    e.put("timestamp", m.getTimestamp().toString());
                    e.put("payload", m.getPayload());
                    return e;
                })
                .toList();
    }
}
