package ma.enset.sdia.order.kafka;

import java.math.BigDecimal;
import java.time.Instant;

/** Message publie dans le topic Kafka "orders" a chaque commande creee (consomme par analytics-service). */
public record OrderKafkaEvent(String orderId, String customerId, BigDecimal total, int lines, String status, Instant date) {}
