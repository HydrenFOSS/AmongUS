package com.hydrenlabs.amongus.role;

import com.hydrenlabs.amongus.game.GamePlayer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Assigns roles to players using the official Among Us impostor ratio.
 */
public class RoleManager {

    /**
     * Assigns Impostor/Crewmate roles to the given list of GamePlayers.
     * Impostor counts:
     *   <= 4 players  -> 1 impostor
     *   <= 8 players  -> 2 impostors
     *   >  8 players  -> 3 impostors
     */
    public void assignRoles(List<GamePlayer> players) {
        int count = players.size();
        int impostorCount;

        if (count <= 4) {
            impostorCount = 1;
        } else if (count <= 8) {
            impostorCount = 2;
        } else {
            impostorCount = 3;
        }

        // Shuffle to randomise who becomes impostor
        List<GamePlayer> shuffled = new ArrayList<>(players);
        Collections.shuffle(shuffled);

        for (int i = 0; i < shuffled.size(); i++) {
            if (i < impostorCount) {
                shuffled.get(i).setRole(PlayerRole.IMPOSTOR);
            } else {
                shuffled.get(i).setRole(PlayerRole.CREWMATE);
            }
        }
    }
}
