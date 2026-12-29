package io.github.jihojeong.mini_core_banking.common;

//에러 응답 (앱은 code로 구분, message는 사람이 읽는 문구)
public class ErrorResponse {

    private final String code;
    private final String message;

    public ErrorResponse(String code, String message) {
        this.code = code;
        this.message = message;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
