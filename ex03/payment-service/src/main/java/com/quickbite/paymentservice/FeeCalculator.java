package com.quickbite.paymentservice;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.stereotype.Component;

/** Transaction fee: 1.5% of the amount, at least 1,000 VND. */
@Component
public class FeeCalculator {

    static final BigDecimal RATE = new BigDecimal("0.015");
    static final BigDecimal MIN_FEE = new BigDecimal("1000");

    public BigDecimal fee(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        BigDecimal fee = amount.multiply(RATE).setScale(0, RoundingMode.HALF_UP);
        return fee.max(MIN_FEE);
    }
}
