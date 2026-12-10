# Lab-05 Challenge: Bounded Blocking Queue

## Design Questions

### 1. Why `while` and not `if` around `wait()`?

A thread waking up from `wait()` (or `Condition.await()`) must re-check the condition before proceeding for two reasons:

1. **Another thread may steal the condition first:** Between the moment `notifyAll()`/`signal()` wakes a thread and the moment that thread re-acquires the lock, another producer or consumer can enter and fill or empty the buffer again.
2. **Spurious wakeups:** The JVM and underlying OS condition variables can wake a waiting thread without a matching notification.

Using `while` guarantees the invariant (`items.size() < capacity` before `put`, `!items.isEmpty()` before `take`) actually holds when execution continues; `if` would only check once and could overflow or underflow the `ArrayDeque`.

### 2. Why `notifyAll()` and not `notify()` in `BoundedBuffer`?

`BoundedBuffer` has only one wait set (`this`) shared by both producers (waiting for space) and consumers (waiting for items). A `notify()` call wakes one arbitrary thread from that single wait set:

- If a consumer calls `notify()` after taking an item, it might wake another **consumer** instead of a waiting **producer**.
- That woken consumer sees the buffer is still empty and goes back to `wait()`, leaving the waiting producers asleep—eventually causing all threads to stall (missed signal / deadlock).

`notifyAll()` wakes every waiting thread so that at least one thread of the opposite role is guaranteed to re-check its condition and make progress.

### 3. Why is `signal()` sufficient in `ConditionBuffer`?

`ConditionBuffer` separates the two wait sets into two `Condition` objects on the same `ReentrantLock`: `notFull` (only producers await here) and `notEmpty` (only consumers await here).

- After `put()` adds an item, calling `notEmpty.signal()` wakes **only a consumer**, which can immediately consume the newly added item.
- After `take()` removes an item, calling `notFull.signal()` wakes **only a producer**, which can immediately fill the newly freed slot.

Because a signal can never wake the wrong kind of thread, waking one thread on the opposite condition is always sufficient and avoids the thundering-herd overhead of waking all waiters.
