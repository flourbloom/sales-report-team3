package edu.itc.ip;

public class Main {
    private static int count = 0;
    public static synchronized void incrementCount() {
        count++;
    }
    public static synchronized int getCount() {
        return count;
    }
    public static void main(String[] args) throws InterruptedException {
        Runnable work = () -> {
            for (int i = 0; i < 100_000; i++) {
                incrementCount();                  // read, add 1, write back
            }
        };
        Thread t1 = new Thread(work, "cashier-1");
        Thread t2 = new Thread(work, "cashier-2");
        t1.start();
        t2.start();
        t1.join();
        t2.join();
        System.out.println("expected 200000, got " + getCount());
    }
}