package com.olusegunlight.reconciliation.common.exception;

import com.olusegunlight.reconciliation.run.service.RunAlreadyExistsException;
import com.olusegunlight.reconciliation.run.service.RunNotFoundException;
import com.olusegunlight.reconciliation.statement.parser.InvalidStatementFileException;
import com.olusegunlight.reconciliation.statement.service.DuplicateStatementException;
import com.olusegunlight.reconciliation.statement.service.StatementNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(DuplicateStatementException.class)
    ProblemDetail handleDuplicate(DuplicateStatementException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Statement already imported");
        problem.setProperty("existingStatementId", ex.getExistingStatementId());
        return problem;
    }

    @ExceptionHandler(StatementNotFoundException.class)
    ProblemDetail handleNotFound(StatementNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Statement not found");
        return problem;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail handleBadInput(IllegalArgumentException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Invalid request");
        return problem;
    }

    @ExceptionHandler(InvalidStatementFileException.class)
    ProblemDetail handleInvalidFile(InvalidStatementFileException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage());
        problem.setTitle("Invalid statement file");
        problem.setProperty("errors", ex.getErrors());
        return problem;
    }

    @ExceptionHandler(RunAlreadyExistsException.class)
    ProblemDetail handleRunAlreadyExists(RunAlreadyExistsException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Statement already reconciled");
        return problem;
    }

    @ExceptionHandler(RunNotFoundException.class)
    ProblemDetail handleRunNotFound(RunNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Run not found");
        return problem;
    }
}
