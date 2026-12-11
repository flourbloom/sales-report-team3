package edu.itc.ip.engine;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Applies transfers/corrections between branch ledgers.
 *
 * <p>All production updates acquire both ledger monitors in alphabetical
 * branch-code order. This establishes one global lock order and prevents
 * circular wait.</p>
 */
public final class RevenueCorrections {
    private RevenueCorrections() {
    }

    /**
     * Moves amount from source to destination.
     * Both ledger monitors are held for the complete debit/credit operation.
     */
    public static void transfer(
            BranchLedger source,
            BranchLedger destination,
            BigDecimal amount) {

        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(destination, "destination");
        validateAmount(amount);

        if (source == destination) {
            return;
        }

        BranchLedger first = source.branchCode().compareTo(destination.branchCode()) < 0
                ? source : destination;
        BranchLedger second = first == source ? destination : source;

        synchronized (first) {
            synchronized (second) {
                source.adjustRevenue(amount.negate());
                destination.adjustRevenue(amount);
            }
        }
    }

    /**
     * Deliberately unsafe implementation used only by DeadlockDemo.
     * It locks source then destination, so opposing transfers can deadlock.
     */
    static void unsafeTransferForDemo(
            BranchLedger source,
            BranchLedger destination,
            BigDecimal amount,
            CountDownLatch bothThreadsHoldFirstLock) {

        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(destination, "destination");
        validateAmount(amount);

        if (source == destination) {
            return;
        }

        synchronized (source) {
            bothThreadsHoldFirstLock.countDown();
            try {
                if (!bothThreadsHoldFirstLock.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException(
                            "The other correction thread did not reach the lock barrier");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted at deadlock barrier", e);
            }

            // The opposite thread may hold destination and wait for source.
            synchronized (destination) {
                source.adjustRevenue(amount.negate());
                destination.adjustRevenue(amount);
            }
        }
    }

    private static void validateAmount(BigDecimal amount) {
        Objects.requireNonNull(amount, "amount");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Transfer amount cannot be negative");
        }
    }
}
