package com.queryquest.sandbox;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import javax.sql.DataSource;

/**
 * Runs SQL in the sandbox database.
 *
 * Every query:
 *  - uses the read-only sandbox role (configured in the database itself)
 *  - runs in a READ ONLY transaction that is ALWAYS rolled back
 *  - has a statement timeout and a maximum number of rows
 *  - sees only the question's dataset schema through search_path
 */
public final class QueryRunner implements AutoCloseable {

    private static final Pattern SCHEMA_NAME = Pattern.compile("[a-z_][a-z0-9_]{0,62}");
    private static final String NULL_KEY = "\u0000NULL";

    private final DataSource dataSource;
    private final int timeoutSeconds;
    private final int maxRows;

    public QueryRunner(DataSource dataSource, int timeoutSeconds, int maxRows) {
        this.dataSource = dataSource;
        this.timeoutSeconds = timeoutSeconds;
        this.maxRows = maxRows;
    }

    /** Runs an already-validated query against one dataset schema. */
    public QueryResult run(String schema, String sql) {
        requireSafeSchemaName(schema);
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            connection.setReadOnly(true);
            try (Statement statement = connection.createStatement()) {
                // schema is checked against SCHEMA_NAME above and comes from our own questions table
                statement.execute("SET LOCAL search_path TO " + schema);
                statement.execute("SET LOCAL statement_timeout = '" + timeoutSeconds + "s'");
                statement.setQueryTimeout(timeoutSeconds + 2);   // client-side safety net
                statement.setMaxRows(maxRows + 1);               // +1 so we can tell if it was cut off

                long start = System.nanoTime();
                boolean returnsRows = statement.execute(sql);
                if (!returnsRows) {
                    throw new QueryException("Your query didn't return any rows to show.");
                }
                try (ResultSet resultSet = statement.getResultSet()) {
                    QueryResult result = read(resultSet, (System.nanoTime() - start) / 1_000_000);
                    return result;
                }
            } finally {
                connection.rollback();   // never keep anything a query did, even session settings
            }
        } catch (SQLException e) {
            throw new QueryException(friendlyMessage(e), e);
        }
    }

    /** Lists the tables of a dataset with their columns and a few sample rows. */
    public List<TablePreview> preview(String schema, int sampleRows) {
        requireSafeSchemaName(schema);
        Map<String, List<TablePreview.Column>> tables = new LinkedHashMap<>();
        String columnsSql = """
                SELECT table_name, column_name, data_type
                FROM information_schema.columns
                WHERE table_schema = ?
                ORDER BY table_name, ordinal_position
                """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(columnsSql)) {
            connection.setReadOnly(true);
            statement.setString(1, schema);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    tables.computeIfAbsent(rs.getString(1), k -> new ArrayList<>())
                          .add(new TablePreview.Column(rs.getString(2), rs.getString(3)));
                }
            }
        } catch (SQLException e) {
            throw new QueryException("Couldn't load the tables for this question.", e);
        }

        List<TablePreview> previews = new ArrayList<>();
        for (Map.Entry<String, List<TablePreview.Column>> table : tables.entrySet()) {
            String quotedName = "\"" + table.getKey().replace("\"", "\"\"") + "\"";
            QueryResult sample = run(schema, "SELECT * FROM " + quotedName + " LIMIT " + sampleRows);
            previews.add(new TablePreview(table.getKey(), table.getValue(), sample));
        }
        return previews;
    }

    private QueryResult read(ResultSet rs, long millis) throws SQLException {
        ResultSetMetaData meta = rs.getMetaData();
        int columnCount = meta.getColumnCount();
        List<String> columns = new ArrayList<>(columnCount);
        for (int i = 1; i <= columnCount; i++) {
            columns.add(meta.getColumnLabel(i));
        }

        List<List<String>> rows = new ArrayList<>();
        List<List<String>> comparable = new ArrayList<>();
        boolean truncated = false;
        while (rs.next()) {
            if (rows.size() == maxRows) {
                truncated = true;
                break;
            }
            List<String> row = new ArrayList<>(columnCount);
            List<String> keyRow = new ArrayList<>(columnCount);
            for (int i = 1; i <= columnCount; i++) {
                Object value = rs.getObject(i);
                row.add(display(value));
                keyRow.add(comparable(value));
            }
            rows.add(row);
            comparable.add(keyRow);
        }
        return new QueryResult(columns, rows, comparable, truncated, millis);
    }

    /** How a value is shown in the output table. */
    static String display(Object value) {
        if (value == null) return null;
        if (value instanceof BigDecimal bd) {
            return bd.scale() > 4 ? bd.setScale(4, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
                                  : bd.toPlainString();
        }
        if (value instanceof Double || value instanceof Float) {
            return comparable(value);
        }
        return value.toString();
    }

    /**
     * How a value is compared when checking answers, so that 450, 450.0 and 450.00
     * are all equal, and AVG results with long decimals compare sensibly.
     */
    static String comparable(Object value) {
        if (value == null) return NULL_KEY;
        if (value instanceof Number number) {
            BigDecimal bd = new BigDecimal(number.toString()).setScale(4, RoundingMode.HALF_UP).stripTrailingZeros();
            return bd.signum() == 0 ? "0" : bd.toPlainString();
        }
        return value.toString();
    }

    private static void requireSafeSchemaName(String schema) {
        if (schema == null || !SCHEMA_NAME.matcher(schema).matches()) {
            throw new IllegalArgumentException("Invalid dataset schema name: " + schema);
        }
    }

    /** Turns database errors into messages a learner can act on. */
    static String friendlyMessage(SQLException e) {
        String state = e.getSQLState() == null ? "" : e.getSQLState();
        return switch (state) {
            case "57014" -> "Your query took longer than the time limit and was stopped. "
                    + "This usually means a missing join condition, which multiplies rows.";
            case "25006" -> "Only SELECT queries can run here. You can't change the practice data.";
            case "42501" -> "You don't have access to that. Only the tables shown for this question can be used.";
            case "53400", "53100", "53200" -> "Your query used too much memory or disk and was stopped. "
                    + "Check for a missing join condition.";
            default -> cleanPostgresMessage(e.getMessage());
        };
    }

    private static String cleanPostgresMessage(String message) {
        if (message == null || message.isBlank()) return "Your query couldn't run.";
        String cleaned = message.replaceFirst("^ERROR:\\s*", "").strip();
        // Keep the "Hint:" and "Position:" lines PostgreSQL adds; they help learners.
        return cleaned.length() > 500 ? cleaned.substring(0, 500) + "..." : cleaned;
    }

    @Override
    public void close() throws Exception {
        if (dataSource instanceof AutoCloseable closeable) {
            closeable.close();
        }
    }
}
