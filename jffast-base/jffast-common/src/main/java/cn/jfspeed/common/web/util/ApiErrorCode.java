package cn.jfspeed.common.web.util;

import cn.jfspeed.common.core.enums.IErrorCode;

/**
 * 开放 API 加解密/签名错误码（1404/1405，段位见 docs/开发规范.md §11）。
 *
 * @author jffast
 */
public enum ApiErrorCode implements IErrorCode {
    RSA_DECRYPT_FAILED(1404, "data进行rsa解密失败"),
    SIGN_VERIFY_FAILED(1405, "参数签名校验失败");

    private final int code;
    private final String msg;

    ApiErrorCode(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    @Override
    public int getCode() {
        return code;
    }

    @Override
    public String getMsg() {
        return msg;
    }
}
