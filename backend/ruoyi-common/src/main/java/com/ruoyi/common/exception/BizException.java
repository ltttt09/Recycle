package com.ruoyi.common.exception;

/**
 * 业务异常
 */
public class BizException extends RuntimeException
{
    private static final long serialVersionUID = 1L;

    private final int code;

    public BizException(String message)
    {
        super(message);
        this.code = 500;
    }

    public BizException(int code, String message)
    {
        super(message);
        this.code = code;
    }

    public BizException(IErrorCode errorCode)
    {
        super(errorCode.getMsg());
        this.code = errorCode.getCode();
    }

    public int getCode()
    {
        return code;
    }
}
