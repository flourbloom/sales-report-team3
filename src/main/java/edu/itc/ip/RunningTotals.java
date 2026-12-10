package edu.itc.ip;

import java.math.BigDecimal;
import java.util.Map;

import edu.itc.ip.model.SaleTransaction;

/**
 * Live totals for the whole chain, updated by many worker threads.
 * add() is called from many threads at the same time; the getters
 * are called after all workers have finished.
 */
public interface RunningTotals {
    void add(SaleTransaction t);

    long rows();

    BigDecimal revenue();

    Map<String, BigDecimal> revenueByCategory();
}
