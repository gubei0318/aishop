package com.aishop.common;

public class BusinessException extends RuntimeException {
    private final int code;
    private final int httpStatus;

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, errorCode.getMsg(), 200);
    }

    public BusinessException(ErrorCode errorCode, String message) {
        this(errorCode, message, 200);
    }

    public BusinessException(ErrorCode errorCode, String message, int httpStatus) {
        super(message);
        this.code = errorCode.getCode();
        this.httpStatus = httpStatus;
    }

    public int getCode() { return code; }
    public int getHttpStatus() { return httpStatus; }
}
