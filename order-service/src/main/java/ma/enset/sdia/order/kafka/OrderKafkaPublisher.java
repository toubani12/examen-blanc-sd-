package ma.enset.sdia.order.kafka;

import lombok.extern.slf4j.Slf4j;
import ma.enset.sdia.common.order.OrderEvents.OrderCreatedEvent;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.DisallowReplay;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Pont Axon -> Kafka : chaque OrderCreatedEvent de l'Event Store est republie dans le topic Kafka "orders".
 * Processing group separe (et non rejouable) pour ne pas republier l'historique lors d'un reset de la projection.
 */
@Component
@Slf4j
@ProcessingGroup("kafka-publisher")
public class OrderKafkaPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topic;

    public OrderKafkaPublisher(KafkaTemplate<String, Object> kafkaTemplate, @Value("${ecom.kafka.orders-topic:orders}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @EventHandler
    @DisallowReplay
    public void on(OrderCreatedEvent e) {
        OrderKafkaEvent msg = new OrderKafkaEvent(e.id(), e.customerId(), e.total(), e.lines().size(), e.status().name(), e.orderDate());
        kafkaTemplate.send(topic, e.id(), msg);
        log.info("Kafka -> topic {} : commande {} ({} MAD)", topic, e.id(), e.total());
    }
}
