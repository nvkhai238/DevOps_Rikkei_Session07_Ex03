package com.quickbite.paymentservice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class FeeCalculatorTest {

    private final FeeCalculator calculator = new FeeCalculator();

    @Test
    void percentageFeeForLargeAmount() {
        assertEquals(new BigDecimal("1500"), calculator.fee(new BigDecimal("100000")));
    }

    @Test
    void minimumFeeForSmallAmount() {
        assertEquals(new BigDecimal("1000"), calculator.fee(new BigDecimal("20000")));
    }

    @Test
    void rejectsNonPositiveAmount() {
        assertThrows(IllegalArgumentException.class, () -> calculator.fee(BigDecimal.ZERO));
    }
}
