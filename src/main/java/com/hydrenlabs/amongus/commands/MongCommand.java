package com.hydrenlabs.amongus.commands;

import com.hydrenlabs.amongus.MaazMong;
import com.hydrenlabs.amongus.data.ArenaMap;
import com.hydrenlabs.amongus.game.GameInstance;
import com.hydrenlabs.amongus.game.GameState;
import com.hydrenlabs.amongus.util.MessageUtil;
import com.hydrenlabs.amongus.util.WorldEditUtil;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Handles all /mong subcommands.
 */
public class MongCommand implements CommandExecutor, TabCompleter {

    private final MaazMong plugin;

    public MongCommand(MaazMong plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {
            case "new":
                return cmdNew(sender, args);
            case "configure":
                return cmdConfigure(sender, args);
            case "start":
                return cmdStart(sender, args);
            case "stop":
                return cmdStop(sender, args);
            case "join":
                return cmdJoin(sender, args);
            case "leave":
                return cmdLeave(sender, args);
            case "status":
                return cmdStatus(sender, args);
            case "help":
                sendHelp(sender);
                return true;
            default:
                MessageUtil.send(asPlayer(sender), "&cUnknown subcommand. Use &e/mong help&c.");
                return true;
        }
    }

    // /mong new <mapName> <id> <maxPlayers> <minPlayers>
    private boolean cmdNew(CommandSender sender, String[] args) {
        if (!assertPlayer(sender)) return true;
        if (!assertPermission(sender, "maazmong.admin")) return true;

        if (args.length < 5) {
            MessageUtil.send(asPlayer(sender), "&cUsage: /mong new <mapName> <id> <maxPlayers> <minPlayers>");
            return true;
        }

        Player player = asPlayer(sender);
        String mapName = args[1];
        String id = args[2].toLowerCase();
        int maxPlayers, minPlayers;

        try {
            maxPlayers = Integer.parseInt(args[3]);
            minPlayers = Integer.parseInt(args[4]);
        } catch (NumberFormatException e) {
            MessageUtil.send(player, "&cPlayers must be valid numbers.");
            return true;
        }

        // Validation
        if (maxPlayers > 16) {
            MessageUtil.send(player, "&cmax_player cannot exceed 16.");
            return true;
        }
        if (minPlayers < 4) {
            MessageUtil.send(player, "&cmin_player cannot be below 4.");
            return true;
        }
        if (minPlayers > maxPlayers) {
            MessageUtil.send(player, "&cmin_player cannot exceed max_player.");
            return true;
        }
        if (plugin.getMapDataManager().hasMap(id)) {
            MessageUtil.send(player, "&cA map with id &e" + id + " &calready exists.");
            return true;
        }
        if (!id.matches("[a-z0-9_-]+")) {
            MessageUtil.send(player, "&cMap id can only contain lowercase letters, numbers, underscores, and hyphens.");
            return true;
        }

        // Require WorldEdit selection for main map region
        if (!WorldEditUtil.hasSelection(player)) {
            MessageUtil.send(player, "&cYou need a WorldEdit selection for the main map region.");
            return true;
        }

        Location regionMin = WorldEditUtil.getMin(player);
        Location regionMax = WorldEditUtil.getMax(player);

        ArenaMap arena = new ArenaMap(id, mapName, maxPlayers, minPlayers);
        arena.setRegionMin(regionMin);
        arena.setRegionMax(regionMax);

        plugin.getMapDataManager().saveMap(arena);

        String msg = plugin.getConfig().getString("messages.map-created",
                "&aNew among us map created as &e{id}&a, please select the voting arena.");
        MessageUtil.send(player, MessageUtil.format(msg, "id", id));
        return true;
    }

    // /mong configure <id> <action> <subaction>
    private boolean cmdConfigure(CommandSender sender, String[] args) {
        if (!assertPlayer(sender)) return true;
        if (!assertPermission(sender, "maazmong.admin")) return true;

        if (args.length < 4) {
            MessageUtil.send(asPlayer(sender), "&cUsage: /mong configure <id> <action> <subaction>");
            return true;
        }

        Player player = asPlayer(sender);
        String id = args[1].toLowerCase();
        String action = args[2].toLowerCase();
        String subaction = args[3].toLowerCase();

        ArenaMap arena = plugin.getMapDataManager().getMap(id);
        if (arena == null) {
            MessageUtil.send(player, "&cNo map found with id &e" + id + "&c.");
            return true;
        }

        if (!action.equals("votingarena")) {
            MessageUtil.send(player, "&cUnknown action. Use &evotingarena&c.");
            return true;
        }

        switch (subaction) {
            case "select":
                return cmdVotingArenaSelect(player, arena);
            case "userplace":
                return cmdVotingArenaUserPlace(player, arena);
            default:
                MessageUtil.send(player, "&cUnknown subaction. Use &eselect&c or &euserplace&c.");
                return true;
        }
    }

