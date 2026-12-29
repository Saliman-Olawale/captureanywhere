package com.captureanywhere.hub.adapters.in.rest;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CsvCellTest {

    @Test
    void leavesOrdinaryTextUnchanged() {
        assertThat(CsvCell.text("Kouassi Aké")).isEqualTo("Kouassi Aké");
    }

    @Test // TC-40-04
    void quotesACellThatContainsAComma() {
        assertThat(CsvCell.text("Acme, Inc.")).isEqualTo("\"Acme, Inc.\"");
    }

    @Test // TC-40-19
    void quotesACellThatContainsASemicolon() {
        assertThat(CsvCell.text("Acme; Inc.")).isEqualTo("\"Acme; Inc.\"");
    }

    @Test // TC-40-05
    void doublesTheQuotesInsideACell() {
        assertThat(CsvCell.text("Said \"call me\"")).isEqualTo("\"Said \"\"call me\"\"\"");
    }

    @ParameterizedTest // TC-40-06
    @ValueSource(strings = {"line 1\nline 2", "line 1\r\nline 2"})
    void quotesACellThatContainsALineBreak(String notes) {
        assertThat(CsvCell.text(notes)).isEqualTo("\"" + notes + "\"");
    }

    @ParameterizedTest // TC-40-09
    @ValueSource(strings = {"=1+1", "+SUM(A1)", "-2*3", "@cmd", "\tx"})
    void neutralisesAFormula(String value) {
        assertThat(CsvCell.text(value)).isEqualTo("'" + value);
    }

    @ParameterizedTest // TC-40-09
    @ValueSource(strings = {"=A1,B1", "\rx", "\nx"})
    void neutralisesBeforeQuoting(String value) {
        assertThat(CsvCell.text(value)).isEqualTo("\"'" + value + "\"");
    }

    @ParameterizedTest // TC-40-10
    @ValueSource(strings = {"+1 202 555 0143", "(202) 555-0143", "2025550143"})
    void keepsARealPhoneNumber(String phone) {
        assertThat(CsvCell.phone(phone)).isEqualTo(phone);
    }

    @ParameterizedTest // TC-40-10
    @ValueSource(strings = {"+1+1", "=1+1"})
    void neutralisesAPhoneThatIsAFormula(String phone) {
        assertThat(CsvCell.phone(phone)).isEqualTo("'" + phone);
    }

    @ParameterizedTest // TC-40-11
    @NullAndEmptySource
    void writesAnEmptyCellForAMissingValue(String value) {
        assertThat(CsvCell.text(value)).isEmpty();
        assertThat(CsvCell.phone(value)).isEmpty();
    }
}
