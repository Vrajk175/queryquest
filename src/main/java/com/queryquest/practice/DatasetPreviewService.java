package com.queryquest.practice;

import com.queryquest.sandbox.QueryRunner;
import com.queryquest.sandbox.TablePreview;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * Table previews (columns + sample rows) for the solve page.
 * Practice data never changes while the app runs, so each dataset is loaded once and cached.
 */
@Service
public class DatasetPreviewService {

    private static final int SAMPLE_ROWS = 50;

    private final QueryRunner runner;
    private final Map<String, List<TablePreview>> cache = new ConcurrentHashMap<>();

    public DatasetPreviewService(QueryRunner runner) {
        this.runner = runner;
    }

    public List<TablePreview> tablesFor(String datasetSchema) {
        return cache.computeIfAbsent(datasetSchema, schema -> runner.preview(schema, SAMPLE_ROWS));
    }
}
