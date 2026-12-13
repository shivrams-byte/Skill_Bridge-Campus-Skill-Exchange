package com.skillbridge.android.model;

public class ApiResponse<T> {
    public boolean success;
    public String message;
    public T data;
    public String errorCode;
    public String timestamp;
}
