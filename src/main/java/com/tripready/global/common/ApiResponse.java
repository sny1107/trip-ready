package com.tripready.global.common;

/**
 * 팀 공통 JSON 응답 포맷.
 * 성공: {"success":true,  "data":{...}, "message":null}
 * 실패: {"success":false, "data":null,  "message":"에러 안내 문구"}
 */
public record ApiResponse<T>(boolean success, T data, String message) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null);
    }

    public static <T> ApiResponse<T> fail(String message) {
        return new ApiResponse<>(false, null, message);
    }
}