    private boolean cmdVotingArenaSelect(Player player, ArenaMap arena) {
        if (!WorldEditUtil.hasSelection(player)) {
            MessageUtil.send(player, "&cYou need a WorldEdit selection for the voting arena.");
            return true;
        }

        arena.setVotingMin(WorldEditUtil.getMin(player));
        arena.setVotingMax(WorldEditUtil.getMax(player));
        arena.setVotingArenaSelected(true);
        arena.clearUserPlaces(); // Reset userplaces when arena changes

        plugin.getMapDataManager().saveMap(arena);

        String msg = plugin.getConfig().getString("messages.voting-arena-set",
                "&aVoting arena has been configured for map &e{id}&a.");
        MessageUtil.send(player, MessageUtil.format(msg, "id", arena.getId()));
        MessageUtil.send(player, "&7Now use &e/mong configure " + arena.getId() + " votingarena userplace &7to set player seats (&b" + arena.getMaxPlayers() + " &7needed).");
        return true;
    }

    private boolean cmdVotingArenaUserPlace(Player player, ArenaMap arena) {
        if (!arena.isVotingArenaSelected()) {
            MessageUtil.send(player, "&cConfigure the voting arena region first with &e/mong configure " + arena.getId() + " votingarena select&c.");
            return true;
        }

        if (arena.getUserPlaces().size() >= arena.getMaxPlayers()) {
            MessageUtil.send(player, "&cAll &b" + arena.getMaxPlayers() + " &cuser places are already set. Use &e/mong configure " + arena.getId() + " votingarena reset &cto redo them.");
            return true;
        }

        Location loc = player.getLocation().clone();

        // Check this location isn't a duplicate
        for (Location existing : arena.getUserPlaces()) {
            if (existing.distance(loc) < 1.0) {
                MessageUtil.send(player, "&cThat position is too close to an existing user place.");
                return true;
            }
        }

        arena.addUserPlace(loc);
        int number = arena.getUserPlaces().size();
        plugin.getMapDataManager().saveMap(arena);

        String msg = plugin.getConfig().getString("messages.userplace-set",
                "&aSelected UserPlace for &e{number}&a at &b{coords}&a.");
        String coords = String.format("%.1f, %.1f, %.1f", loc.getX(), loc.getY(), loc.getZ());
        MessageUtil.send(player, MessageUtil.format(msg, "number", number, "coords", coords));

        if (number < arena.getMaxPlayers()) {
            MessageUtil.send(player, "&7Need &b" + (arena.getMaxPlayers() - number) + " &7more. Stand at the next seat and run the command again.");
        } else {
            MessageUtil.send(player, "&aAll user places are set! Map &e" + arena.getId() + " &ais fully configured and ready to use.");
        }
        return true;
    }

    // /mong start <id>
    private boolean cmdStart(CommandSender sender, String[] args) {
        if (!assertPermission(sender, "maazmong.admin")) return true;
        if (args.length < 2) {
            send(sender, "&cUsage: /mong start <id>");
            return true;
        }

        String id = args[1].toLowerCase();
        ArenaMap arena = plugin.getMapDataManager().getMap(id);

        if (arena == null) {
            send(sender, "&cNo map found with id &e" + id + "&c.");
            return true;
        }
        if (!arena.isFullyConfigured()) {
            send(sender, "&cMap &e" + id + " &cis not fully configured. Ensure voting arena and all user places are set.");
            return true;
        }

        GameInstance existing = plugin.getGameManager().getGame(id);
        if (existing != null) {
            send(sender, "&cA game for map &e" + id + " &cis already running.");
            return true;
        }

        GameInstance game = plugin.getGameManager().createGame(arena);
        if (game == null) {
            send(sender, "&cFailed to create game. Check map configuration.");
            return true;
        }

        send(sender, "&aGame lobby created for map &e" + id + "&a. Players can now use &e/mong join " + id + "&a.");
        return true;
    }

    // /mong stop <id>
    private boolean cmdStop(CommandSender sender, String[] args) {
        if (!assertPermission(sender, "maazmong.admin")) return true;
        if (args.length < 2) {
            send(sender, "&cUsage: /mong stop <id>");
            return true;
        }

        String id = args[1].toLowerCase();
        GameInstance game = plugin.getGameManager().getGame(id);

        if (game == null) {
            send(sender, "&cNo active game found for map id &e" + id + "&c.");
            return true;
        }

        game.forceStop();
        send(sender, "&aGame for map &e" + id + " &astopped.");
        return true;
    }

