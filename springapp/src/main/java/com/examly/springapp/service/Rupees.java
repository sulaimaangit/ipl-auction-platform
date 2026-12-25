package com.examly.springapp.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Writes amounts in messages the way the website does (see money.ts), such as ₹2.05 crore or ₹12,34,567. */
public final class Rupees {

    private static final BigDecimal LAKH = new BigDecimal(100_000);
    private static final BigDecimal CRORE = new BigDecimal(10_000_000);

    private Rupees() {
    }

    public static String format(BigDecimal amount) {
        boolean crores = amount.compareTo(CRORE) >= 0;
        BigDecimal unit = crores ? CRORE : LAKH;
        // Never rounds: an amount that does not fit in two decimals is written in full.
        if (amount.compareTo(unit) >= 0 && amount.remainder(unit.movePointLeft(2)).signum() == 0) {
            return "₹" + withCommas(amount.divide(unit)) + (crores ? " crore" : " lakh");
        }
        return "₹" + withCommas(amount);
    }

    /** Three digits, then groups of two. Java's own number formats cannot do this. */
    private static String withCommas(BigDecimal number) {
        String digits = number.setScale(0, RoundingMode.DOWN).toPlainString();
        String fraction = number.stripTrailingZeros().scale() > 0
                ? number.remainder(BigDecimal.ONE).stripTrailingZeros().toPlainString().substring(1)
                : "";
        int lastThree = digits.length() - 3;
        if (lastThree <= 0) {
            return digits + fraction;
        }
        String groups = digits.substring(0, lastThree).replaceAll("\\B(?=(\\d\\d)+$)", ",");
        return groups + "," + digits.substring(lastThree) + fraction;
    }
}
