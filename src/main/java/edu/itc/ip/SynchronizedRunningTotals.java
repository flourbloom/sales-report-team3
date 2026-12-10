package edu.itc.ip;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import edu.itc.ip.model.SaleTransaction;

/** Fix 1: every access to the three fields holds the lock of "this". */
public final class SynchronizedRunningTotals implements RunningTotals {
    // all three fields: guarded by "this"
    private long rows;
    private BigDecimal revenue = BigDecimal.ZERO;
    private final Map<String, BigDecimal> byCategory = new HashMap<>();

    @Override
    public void add(SaleTransaction t) {
        BigDecimal r = t.revenue(); // no shared data: outside
        synchronized (this) { // one thread at a time
            rows++;
            revenue = revenue.add(r);
            byCategory.merge(t.category(), r, BigDecimal::add);
        }
    }

    @Override
    public synchronized long rows() {
        return rows;
    }
    // revenue() and revenueByCategory(): also synchronized

    @Override
    public synchronized BigDecimal revenue() {
        return revenue;
    }

    @Override
    public synchronized Map<String, BigDecimal> revenueByCategory() {
        return new HashMap<>(byCategory);
    }
}
