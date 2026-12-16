package com.queryquest.submission;

import com.queryquest.sandbox.QueryException;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Turns query problems into {"error": "..."} JSON that solve.js shows in the output area. */
@RestControllerAdvice(assignableTypes = SubmissionApiController.class)
public class ApiExceptionHandler {

    @ExceptionHandler(QueryException.class)
    public ResponseEntity<Map<String, String>> queryProblem(QueryException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", e.getMessage()));
    }
}
