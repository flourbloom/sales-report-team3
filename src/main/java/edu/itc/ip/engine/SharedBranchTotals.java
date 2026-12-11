package edu.itc.ip.engine;

import edu.itc.ip.model.SaleTransaction;

/** One branch's totals shared by file-processing worker threads. */
public final class SharedBranchTotals {
    private final BranchAccumulator totals = new BranchAccumulator();

    /** All updates to the branch accumulator use this object's monitor. */
    public synchronized void add(SaleTransaction transaction) {
        totals.add(transaction);
    }

    /** Return a detached copy; callers cannot mutate the shared accumulator. */
    public synchronized BranchAccumulator snapshot() {
        return new BranchAccumulator().merge(totals);
    }
}
