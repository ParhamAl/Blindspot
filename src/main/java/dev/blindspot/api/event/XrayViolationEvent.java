package dev.blindspot.api.event;

import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.UUID;

public class XrayViolationEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID playerId;
    private final String playerName;
    private final String check;
    private final String detail;
    private final double totalScore;
    private final String level;
    private boolean cancelled;

    public XrayViolationEvent(UUID playerId, String playerName, String check, String detail,
                              double totalScore, String level, boolean async) {
        super(async);
        this.playerId = playerId;
        this.playerName = playerName;
        this.check = check;
        this.detail = detail;
        this.totalScore = totalScore;
        this.level = level;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getPlayerName() {
        return playerName;
    }

    public String getCheck() {
        return check;
    }

    public String getDetail() {
        return detail;
    }

    public double getTotalScore() {
        return totalScore;
    }

    public String getLevel() {
        return level;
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
