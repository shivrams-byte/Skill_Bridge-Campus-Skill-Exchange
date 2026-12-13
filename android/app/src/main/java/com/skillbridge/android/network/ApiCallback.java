package com.skillbridge.android.network;

/**
 * Main-thread callback interface for asynchronous ExecutorService API calls.
 */
public interface ApiCallback<T> {
    void onSuccess(T data, String message);
    void onError(String message, int httpStatus);
}
