package com.olusegunlight.reconciliation.common.exception;

import com.olusegunlight.reconciliation.breaks.controller.PreconditionRequiredException;
import com.olusegunlight.reconciliation.breaks.service.BreakNotFoundException;
import com.olusegunlight.reconciliation.breaks.service.NotAssigneeException;
import com.olusegunlight.reconciliation.breaks.service.StaleBreakException;
import com.olusegunlight.reconciliation.dashboard.service.DashboardUnavailableException;
import com.olusegunlight.reconciliation.ledger.partition.PartitionNotDetachableException;
import com.olusegunlight.reconciliation.run.entity.IllegalBreakTransitionException;
import com.olusegunlight.reconciliation.run.service.RunAlreadyExistsException;
import com.olusegunlight.reconciliation.run.service.RunNotFoundException;
import com.olusegunlight.reconciliation.run.service.StatementNotReadyException;
import com.olusegunlight.reconciliation.statement.batch.ImportNotRestartableException;
import com.olusegunlight.reconciliation.statement.parser.InvalidStatementFileException;
import com.olusegunlight.reconciliation.statement.service.DuplicateStatementException;
import com.olusegunlight.reconciliation.statement.service.StatementNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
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

    @ExceptionHandler(BreakNotFoundException.class)
    ProblemDetail handleBreakNotFound(BreakNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Break not found");
        return problem;
    }

    @ExceptionHandler(IllegalBreakTransitionException.class)
    ProblemDetail handleIllegalTransition(IllegalBreakTransitionException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Illegal break transition");
        return problem;
    }

    @ExceptionHandler({StaleBreakException.class, ObjectOptimisticLockingFailureException.class})
    ProblemDetail handleStale(RuntimeException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.PRECONDITION_FAILED,
                "The break changed since you loaded it. Reload it and try again.");
        problem.setTitle("Break was modified");
        return problem;
    }

    @ExceptionHandler(PreconditionRequiredException.class)
    ProblemDetail handlePreconditionRequired(PreconditionRequiredException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.PRECONDITION_REQUIRED, ex.getMessage());
        problem.setTitle("If-Match required");
        return problem;
    }

    @ExceptionHandler(NotAssigneeException.class)
    ProblemDetail handleNotAssignee(NotAssigneeException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
        problem.setTitle("Not your break");
        return problem;
    }

    @ExceptionHandler(StatementNotReadyException.class)
    ProblemDetail handleStatementNotReady(StatementNotReadyException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Statement not ready");
        return problem;
    }

    @ExceptionHandler(ImportNotRestartableException.class)
    ProblemDetail handleNotRestartable(ImportNotRestartableException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Import cannot be restarted");
        return problem;
    }

    @ExceptionHandler(PartitionNotDetachableException.class)
    ProblemDetail handleNotDetachable(PartitionNotDetachableException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Partition cannot be detached");
        return problem;
    }

    @ExceptionHandler(DashboardUnavailableException.class)
    ProblemDetail handleDashboardUnavailable(DashboardUnavailableException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
        problem.setTitle("Dashboard unavailable");
        return problem;
    }
}
