package com.examly.springapp.exception;

public class TooManyLoginsException extends RuntimeException {

    public TooManyLoginsException() {
        super("Too many failed logins. Wait a minute and try again.");
    }
}
