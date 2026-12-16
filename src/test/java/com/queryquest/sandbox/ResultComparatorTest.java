package com.queryquest.sandbox;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ResultComparatorTest {

    private final ResultComparator comparator = new ResultComparator();

    private static QueryResult result(List<String> columns, List<List<String>> rows) {
        return new QueryResult(columns, rows, rows, false, 1);
    }

    private final QueryResult expected = result(List.of("name"),
            List.of(List.of("Aarav"), List.of("Ananya"), List.of("Rohan")));

    @Test
    void sameRowsSameOrderIsCorrect() {
        assertTrue(comparator.compare(expected, expected, true).correct());
    }

    @Test
    void columnNamesDoNotMatter() {
        QueryResult aliased = result(List.of("customer_name"), expected.rows());
        assertTrue(comparator.compare(expected, aliased, true).correct());
    }

    @Test
    void orderIgnoredUnlessRequired() {
        QueryResult shuffled = result(List.of("name"),
                List.of(List.of("Rohan"), List.of("Aarav"), List.of("Ananya")));
        assertTrue(comparator.compare(expected, shuffled, false).correct());

        ComparisonResult ordered = comparator.compare(expected, shuffled, true);
        assertFalse(ordered.correct());
        assertTrue(ordered.message().contains("wrong order"));
    }

    @Test
    void differentRowCountIsWrong() {
        QueryResult fewer = result(List.of("name"), List.of(List.of("Aarav")));
        ComparisonResult r = comparator.compare(expected, fewer, false);
        assertFalse(r.correct());
        assertTrue(r.message().contains("1 row"));
    }

    @Test
    void differentColumnCountIsWrong() {
        QueryResult extra = result(List.of("name", "city"),
                List.of(List.of("Aarav", "Mumbai"), List.of("Ananya", "Mumbai"), List.of("Rohan", "Mumbai")));
        assertFalse(comparator.compare(expected, extra, false).correct());
    }

    @Test
    void duplicatesAreCounted() {
        QueryResult withDuplicate = result(List.of("name"),
                List.of(List.of("Aarav"), List.of("Aarav"), List.of("Rohan")));
        assertFalse(comparator.compare(expected, withDuplicate, false).correct());
    }

    @Test
    void numbersAreNormalised() {
        assertTrue(QueryRunner.comparable(new java.math.BigDecimal("450.00"))
                .equals(QueryRunner.comparable(450)));
        assertTrue(QueryRunner.comparable(new java.math.BigDecimal("1083.750000000"))
                .equals("1083.75"));
    }
}
