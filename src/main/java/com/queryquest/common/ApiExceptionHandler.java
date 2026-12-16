package com.queryquest.common;

import com.queryquest.sandbox.QueryException;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Turns problems in the JSON API into {"error": "..."} that solve.js shows to the user. */
@RestControllerAdvice(annotations = RestController.class)
public class ApiExceptionHandler {

    /** The query didn't pass the validator or failed in PostgreSQL. */
    @ExceptionHandler(QueryException.class)
    public ResponseEntity<Map<String, String>> queryProblem(QueryException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", e.getMessage()));
    }

    /** A refusal such as "No hints left in Easy" (403). */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, String>> refused(ApiException e) {
        return ResponseEntity.status(e.getStatus()).body(Map.of("error", e.getMessage()));
    }
}
