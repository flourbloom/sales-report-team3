package edu.itc.ip.engine;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;

/**
 * Run with --deadlock to intentionally create two opposing lock acquisitions.
 * Run without arguments to demonstrate the corrected lock-order implementation.
 */
public final class DeadlockDemo {
    private DeadlockDemo() {
    }

    public static void main(String[] args) throws InterruptedException {
        BranchLedger pnh = new BranchLedger("PNH", new BigDecimal("1000.00"));
        BranchLedger rep = new BranchLedger("REP", new BigDecimal("1000.00"));

        if (args.length > 0 && "--deadlock".equals(args[0])) {
            demonstrateDeadlock(pnh, rep);
            return;
        }

        Thread forward = new Thread(
                () -> RevenueCorrections.transfer(
                        pnh, rep, new BigDecimal("100.00")),
                "correction-PNH-to-REP");

        Thread backward = new Thread(
                () -> RevenueCorrections.transfer(
                        rep, pnh, new BigDecimal("100.00")),
                "correction-REP-to-PNH");

        forward.start();
        backward.start();
        forward.join();
        backward.join();

        BigDecimal total = pnh.revenue().add(rep.revenue());
        System.out.println("PNH revenue = " + pnh.revenue());
        System.out.println("REP revenue = " + rep.revenue());
        System.out.println("combined revenue = " + total);

        if (total.compareTo(new BigDecimal("2000.00")) != 0) {
            throw new AssertionError("Combined revenue changed: " + total);
        }
    }

    private static void demonstrateDeadlock(
            BranchLedger pnh, BranchLedger rep) throws InterruptedException {

        CountDownLatch bothHoldFirstLock = new CountDownLatch(2);

        Thread first = new Thread(
                () -> RevenueCorrections.unsafeTransferForDemo(
                        pnh, rep, new BigDecimal("100.00"), bothHoldFirstLock),
                "deadlock-PNH-then-REP");

        Thread second = new Thread(
                () -> RevenueCorrections.unsafeTransferForDemo(
                        rep, pnh, new BigDecimal("100.00"), bothHoldFirstLock),
                "deadlock-REP-then-PNH");

        first.setDaemon(true);
        second.setDaemon(true);
        first.start();
        second.start();

        // Wait until both threads are blocked trying to acquire the other's lock.
        first.join(1000);
        second.join(1000);

        System.out.println("Intentional deadlock created.");
        System.out.println("Process ID: " + ProcessHandle.current().pid());
        System.out.println("Capture the thread dump with:");
        System.out.println("jcmd " + ProcessHandle.current().pid() + " Thread.print");
        System.out.println("Leave this process running until the dump is captured.");
        new CountDownLatch(1).await();
    }
}
