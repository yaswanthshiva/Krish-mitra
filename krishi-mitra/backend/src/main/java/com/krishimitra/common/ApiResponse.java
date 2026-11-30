package com.krishimitra.common;

import java.time.Instant;

/** Consistent envelope for every REST response. */
public record ApiResponse<T>(boolean success, T data, String error, Instant timestamp) {
    public static <T> ApiResponse<T> ok(T data) { return new ApiResponse<>(true, data, null, Instant.now()); }
    public static <T> ApiResponse<T> fail(String message) { return new ApiResponse<>(false, null, message, Instant.now()); }
}
