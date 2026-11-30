package ma.enset.sdia.analytics.model;

/** Agregat d'une fenetre temporelle : nombre de commandes et chiffre d'affaires cumule. */
public class OrderStats {
    private long count;
    private double total;
    private long windowStart;
    private long windowEnd;

    public OrderStats() {}

    public OrderStats(long count, double total, long windowStart, long windowEnd) {
        this.count = count;
        this.total = total;
        this.windowStart = windowStart;
        this.windowEnd = windowEnd;
    }

    public OrderStats add(OrderEvent e) {
        this.count++;
        this.total = Math.round((this.total + e.total().doubleValue()) * 100.0) / 100.0;
        return this;
    }

    public long getCount() { return count; }
    public void setCount(long count) { this.count = count; }
    public double getTotal() { return total; }
    public void setTotal(double total) { this.total = total; }
    public long getWindowStart() { return windowStart; }
    public void setWindowStart(long windowStart) { this.windowStart = windowStart; }
    public long getWindowEnd() { return windowEnd; }
    public void setWindowEnd(long windowEnd) { this.windowEnd = windowEnd; }
}
