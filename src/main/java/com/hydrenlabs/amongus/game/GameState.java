package com.hydrenlabs.amongus.game;

public enum GameState {
    SETUP,      // Map not fully configured
    WAITING,    // Waiting for enough players
    STARTING,   // Countdown before game begins
    IN_GAME,    // Active gameplay
    MEETING,    // Discussion phase
    VOTING,     // Voting phase
    ENDED       // Game finished, cleaning up
}
