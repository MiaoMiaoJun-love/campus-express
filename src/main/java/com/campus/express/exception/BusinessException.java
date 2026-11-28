package com.campus.express.exception;

/** 业务异常：可预期的用户操作错误（运单号重复、包裹状态不对等），UI 直接提示 message。 */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }

    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}
