package ma.enset.sdia.analytics.web;

import ma.enset.sdia.analytics.model.OrderStats;
import ma.enset.sdia.analytics.stream.OrdersAnalyticsStream;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.state.QueryableStoreTypes;
import org.apache.kafka.streams.state.ReadOnlyWindowStore;
import org.apache.kafka.streams.state.WindowStoreIterator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.stream.binder.kafka.streams.InteractiveQueryService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

/**
 * Interactive Queries sur le state store Kafka Streams + diffusion temps reel en Server-Sent Events.
 */
@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final InteractiveQueryService queryService;
    private final long windowMs;
    private final int historyWindows;

    public AnalyticsController(InteractiveQueryService queryService,
                               @Value("${analytics.window-seconds:5}") long windowSeconds,
                               @Value("${analytics.history-windows:24}") int historyWindows) {
        this.queryService = queryService;
        this.windowMs = windowSeconds * 1000;
        this.historyWindows = historyWindows;
    }

    /** Fenetres des N dernieres periodes (les fenetres vides sont completees a 0 pour le graphique). */
    @GetMapping("/windows")
    public Map<String, Object> windows() {
        long now = Instant.now().toEpochMilli();
        long currentStart = now - (now % windowMs);
        long from = currentStart - (historyWindows - 1) * windowMs;
        Map<Long, OrderStats> found = new HashMap<>();
        try {
            ReadOnlyWindowStore<String, OrderStats> store =
                    queryService.getQueryableStore(OrdersAnalyticsStream.STORE, QueryableStoreTypes.windowStore());
            try (WindowStoreIterator<OrderStats> it = store.fetch(OrdersAnalyticsStream.KEY, Instant.ofEpochMilli(from), Instant.ofEpochMilli(now))) {
                while (it.hasNext()) {
                    KeyValue<Long, OrderStats> kv = it.next();
                    found.put(kv.key, new OrderStats(kv.value.getCount(), kv.value.getTotal(), kv.key, kv.key + windowMs));
                }
            }
        } catch (Exception e) {
            // store pas encore pret (demarrage ou rebalance) : on renvoie des fenetres vides
        }
        List<OrderStats> history = new ArrayList<>();
        for (long start = from; start <= currentStart; start += windowMs) {
            history.add(found.getOrDefault(start, new OrderStats(0, 0, start, start + windowMs)));
        }
        OrderStats current = history.get(history.size() - 1);
        OrderStats last = history.size() > 1 ? history.get(history.size() - 2) : current;
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("windowSeconds", windowMs / 1000);
        result.put("current", current);
        result.put("lastClosed", last);
        result.put("history", history);
        result.put("serverTime", now);
        return result;
    }

    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<Map<String, Object>> stream() {
        return Flux.interval(Duration.ZERO, Duration.ofSeconds(1)).map(i -> windows());
    }
}
