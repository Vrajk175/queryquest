package com.queryquest.sandbox;

import java.util.List;

/** A table from a sandbox dataset: its columns and a few sample rows, shown on the solve page. */
public record TablePreview(String name, List<Column> columns, QueryResult sample) {

    public record Column(String name, String type) {
    }
}
