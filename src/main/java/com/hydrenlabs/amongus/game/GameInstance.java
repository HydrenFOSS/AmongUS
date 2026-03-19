package com.hydrenlabs.amongus.game;

import com.hydrenlabs.amongus.MaazMong;
import com.hydrenlabs.amongus.data.ArenaMap;
import com.hydrenlabs.amongus.role.PlayerRole;
import com.hydrenlabs.amongus.role.RoleManager;
import com.hydrenlabs.amongus.ui.VotingGUI;
import com.hydrenlabs.amongus.util.ItemUtil;
import com.hydrenlabs.amongus.util.MessageUtil;
import com.hydrenlabs.amongus.vote.VoteManager;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Controls the full lifecycle of a single Among Us game session.
 */
public class GameInstance {

    private final MaazMong plugin;
    private final ArenaMap arenaMap;

    private GameState state = GameState.WAITING;

    private final Map<UUID, GamePlayer> players = new LinkedHashMap<>();
    private final List<DeadBody> deadBodies = new ArrayList<>();

    private final RoleManager roleManager = new RoleManager();
    private final VoteManager voteManager = new VoteManager();

    // Scheduled tasks — kept so we can cancel them on cleanup
    private BukkitTask countdownTask;
    private BukkitTask discussionTask;
    private BukkitTask votingTask;

    // Meeting caller info
    private UUID meetingCallerId;
    private String meetingReason; // "report" or "emergency"

    private int startCountdown;
    private int discussionTime;
    private int votingTime;
    private int killCooldown;
    private boolean allowSelfVote;

    public GameInstance(MaazMong plugin, ArenaMap arenaMap) {
        this.plugin = plugin;
        this.arenaMap = arenaMap;

        // Load config values
        startCountdown = plugin.getConfig().getInt("settings.start-countdown", 10);
        discussionTime = plugin.getConfig().getInt("settings.discussion-time", 30);
        votingTime     = plugin.getConfig().getInt("settings.voting-time", 60);
        killCooldown   = plugin.getConfig().getInt("settings.kill-cooldown", 30);
        allowSelfVote  = plugin.getConfig().getBoolean("settings.allow-self-vote", false);
    }

    // ==========================================
    //  PLAYER MANAGEMENT
    // ==========================================

    public boolean addPlayer(Player player) {
        if (state != GameState.WAITING && state != GameState.STARTING) return false;
        if (players.containsKey(player.getUniqueId())) return false;
        if (players.size() >= arenaMap.getMaxPlayers()) return false;

        players.put(player.getUniqueId(), new GamePlayer(player));
        broadcastAll("&e" + player.getName() + " &7joined the game. (&b" + players.size() + "&7/&b" + arenaMap.getMaxPlayers() + "&7)");

        if (state == GameState.WAITING && players.size() >= arenaMap.getMinPlayers()) {
            beginCountdown();
        }

        return true;
    }

    public void removePlayer(Player player) {
        UUID uuid = player.getUniqueId();
        if (!players.containsKey(uuid)) return;

        GamePlayer gp = players.get(uuid);

        if (state == GameState.IN_GAME || state == GameState.MEETING || state == GameState.VOTING) {
            // Treat disconnect as death
            gp.setAlive(false);
            broadcastAll("&e" + player.getName() + " &7disconnected and is now dead.");
            restorePlayer(player);
            checkWinCondition();
        } else {
            players.remove(uuid);
            broadcastAll("&e" + player.getName() + " &7left the game.");
        }
    }

    // ==========================================
    //  COUNTDOWN / START
    // ==========================================