    // /mong join [id]
    private boolean cmdJoin(CommandSender sender, String[] args) {
        if (!assertPlayer(sender)) return true;
        if (!assertPermission(sender, "maazmong.play")) return true;

        Player player = asPlayer(sender);

        if (plugin.getGameManager().isPlayerInGame(player)) {
            MessageUtil.send(player, "&cYou are already in a game.");
            return true;
        }

        // Find appropriate game
        GameInstance game = null;
        if (args.length >= 2) {
            game = plugin.getGameManager().getGame(args[1].toLowerCase());
            if (game == null) {
                MessageUtil.send(player, "&cNo active game with that id.");
                return true;
            }
        } else {
            // Auto-find a waiting game
            for (GameInstance g : plugin.getGameManager().getAllGames()) {
                if (g.getState() == GameState.WAITING || g.getState() == GameState.STARTING) {
                    game = g;
                    break;
                }
            }
        }

        if (game == null) {
            MessageUtil.send(player, "&cNo open games found. Ask an admin to start one.");
            return true;
        }

        if (game.getState() != GameState.WAITING && game.getState() != GameState.STARTING) {
            MessageUtil.send(player, "&cThat game is already in progress.");
            return true;
        }

        boolean joined = game.addPlayer(player);
        if (!joined) {
            MessageUtil.send(player, "&cCould not join the game. It may be full.");
        }
        return true;
    }

    // /mong leave
    private boolean cmdLeave(CommandSender sender, String[] args) {
        if (!assertPlayer(sender)) return true;
        Player player = asPlayer(sender);

        GameInstance game = plugin.getGameManager().getGameForPlayer(player);
        if (game == null) {
            MessageUtil.send(player, "&cYou are not in a game.");
            return true;
        }

        game.removePlayer(player);
        MessageUtil.send(player, "&aYou left the game.");
        return true;
    }

    // /mong status [id]
    private boolean cmdStatus(CommandSender sender, String[] args) {
        if (!assertPermission(sender, "maazmong.admin")) return true;

        if (args.length >= 2) {
            GameInstance game = plugin.getGameManager().getGame(args[1].toLowerCase());
            if (game == null) {
                send(sender, "&cNo game found for id &e" + args[1] + "&c.");
                return true;
            }
            sendGameStatus(sender, game);
        } else {
            if (plugin.getGameManager().getAllGames().isEmpty()) {
                send(sender, "&7No active games.");
                return true;
            }
            for (GameInstance game : plugin.getGameManager().getAllGames()) {
                sendGameStatus(sender, game);
            }
        }
        return true;
    }

    private void sendGameStatus(CommandSender sender, GameInstance game) {
        send(sender, "&8--- &eGame: " + game.getArenaMap().getId() + " &8---");
        send(sender, "&7Map: &f" + game.getArenaMap().getName());
        send(sender, "&7State: &f" + game.getState().name());
        send(sender, "&7Players: &f" + game.getPlayers().size() + "/" + game.getArenaMap().getMaxPlayers());
        send(sender, "&7Alive: &f" + game.getAlivePlayers().size());
    }

    private void sendHelp(CommandSender sender) {
        send(sender, "&8--- &emaazmong Commands &8---");
        send(sender, "&e/mong new <mapName> <id> <max> <min> &7- Create a map");
        send(sender, "&e/mong configure <id> votingarena select &7- Set voting region");
        send(sender, "&e/mong configure <id> votingarena userplace &7- Add player seat");
        send(sender, "&e/mong start <id> &7- Open a game lobby");
        send(sender, "&e/mong stop <id> &7- Force stop a game");
        send(sender, "&e/mong join [id] &7- Join a game");
        send(sender, "&e/mong leave &7- Leave your current game");
        send(sender, "&e/mong status [id] &7- View game status");
    }

    // ---- Utils ----

    private boolean assertPlayer(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(MessageUtil.color("&cThis command can only be used by players."));
            return false;
        }
        return true;
    }

    private boolean assertPermission(CommandSender sender, String perm) {
        if (!sender.hasPermission(perm)) {
            send(sender, "&cYou don't have permission to do that.");
            return false;
        }
        return true;
    }

    private Player asPlayer(CommandSender sender) {
        return (Player) sender;
    }

    private void send(CommandSender sender, String msg) {
        sender.sendMessage(MessageUtil.color(msg));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            return Arrays.asList("new", "configure", "start", "stop", "join", "leave", "status", "help");
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("configure")
                || args[0].equalsIgnoreCase("start")
                || args[0].equalsIgnoreCase("stop")
                || args[0].equalsIgnoreCase("status"))) {
            List<String> ids = new java.util.ArrayList<>();
            plugin.getMapDataManager().getAllMaps().forEach(m -> ids.add(m.getId()));
            return ids;
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("configure")) {
            return Collections.singletonList("votingarena");
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("configure")) {
            return Arrays.asList("select", "userplace");
        }
        return Collections.emptyList();
    }
}
