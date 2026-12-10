package edu.itc.ip.ingest;

import edu.itc.ip.model.SaleTransaction;

public interface TransactionParser {
    SaleTransaction parse(String line) throws InvalidRowException;
}
