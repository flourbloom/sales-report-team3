package edu.itc.ip.ingest;

import java.math.BigDecimal;
import java.time.LocalDate;

import edu.itc.ip.model.PaymentMethod;
import edu.itc.ip.model.SaleTransaction;

/** Stateless, therefore safe to share between threads. */
public final class CsvTransactionParser implements TransactionParser {
    @Override
    public SaleTransaction parse(String line) throws InvalidRowException {
        String[] f = line.split(",", -1);
        if (f.length != 10) {
            throw new InvalidRowException("expected 10 fields: " + line);
        }
        try {
            var t = new SaleTransaction(f[0], LocalDate.parse(f[1]), f[2],
                    f[3], f[4], f[5], Integer.parseInt(f[6]),
                    new BigDecimal(f[7]), new BigDecimal(f[8]),
                    PaymentMethod.valueOf(f[9]));
            if (t.quantity() <= 0 || t.unitPrice().signum() < 0
                    || t.discount().signum() < 0) {
                throw new InvalidRowException("bad amounts: " + line);
            }
            return t;
        } catch (RuntimeException e) {
            throw new InvalidRowException(e.getMessage() + ": " + line);
        }
    }
}
