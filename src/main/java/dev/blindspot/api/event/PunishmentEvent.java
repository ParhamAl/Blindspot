package dev.blindspot.api.event;

import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class PunishmentEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID playerId;
    private final String playerName;
    private final double score;
    private final int threshold;
    private final List<String> commands;
    private boolean cancelled;

    public PunishmentEvent(UUID playerId, String playerName, double score, int threshold,
                           List<String> commands, boolean async) {
        super(async);
        this.playerId = playerId;
        this.playerName = playerName;
        this.score = score;
        this.threshold = threshold;
        this.commands = Collections.unmodifiableList(commands);
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getPlayerName() {
        return playerName;
    }

    public double getScore() {
        return score;
    }

    public int getThreshold() {
        return threshold;
    }

    public List<String> getCommands() {
        return commands;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
