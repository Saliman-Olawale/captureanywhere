package com.captureanywhere.hub.adapters.in.rest;

/** A comma is the standard. Excel expects a semicolon when Windows is in French. */
enum CsvSeparator {
    COMMA(","),
    SEMICOLON(";");

    final String character;

    CsvSeparator(String character) {
        this.character = character;
    }
}
