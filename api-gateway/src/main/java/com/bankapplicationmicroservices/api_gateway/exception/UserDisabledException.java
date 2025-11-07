package com.bankapplicationmicroservices.api_gateway.exception;

public class UserDisabledException extends RuntimeException{

    public UserDisabledException(String username) {
        super("User '" + username + "' is disabled. Please contact admin.");
    }
}
