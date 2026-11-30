package ma.enset.sdia.analytics.stream;

import ma.enset.sdia.analytics.model.OrderEvent;
import ma.enset.sdia.analytics.model.OrderStats;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.utils.Bytes;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.kstream.*;
import org.apache.kafka.streams.state.WindowStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.support.serializer.JsonSerde;

import java.time.Duration;
import java.util.function.Function;

/**
 * Topologie Kafka Streams (Spring Cloud Stream, binder kafka-streams) :
 * orders (KStream) -> re-cle unique "ALL" -> fenetres tumbling de 5 s -> aggregate(count, total)
 *   -> state store interrogeable "orders-stats-store" + topic de sortie "orders-analytics".
 */
@Configuration
public class OrdersAnalyticsStream {

    public static final String STORE = "orders-stats-store";
    public static final String KEY = "ALL";

    @Bean
    public Function<KStream<String, OrderEvent>, KStream<String, OrderStats>> ordersAnalytics(
            @Value("${analytics.window-seconds:5}") long windowSeconds) {
        JsonSerde<OrderEvent> orderSerde = new JsonSerde<>(OrderEvent.class).noTypeInfo().ignoreTypeHeaders();
        JsonSerde<OrderStats> statsSerde = new JsonSerde<>(OrderStats.class).noTypeInfo().ignoreTypeHeaders();
        return orders -> orders
                .filter((k, o) -> o != null && o.total() != null)
                .selectKey((k, o) -> KEY)
                .groupByKey(Grouped.with(Serdes.String(), orderSerde))
                .windowedBy(TimeWindows.ofSizeWithNoGrace(Duration.ofSeconds(windowSeconds)))
                .aggregate(OrderStats::new,
                        (key, order, stats) -> stats.add(order),
                        Materialized.<String, OrderStats, WindowStore<Bytes, byte[]>>as(STORE)
                                .withKeySerde(Serdes.String())
                                .withValueSerde(statsSerde))
                .toStream()
                .map((windowedKey, stats) -> KeyValue.pair(windowedKey.key() + "@" + windowedKey.window().start(),
                        new OrderStats(stats.getCount(), stats.getTotal(), windowedKey.window().start(), windowedKey.window().end())));
    }
}
