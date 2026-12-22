package com.prototype.aml.common;

import com.prototype.aml.core.support.AmlException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler
    ProblemDetail aml(AmlException e) {
        int status = switch (e.code()) {
            case NOT_FOUND -> 404;
            case CONFLICT -> 409;
            case RULE_VIOLATION -> 422;
        };
        return problem(status, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail stale(OptimisticLockingFailureException e) {
        return problem(409, "다른 사람이 먼저 바꿨습니다. 다시 조회한 뒤 처리하세요.");
    }

    @ExceptionHandler
    ProblemDetail integrity(DataIntegrityViolationException e) {
        log.warn("무결성 제약 위반", e);
        return problem(409, "이미 등록되어 있거나 다른 데이터가 쓰고 있습니다.");
    }

    @ExceptionHandler
    ProblemDetail invalid(MethodArgumentNotValidException e) {
        String detail = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage()).findFirst().orElse("입력값을 확인하세요.");
        return problem(400, detail);
    }

    @ExceptionHandler
    ProblemDetail unreadable(HttpMessageNotReadableException e) { return problem(400, "요청 본문 형식을 확인하세요."); }

    private static ProblemDetail problem(int status, String detail) {
        return ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(status), detail);
    }
}
