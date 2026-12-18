package com.massivecraft.atlasgateway;

final class ApiError extends RuntimeException {

    final int status;

    ApiError(int status, String message) {
        super(message);
        this.status = status;
    }

    static void require(boolean valid) {
        if (!valid) throw new ApiError(400, "Invalid request");
    }
}
