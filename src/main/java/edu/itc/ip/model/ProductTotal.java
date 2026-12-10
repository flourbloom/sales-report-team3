package edu.itc.ip.model;

import java.math.BigDecimal;

public record ProductTotal(String sku, String productName,
        BigDecimal revenue, long quantity) {}
