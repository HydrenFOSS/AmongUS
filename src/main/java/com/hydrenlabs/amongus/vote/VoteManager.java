package com.hydrenlabs.amongus.vote;

import com.hydrenlabs.amongus.game.GamePlayer;

import java.util.*;

/**
 * Tracks votes cast during a meeting.
 * Key = voter UUID, Value = target UUID (or SKIP_UUID for skip).
 */
public class VoteManager {

    // Sentinel UUID used for "skip vote"
    public static final UUID SKIP_UUID = new UUID(0, 0);

    private final Map<UUID, UUID> votes = new HashMap<>();

    public void reset() {
        votes.clear();
    }

    /**
     * Record a vote. Returns false if player already voted.
     */
    public boolean castVote(UUID voterUuid, UUID targetUuid) {
        if (votes.containsKey(voterUuid)) return false;
        votes.put(voterUuid, targetUuid);
        return true;
    }

    public boolean hasVoted(UUID voterUuid) {
        return votes.containsKey(voterUuid);
    }

    /**
     * Tally votes and return the UUID of the ejected player.
     * Returns SKIP_UUID if vote was skipped or tied.
     * Returns null if no votes were cast.
     */
    public UUID tally() {
        if (votes.isEmpty()) return SKIP_UUID;

        Map<UUID, Integer> tally = new HashMap<>();
        for (UUID target : votes.values()) {
            tally.merge(target, 1, Integer::sum);
        }

        // Find max votes
        int max = Collections.max(tally.values());

        // Collect all targets with that many votes
        List<UUID> leaders = new ArrayList<>();
        for (Map.Entry<UUID, Integer> entry : tally.entrySet()) {
            if (entry.getValue() == max) {
                leaders.add(entry.getKey());
            }
        }

        // If tied, no ejection
        if (leaders.size() > 1) return SKIP_UUID;

        return leaders.get(0);
    }

    public int getVoteCount() {
        return votes.size();
    }

    /**
     * Returns votes grouped by target, useful for building the GUI.
     */
    public Map<UUID, List<UUID>> getVotesGrouped() {
        Map<UUID, List<UUID>> grouped = new HashMap<>();
        for (Map.Entry<UUID, UUID> entry : votes.entrySet()) {
            grouped.computeIfAbsent(entry.getValue(), k -> new ArrayList<>()).add(entry.getKey());
        }
        return grouped;
    }

    public Map<UUID, UUID> getRawVotes() {
        return Collections.unmodifiableMap(votes);
    }
}
