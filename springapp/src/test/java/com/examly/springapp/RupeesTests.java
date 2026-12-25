package com.examly.springapp;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.examly.springapp.service.Rupees;

class RupeesTests {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "0|₹0", "400.00|₹400", "400.50|₹400.5", "1100|₹1,100", "99999|₹99,999",
            "3000000.00|₹30 lakh", "20500000|₹2.05 crore", "310000000.00|₹31 crore", "12345670000000|₹12,34,567 crore",
            "1234567|₹12,34,567", "205000001|₹20,50,00,001",
    })
    void amountsAreWrittenTheIndianWay(BigDecimal amount, String text) {
        assertThat(Rupees.format(amount)).isEqualTo(text);
    }
}
