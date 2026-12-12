package com.ruoyi.mixun.util.yidun.exception;

public class AuditException extends RuntimeException {
    public AuditException() {
        super();
    }

    public AuditException(String message) {
        super(message);
    }

    public AuditException(String message, Throwable cause) {
        super(message, cause);
    }
}
