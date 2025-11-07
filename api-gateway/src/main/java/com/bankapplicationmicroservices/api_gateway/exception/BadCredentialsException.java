package com.bankapplicationmicroservices.api_gateway.exception;

public class BadCredentialsException  extends  RuntimeException{

    public BadCredentialsException() {
        super("Invalid username or password");
    }
}
