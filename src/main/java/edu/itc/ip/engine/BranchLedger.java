package edu.itc.ip.engine;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * A branch revenue ledger.
 *
 * <p>The revenue balance is guarded by this object's monitor. Callers that
 * need to update two ledgers must hold both monitors before changing either
 * balance.</p>
 */
public final class BranchLedger {
    private final String branchCode;
    private BigDecimal revenue;

    public BranchLedger(String branchCode, BigDecimal openingRevenue) {
        this.branchCode = Objects.requireNonNull(branchCode, "branchCode");
        this.revenue = Objects.requireNonNull(openingRevenue, "openingRevenue");

        if (branchCode.isBlank()) {
            throw new IllegalArgumentException("Branch code cannot be blank");
        }
    }

    public String branchCode() {
        return branchCode;
    }

    public synchronized BigDecimal revenue() {
        return revenue;
    }

    /**
     * Changes the balance. The caller must already hold this ledger's monitor.
     */
    void adjustRevenue(BigDecimal amount) {
        if (!Thread.holdsLock(this)) {
            throw new IllegalMonitorStateException(
                    "This ledger must be locked before changing its revenue");
        }
        revenue = revenue.add(amount);
    }
}
