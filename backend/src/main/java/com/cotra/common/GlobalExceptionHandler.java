package com.cotra.common;

import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.sql.SQLException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;

@RestControllerAdvice 
public class GlobalExceptionHandler {
    
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApiException(ApiException apiException) {
        String errorCode = apiException.getCode();
        String message = apiException.getMessage();
        HttpStatus status;

        if (errorCode == null) {
            errorCode = "INTERNAL_ERROR";
        }

        switch (errorCode) {
            case "INVALID_INPUT":
                status = HttpStatus.BAD_REQUEST;
                break;
            case "INVALID_CREDENTIALS":
                status = HttpStatus.UNAUTHORIZED;
                message = "用户名或密码错误";
                break;
            case "USERNAME_TAKEN":
                status = HttpStatus.CONFLICT;
                break;
            case "UNAUTHENTICATED":
                status = HttpStatus.UNAUTHORIZED;
                break;
            case "USER_NOT_FOUND":
            case "TRIP_NOT_FOUND":
            case "EXPENSE_NOT_FOUND":
            case "SHARE_NOT_FOUND":
                status = HttpStatus.NOT_FOUND;
                break;
            case "FORBIDDEN":
                status = HttpStatus.FORBIDDEN;
                break;
            default:
                status = HttpStatus.INTERNAL_SERVER_ERROR;
                errorCode = "INTERNAL_ERROR";
                message = "服务器内部错误";
                break;
        }

        ErrorResponse errorResponse = new ErrorResponse(errorCode, message);
        return ResponseEntity.status(status).body(errorResponse);
    }

    @ExceptionHandler(SQLException.class)
    public ResponseEntity<ErrorResponse> handleSQLException(SQLException sqlException) {
        ErrorResponse errorResponse = new ErrorResponse("INTERNAL_ERROR", "服务器内部错误");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableRequest(HttpMessageNotReadableException exception) {
        ErrorResponse errorResponse = new ErrorResponse("INVALID_INPUT", "请求体缺失或 JSON 格式不正确");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
    }
}
