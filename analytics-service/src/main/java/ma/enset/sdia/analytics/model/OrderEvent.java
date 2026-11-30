package ma.enset.sdia.analytics.model;

import java.math.BigDecimal;
import java.time.Instant;

/** Message lu dans le topic "orders" (publie par order-service). */
public record OrderEvent(String orderId, String customerId, BigDecimal total, int lines, String status, Instant date) {}
