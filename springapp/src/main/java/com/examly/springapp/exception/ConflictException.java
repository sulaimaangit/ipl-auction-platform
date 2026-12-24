package com.examly.springapp.exception;

/** The request is well-formed but the auction rules do not allow it right now. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