    private void beginCountdown() {
        if (state == GameState.STARTING) return; // Already counting
        state = GameState.STARTING;

        final int[] remaining = {startCountdown};

        countdownTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (players.size() < arenaMap.getMinPlayers()) {
                    broadcastAll("&cNot enough players. Countdown cancelled.");
                    state = GameState.WAITING;
                    cancel();
                    countdownTask = null;
                    return;
                }

                if (remaining[0] <= 0) {
                    cancel();
                    countdownTask = null;
                    startGame();
                    return;
                }

                if (remaining[0] <= 5 || remaining[0] % 10 == 0) {
                    broadcastAll("&eGame starting in &b" + remaining[0] + " &eseconds!");
                }
                remaining[0]--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    // ==========================================
    //  GAME START
    // ==========================================

    public void startGame() {
        if (state != GameState.STARTING && state != GameState.WAITING) return;
        if (players.size() < arenaMap.getMinPlayers()) {
            broadcastAll("&cNot enough players to start.");
            state = GameState.WAITING;
            return;
        }

        state = GameState.IN_GAME;

        // Assign roles
        List<GamePlayer> playerList = new ArrayList<>(players.values());
        roleManager.assignRoles(playerList);

        // Teleport players to userplaces
        List<Location> places = arenaMap.getUserPlaces();
        int i = 0;
        for (GamePlayer gp : playerList) {
            Player p = Bukkit.getPlayer(gp.getUuid());
            if (p == null) continue;

            preparePlayer(p, gp);

            if (i < places.size()) {
                p.teleport(places.get(i));
            }
            i++;
        }

        // Show roles
        for (GamePlayer gp : playerList) {
            Player p = Bukkit.getPlayer(gp.getUuid());
            if (p == null) continue;

            if (gp.isImpostor()) {
                MessageUtil.title(p, "&c&lYOU ARE AN IMPOSTOR", "&7Eliminate the crewmates!", 10, 80, 20);
                giveImpostorItems(p, gp);
            } else {
                MessageUtil.title(p, "&a&lYOU ARE A CREWMATE", "&7Find the impostors!", 10, 80, 20);
                giveCrerwmateItems(p);
            }
        }

        broadcastAll("&a&lGame has started! &7Good luck!");
    }

    private void preparePlayer(Player p, GamePlayer gp) {
        p.setGameMode(GameMode.ADVENTURE);
        p.getInventory().clear();
        p.setHealth(20.0);
        p.setFoodLevel(20);
        p.setExp(0);
        p.setLevel(0);
    }

    private void giveImpostorItems(Player p, GamePlayer gp) {
        gp.startKillCooldown(killCooldown);
        p.getInventory().setItem(0, ItemUtil.buildKillSword());
    }

    private void giveCrerwmateItems(Player p) {
        p.getInventory().setItem(8, ItemUtil.buildReportItem());
    }

    // ==========================================
    //  KILL SYSTEM
    // ==========================================

    /**
     * Called when an impostor right-clicks a crewmate with the kill sword.
     * Returns false if the kill is invalid.
     */
    public boolean attemptKill(Player killer, Player victim) {
        if (state != GameState.IN_GAME) return false;

        GamePlayer killerGp = players.get(killer.getUniqueId());
        GamePlayer victimGp = players.get(victim.getUniqueId());

        if (killerGp == null || victimGp == null) return false;
        if (!killerGp.isAlive() || !victimGp.isAlive()) return false;
        if (!killerGp.isImpostor()) return false;
        if (killer.getUniqueId().equals(victim.getUniqueId())) return false;

        if (killerGp.isKillOnCooldown()) {
            MessageUtil.actionBar(killer, "&cKill cooldown: &e" + killerGp.getRemainingCooldownSeconds() + "s");
            return false;
        }

        // Execute kill
        victimGp.setAlive(false);
        Location bodyLoc = victim.getLocation().clone();

        // Register dead body
        DeadBody body = new DeadBody(victim.getUniqueId(), victim.getName(), bodyLoc);
        deadBodies.add(body);

        // Move victim to spectator
        victim.setGameMode(GameMode.SPECTATOR);
        victim.getInventory().clear();

        MessageUtil.title(victim, "&c&lYOU WERE KILLED", "&7You are now a ghost.", 10, 60, 20);
        MessageUtil.actionBar(killer, "&aKill successful! Cooldown started.");
        killer.playSound(killer.getLocation(), Sound.ENTITY_PLAYER_ATTACK_CRIT, 1f, 1f);

        // Restart cooldown
        killerGp.startKillCooldown(killCooldown);

        // Schedule cooldown-ready notification
        new BukkitRunnable() {
            @Override
            public void run() {
                if (killer.isOnline() && state == GameState.IN_GAME) {
                    MessageUtil.actionBar(killer, "&aKill cooldown ready!");
                    killer.playSound(killer.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 2f);
                }
            }
        }.runTaskLater(plugin, killCooldown * 20L);

        checkWinCondition();
        return true;
    }

    // ==========================================
    //  REPORT BODY
    // ==========================================

    public boolean attemptReport(Player reporter) {
        if (state != GameState.IN_GAME) {
            MessageUtil.send(reporter, "&cYou can only report during gameplay.");
            return false;
        }

        GamePlayer reporterGp = players.get(reporter.getUniqueId());
        if (reporterGp == null || !reporterGp.isAlive()) {
            MessageUtil.send(reporter, "&cDead players cannot report.");
            return false;
        }

        // Find an unreported body within 5 blocks
        DeadBody found = null;
        for (DeadBody body : deadBodies) {
            if (!body.isReported() && body.getLocation().getWorld() != null
                    && body.getLocation().getWorld().equals(reporter.getWorld())
                    && body.getLocation().distance(reporter.getLocation()) <= 5.0) {
                found = body;
                break;
            }
        }

        if (found == null) {
            MessageUtil.send(reporter, cfg("messages.no-body-nearby"));
            return false;
        }

        found.setReported(true);

        String victimName = found.getVictimName();
        broadcastAll("&c" + reporter.getName() + " &7reported the body of &e" + victimName + "&7!");
        startMeeting(reporter.getUniqueId(), "report");
        return true;
    }

    // ==========================================
    //  MEETING / VOTING
    // ==========================================

    public void startMeeting(UUID callerId, String reason) {
        if (state == GameState.MEETING || state == GameState.VOTING) return;

        state = GameState.MEETING;
        meetingCallerId = callerId;
        meetingReason = reason;
        voteManager.reset();
        resetAllVotes();

        // Teleport alive players to their voting seats
        List<Location> places = arenaMap.getUserPlaces();
        List<GamePlayer> alivePlayers = getAlivePlayers();
        for (int i = 0; i < alivePlayers.size() && i < places.size(); i++) {
            Player p = Bukkit.getPlayer(alivePlayers.get(i).getUuid());
            if (p != null) p.teleport(places.get(i));
        }

        // Play siren sound
        for (GamePlayer gp : players.values()) {
            Player p = Bukkit.getPlayer(gp.getUuid());
            if (p != null) {
                p.playSound(p.getLocation(), Sound.BLOCK_BELL_USE, 1f, 1f);
            }
        }

        Collection<Player> onlinePlayers = getOnlinePlayers();
        MessageUtil.titleAll(onlinePlayers, "&6&lMEETING STARTED", "&7Discussion begins now!");
        MessageUtil.broadcast(onlinePlayers, "&6A meeting has been called by &e" + Bukkit.getOfflinePlayer(callerId).getName() + "&6!");

        // Discussion timer
        final int[] disc = {discussionTime};
        discussionTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (state != GameState.MEETING) { cancel(); return; }
                if (disc[0] <= 0) {
                    cancel();
                    startVoting();
                    return;
                }
                if (disc[0] <= 10 || disc[0] % 10 == 0) {
                    MessageUtil.actionBarAll(getOnlinePlayers(), "&6Discussion: &e" + disc[0] + "s remaining");
                }
                disc[0]--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void startVoting() {
        if (state != GameState.MEETING) return;
        state = GameState.VOTING;

        Collection<Player> onlinePlayers = getOnlinePlayers();
        MessageUtil.titleAll(onlinePlayers, "&6&lVOTING STARTED", "&7Cast your vote!");

        List<GamePlayer> alivePlayers = getAlivePlayers();

        // Open voting GUI for alive players
        for (GamePlayer gp : alivePlayers) {
            Player p = Bukkit.getPlayer(gp.getUuid());
            if (p != null) {
                VotingGUI.open(p, alivePlayers, allowSelfVote, voteManager);
            }
        }

        // Voting timer
        final int[] vt = {votingTime};
        votingTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (state != GameState.VOTING) { cancel(); return; }
                if (vt[0] <= 0) {
                    cancel();
                    finalizeVote();
                    return;
                }
                if (vt[0] <= 10 || vt[0] % 10 == 0) {
                    MessageUtil.actionBarAll(getOnlinePlayers(), "&6Voting: &e" + vt[0] + "s remaining");
                }
                vt[0]--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    /**
     * Record a vote from the voting GUI.
     * targetUuid == VoteManager.SKIP_UUID means skip.
     */
    public boolean castVote(UUID voterUuid, UUID targetUuid) {
        if (state != GameState.VOTING) return false;

        GamePlayer voter = players.get(voterUuid);
        if (voter == null || !voter.isAlive() || voter.hasVoted()) return false;

        boolean cast = voteManager.castVote(voterUuid, targetUuid);
        if (cast) {
            voter.setHasVoted(true);
            Player voterP = Bukkit.getPlayer(voterUuid);
            if (voterP != null) voterP.closeInventory();

            String targetName = targetUuid.equals(VoteManager.SKIP_UUID) ? "Skip" :
                    (players.containsKey(targetUuid) ? players.get(targetUuid).getName() : "Unknown");
            MessageUtil.broadcast(getOnlinePlayers(), "&7" + voter.getName() + " voted.");

            // Auto-finalize if everyone alive has voted
            if (voteManager.getVoteCount() >= getAlivePlayers().size()) {
                if (votingTask != null) votingTask.cancel();
                finalizeVote();
            }
        }
        return cast;
    }

    private void finalizeVote() {
        if (state != GameState.VOTING) return;

        // Close all inventories
        for (Player p : getOnlinePlayers()) p.closeInventory();

        UUID ejected = voteManager.tally();
        Collection<Player> onlinePlayers = getOnlinePlayers();

        if (ejected == null || ejected.equals(VoteManager.SKIP_UUID)) {
            // Check if it was a true tie vs no votes
            MessageUtil.broadcast(onlinePlayers, cfg("messages.tied"));
            MessageUtil.titleAll(onlinePlayers, "&7No Ejection", "&7The vote was tied.", 10, 60, 20);
        } else {
            GamePlayer ejectedGp = players.get(ejected);
            if (ejectedGp != null) {
                ejectedGp.setAlive(false);
                Player ejectedPlayer = Bukkit.getPlayer(ejected);
                if (ejectedPlayer != null) {
                    ejectedPlayer.setGameMode(GameMode.SPECTATOR);
                    ejectedPlayer.getInventory().clear();
                    MessageUtil.title(ejectedPlayer, "&c&lEJECTED", "&7The crewmates voted you out.", 10, 80, 20);
                }
                String ejectedName = ejectedGp.getName();
                boolean wasImpostor = ejectedGp.isImpostor();
                String roleLabel = wasImpostor ? "&cImpostor" : "&aCrewmate";
                MessageUtil.broadcast(onlinePlayers, "&e" + ejectedName + " &7was ejected. They were " + roleLabel + "&7.");
                MessageUtil.titleAll(onlinePlayers, "&e" + ejectedName + " ejected", (wasImpostor ? "&cThey were an Impostor!" : "&aThey were a Crewmate."), 10, 100, 20);
            }
        }

        // Check win after ejection
        if (checkWinCondition()) return;

        // Resume game after short delay
        new BukkitRunnable() {
            @Override
            public void run() {
                resumeGame();
            }
        }.runTaskLater(plugin, 80L); // 4 seconds
    }

    private void resumeGame() {
        if (state == GameState.ENDED) return;
        state = GameState.IN_GAME;
        voteManager.reset();
        resetAllVotes();
        deadBodies.clear(); // Clear bodies after each meeting

        Collection<Player> onlinePlayers = getOnlinePlayers();
        MessageUtil.titleAll(onlinePlayers, "&aGame Resumed", "&7Good luck!", 10, 40, 20);
        MessageUtil.broadcast(onlinePlayers, "&aThe meeting has ended. Game continues!");
    }

    // ==========================================
    //  WIN CONDITIONS
    // ==========================================

    /**
     * Checks win conditions and ends game if met.
     * Returns true if the game ended.
     */
    public boolean checkWinCondition() {
        long crewCount = getAlivePlayers().stream().filter(GamePlayer::isCrewmate).count();
        long impCount  = getAlivePlayers().stream().filter(GamePlayer::isImpostor).count();

        // Impostors win if equal to or outnumber crewmates
        if (impCount >= crewCount && impCount > 0) {
            endGame(PlayerRole.IMPOSTOR);
            return true;
        }

        // Crewmates win if all impostors eliminated
        if (impCount == 0) {
            endGame(PlayerRole.CREWMATE);
            return true;
        }

        return false;
    }

    private void endGame(PlayerRole winner) {
        if (state == GameState.ENDED) return;
        state = GameState.ENDED;

        cancelAllTasks();

        Collection<Player> onlinePlayers = getOnlinePlayers();
        String title, subtitle;
        if (winner == PlayerRole.IMPOSTOR) {
            title = "&c&lIMPOSTORS WIN!";
            subtitle = "&7The impostors have taken over.";
        } else {
            title = "&a&lCREWMATES WIN!";
            subtitle = "&7All impostors were eliminated!";
        }

        MessageUtil.titleAll(onlinePlayers, title, subtitle, 10, 120, 20);
        MessageUtil.broadcast(onlinePlayers, (winner == PlayerRole.IMPOSTOR ? "&c" : "&a") + ChatColor.stripColor(MessageUtil.color(title)));

        // Reveal all roles
        for (GamePlayer gp : players.values()) {
            Player p = Bukkit.getPlayer(gp.getUuid());
            String role = gp.isImpostor() ? "&c[IMPOSTOR]" : "&a[CREWMATE]";
            MessageUtil.broadcast(onlinePlayers, role + " &7" + gp.getName());
        }

        // Clean up after 10 seconds
        new BukkitRunnable() {
            @Override
            public void run() {
                cleanup();
            }
        }.runTaskLater(plugin, 200L);
    }

    // ==========================================
    //  CLEANUP
    // ==========================================

    private void cleanup() {
        for (Player p : getOnlinePlayers()) {
            restorePlayer(p);
        }
        players.clear();
        deadBodies.clear();
        cancelAllTasks();
        plugin.getGameManager().removeGame(arenaMap.getId());
    }

    public void forceStop() {
        state = GameState.ENDED;
        cancelAllTasks();
        broadcastAll("&cGame has been force stopped by an admin.");
        for (Player p : getOnlinePlayers()) {
            restorePlayer(p);
        }
        players.clear();
        deadBodies.clear();
        plugin.getGameManager().removeGame(arenaMap.getId());
    }

    private void restorePlayer(Player p) {
        if (p == null || !p.isOnline()) return;
        p.setGameMode(GameMode.SURVIVAL);
        p.getInventory().clear();
        p.setHealth(20.0);
        p.setFoodLevel(20);
        p.closeInventory();
    }

    private void cancelAllTasks() {
        if (countdownTask != null) { countdownTask.cancel(); countdownTask = null; }
        if (discussionTask != null) { discussionTask.cancel(); discussionTask = null; }
        if (votingTask != null) { votingTask.cancel(); votingTask = null; }
    }

    // ==========================================
    //  HELPERS
    // ==========================================

    private void resetAllVotes() {
        for (GamePlayer gp : players.values()) gp.resetVote();
    }

    public List<GamePlayer> getAlivePlayers() {
        return players.values().stream()
                .filter(GamePlayer::isAlive)
                .collect(Collectors.toList());
    }

    public Collection<Player> getOnlinePlayers() {
        List<Player> online = new ArrayList<>();
        for (UUID uuid : players.keySet()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null && p.isOnline()) online.add(p);
        }
        return online;
    }

    private void broadcastAll(String msg) {
        MessageUtil.broadcast(getOnlinePlayers(), msg);
    }

    private String cfg(String path) {
        return plugin.getConfig().getString(path, "");
    }

    // ==========================================
    //  GETTERS
    // ==========================================

    public GameState getState() { return state; }
    public ArenaMap getArenaMap() { return arenaMap; }
    public GamePlayer getGamePlayer(UUID uuid) { return players.get(uuid); }
    public boolean hasPlayer(UUID uuid) { return players.containsKey(uuid); }
    public Map<UUID, GamePlayer> getPlayers() { return Collections.unmodifiableMap(players); }
    public List<DeadBody> getDeadBodies() { return deadBodies; }
    public boolean isAllowSelfVote() { return allowSelfVote; }
    public VoteManager getVoteManager() { return voteManager; }
}
