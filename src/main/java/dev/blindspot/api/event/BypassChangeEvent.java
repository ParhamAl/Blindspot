package dev.blindspot.api.event;

import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.UUID;

public class BypassChangeEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID playerId;
    private final boolean oldState;
    private final boolean newState;
    private boolean cancelled;

    public BypassChangeEvent(UUID playerId, boolean oldState, boolean newState, boolean async) {
        super(async);
        this.playerId = playerId;
        this.oldState = oldState;
        this.newState = newState;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public boolean isOldState() {
        return oldState;
    }

    public boolean isNewState() {
        return newState;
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
