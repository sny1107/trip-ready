package com.tripready.global.exception;

import lombok.Getter;

/** 서비스 코드에서 throw new CustomException(ErrorCode.XXX) 형태로 사용합니다. */
@Getter
public class CustomException extends RuntimeException {

    private final ErrorCode errorCode;

    public CustomException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }
}
