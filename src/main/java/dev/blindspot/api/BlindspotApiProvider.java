package dev.blindspot.api;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Static holder for the active {@link BlindspotApi} instance.
 */
public final class BlindspotApiProvider {

    private static final AtomicReference<BlindspotApi> INSTANCE = new AtomicReference<BlindspotApi>();

    private BlindspotApiProvider() {
    }

    public static BlindspotApi get() {
        BlindspotApi api = INSTANCE.get();
        if (api == null) {
            throw new IllegalStateException("Blindspot API is not initialized yet.");
        }
        return api;
    }

    public static BlindspotApi getOrNull() {
        return INSTANCE.get();
    }

    public static void register(BlindspotApi api) {
        INSTANCE.set(api);
    }

    public static void unregister() {
        INSTANCE.set(null);
    }
}
