package com.nebp.pginterface.v2.provider.tosspayments.exception;

import org.springframework.http.HttpStatusCode;

public class TossApiException extends RuntimeException {

    private final HttpStatusCode httpStatus;
    private final String errorCode;
    private final String errorMessage;

    public TossApiException(HttpStatusCode httpStatus, String errorCode, String errorMessage) {
        super("Toss API error [" + httpStatus.value() + "] " + errorCode + ": " + errorMessage);
        this.httpStatus = httpStatus;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
    }

    public HttpStatusCode getHttpStatus() {
        return httpStatus;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public boolean is4xxClientError() {
        return httpStatus.is4xxClientError();
    }

    public boolean is5xxServerError() {
        return httpStatus.is5xxServerError();
    }

    public boolean matches(TossErrorCode code) {
        return code != null && code.name().equals(errorCode);
    }
}
