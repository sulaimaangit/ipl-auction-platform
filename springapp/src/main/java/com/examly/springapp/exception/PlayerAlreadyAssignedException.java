package com.examly.springapp.exception;

public class PlayerAlreadyAssignedException extends ConflictException {

    public PlayerAlreadyAssignedException(String playerName) {
        super(playerName + " has already been sold.");
    }
}
