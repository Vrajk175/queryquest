package com.queryquest.sandbox;

import java.util.Locale;

/**
 * First line of defence: checks the user's SQL text before it reaches the database.
 *
 * Rules:
 *  - not empty, not too long
 *  - exactly one statement (one optional trailing semicolon is fine)
 *  - must start with SELECT or WITH
 *
 * This is NOT the only protection. The database role that runs user queries is
 * read-only, has a statement timeout and can only read the practice schemas.
 * The validator exists mainly to give users clear, friendly messages.
 */
public final class QueryValidator {

    private final int maxLength;

    public QueryValidator(int maxLength) {
        this.maxLength = maxLength;
    }

    /**
     * @return the cleaned SQL (comments removed, trailing semicolon removed), ready to run
     * @throws QueryException with a user-friendly message if the SQL is not allowed
     */
    public String validate(String sql) {
        if (sql == null || sql.isBlank()) {
            throw new QueryException("The editor is empty. Write a SELECT query first.");
        }
        if (sql.length() > maxLength) {
            throw new QueryException("Your query is longer than " + maxLength + " characters. Try a shorter query.");
        }

        Scan scan = scan(sql);
        String cleaned = scan.text.strip();

        // Allow trailing semicolons, e.g. "SELECT 1;"
        while (cleaned.endsWith(";")) {
            cleaned = cleaned.substring(0, cleaned.length() - 1).strip();
        }
        if (cleaned.isEmpty()) {
            throw new QueryException("The editor only contains comments. Write a SELECT query first.");
        }
        if (scan(cleaned).semicolonsOutsideStrings > 0) {
            throw new QueryException("Run one query at a time. Remove the extra semicolon(s) and the second statement.");
        }

        String firstWord = firstWord(cleaned);
        if (!firstWord.equals("select") && !firstWord.equals("with")) {
            throw new QueryException("Only SELECT queries are allowed here (WITH ... SELECT is fine too). "
                    + "You can't change the practice data.");
        }
        return cleaned;
    }

    private static String firstWord(String sql) {
        int end = 0;
        while (end < sql.length() && Character.isLetter(sql.charAt(end))) {
            end++;
        }
        return sql.substring(0, end).toLowerCase(Locale.ROOT);
    }

    private record Scan(String text, int semicolonsOutsideStrings) {
    }

    /**
     * Walks the SQL once, removing -- and /* *\/ comments and counting semicolons,
     * while ignoring anything inside 'single-quoted' strings or "quoted identifiers".
     */
    private static Scan scan(String sql) {
        StringBuilder out = new StringBuilder(sql.length());
        int semicolons = 0;
        int i = 0;
        int n = sql.length();
        while (i < n) {
            char c = sql.charAt(i);
            char next = i + 1 < n ? sql.charAt(i + 1) : '\0';

            if (c == '-' && next == '-') {                      // line comment
                while (i < n && sql.charAt(i) != '\n') i++;
                out.append(' ');
            } else if (c == '/' && next == '*') {               // block comment
                int close = sql.indexOf("*/", i + 2);
                i = close < 0 ? n : close + 2;
                out.append(' ');
            } else if (c == '\'' || c == '"') {                 // string or quoted identifier
                char quote = c;
                out.append(c);
                i++;
                while (i < n) {
                    char d = sql.charAt(i);
                    out.append(d);
                    i++;
                    if (d == quote) {
                        if (i < n && sql.charAt(i) == quote) {  // escaped quote: '' or ""
                            out.append(quote);
                            i++;
                        } else {
                            break;
                        }
                    }
                }
            } else {
                if (c == ';') semicolons++;
                out.append(c);
                i++;
            }
        }
        return new Scan(out.toString(), semicolons);
    }
}
