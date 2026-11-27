package com.eldercare.common.exception;

import com.eldercare.common.result.ResultCode;
import lombok.Getter;

/**
 * 业务异常，携带统一业务码。
 */
@Getter
public class BizException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final ResultCode code;

    public BizException(ResultCode code) {
        super(code.getMessage());
        this.code = code;
    }

    public BizException(ResultCode code, String message) {
        super(message);
        this.code = code;
    }

    public BizException(String message) {
        super(message);
        this.code = ResultCode.BIZ_ERROR;
    }
}
