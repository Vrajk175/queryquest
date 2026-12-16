package com.queryquest.sandbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class QueryValidatorTest {

    private final QueryValidator validator = new QueryValidator(5000);

    @Test
    void acceptsSelectAndWith() {
        assertEquals("SELECT 1", validator.validate("SELECT 1"));
        assertEquals("select name from customers", validator.validate("  select name from customers;  "));
        assertEquals("WITH t AS (SELECT 1) SELECT * FROM t", validator.validate("WITH t AS (SELECT 1) SELECT * FROM t;"));
    }

    @Test
    void removesComments() {
        assertEquals("SELECT 1", validator.validate("-- my answer\nSELECT 1 /* done */"));
    }

    @Test
    void allowsSemicolonInsideString() {
        assertEquals("SELECT 'a;b'", validator.validate("SELECT 'a;b';"));
        assertEquals("SELECT 'it''s; fine'", validator.validate("SELECT 'it''s; fine'"));
    }

    @Test
    void rejectsEmptyAndCommentOnly() {
        assertThrows(QueryException.class, () -> validator.validate(""));
        assertThrows(QueryException.class, () -> validator.validate("   "));
        assertThrows(QueryException.class, () -> validator.validate("-- nothing here"));
    }

    @Test
    void rejectsNonSelectStatements() {
        assertThrows(QueryException.class, () -> validator.validate("DROP TABLE orders"));
        assertThrows(QueryException.class, () -> validator.validate("DELETE FROM orders"));
        assertThrows(QueryException.class, () -> validator.validate("update staff set salary = 1"));
        assertThrows(QueryException.class, () -> validator.validate("SET statement_timeout = 0"));
        assertThrows(QueryException.class, () -> validator.validate("/* SELECT */ DELETE FROM orders"));
    }

    @Test
    void rejectsMultipleStatements() {
        assertThrows(QueryException.class, () -> validator.validate("SELECT 1; DROP TABLE orders"));
        assertThrows(QueryException.class, () -> validator.validate("SELECT 1; SELECT 2;"));
    }

    @Test
    void rejectsTooLong() {
        QueryValidator small = new QueryValidator(20);
        assertThrows(QueryException.class, () -> small.validate("SELECT * FROM customers WHERE id = 1"));
    }
}
