package com.queryquest.sandbox;

import java.util.ArrayList;
import java.util.List;

/**
 * Decides if the user's answer is correct by comparing RESULTS, not query text.
 *
 *  - column count must match; column names are ignored (aliases don't matter)
 *  - values are compared after normalisation (see QueryRunner)
 *  - row order matters only when the question asks for a specific order
 */
public final class ResultComparator {

    public ComparisonResult compare(QueryResult expected, QueryResult actual, boolean orderMatters) {
        if (actual.truncated()) {
            return ComparisonResult.mismatch("Your query returned too many rows. "
                    + "Check your filters and join conditions.");
        }
        if (actual.columnCount() != expected.columnCount()) {
            return ComparisonResult.mismatch("Your result has " + actual.columnCount() + " column"
                    + plural(actual.columnCount()) + ", but the expected result has "
                    + expected.columnCount() + ". Check which columns the question asks for.");
        }

        List<String> mine = keys(actual.comparableRows());
        List<String> theirs = keys(expected.comparableRows());

        if (orderMatters && mine.equals(theirs)) {
            return ComparisonResult.match();
        }

        List<String> mineSorted = sorted(mine);
        List<String> theirsSorted = sorted(theirs);
        boolean sameRowsAnyOrder = mineSorted.equals(theirsSorted);

        if (!orderMatters && sameRowsAnyOrder) {
            return ComparisonResult.match();
        }
        if (orderMatters && sameRowsAnyOrder) {
            return ComparisonResult.mismatch("You have the right rows, but in the wrong order. "
                    + "Check your ORDER BY.");
        }
        if (mine.size() != theirs.size()) {
            return ComparisonResult.mismatch("You returned " + mine.size() + " row" + plural(mine.size())
                    + ", but the expected result has " + theirs.size() + ".");
        }
        return ComparisonResult.mismatch("You returned the right number of rows, but some values are different.");
    }

    /** One string per row. The separator can't appear in normal values. */
    private static List<String> keys(List<List<String>> rows) {
        List<String> keys = new ArrayList<>(rows.size());
        for (List<String> row : rows) {
            keys.add(String.join("\u001F", row));
        }
        return keys;
    }

    private static List<String> sorted(List<String> list) {
        List<String> copy = new ArrayList<>(list);
        copy.sort(null);
        return copy;
    }

    private static String plural(int n) {
        return n == 1 ? "" : "s";
    }
}
