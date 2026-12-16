package com.queryquest.sandbox;

import java.util.List;

/**
 * The result of running a query in the sandbox.
 *
 * @param columns        column names, in order
 * @param rows           values formatted for display (null = SQL NULL)
 * @param comparableRows the same values normalised for comparing answers
 *                       (numbers rounded to 4 decimals, trailing zeros removed)
 * @param truncated      true if the query returned more rows than the limit
 * @param millis         how long the query took
 */
public record QueryResult(
        List<String> columns,
        List<List<String>> rows,
        List<List<String>> comparableRows,
        boolean truncated,
        long millis) {

    public int rowCount() {
        return rows.size();
    }

    public int columnCount() {
        return columns.size();
    }
}
