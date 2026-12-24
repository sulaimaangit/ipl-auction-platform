package com.examly.springapp.entity;

public enum Role {
    /** Manages teams, players and user accounts. */
    ADMIN,
    /** Runs the auction. */
    ORGANIZER,
    /** Bids for the team an admin has assigned them to. */
    BIDDER
}
