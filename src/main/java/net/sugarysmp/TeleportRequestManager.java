package net.sugarysmp;

import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class TeleportRequestManager {
    private static final long REQUEST_TTL_MILLIS = 60_000L;
    private static final Map<UUID, Request> REQUESTS_BY_TARGET = new HashMap<>();

    private TeleportRequestManager() {
    }

    public static void request(ServerPlayer requester, ServerPlayer target) {
        REQUESTS_BY_TARGET.put(target.getUUID(), new Request(requester.getUUID(), System.currentTimeMillis() + REQUEST_TTL_MILLIS));
    }

    public static Request consume(ServerPlayer target) {
        Request request = REQUESTS_BY_TARGET.remove(target.getUUID());
        if (request == null || request.expired()) return null;
        return request;
    }

    public static Request deny(ServerPlayer target) {
        Request request = REQUESTS_BY_TARGET.remove(target.getUUID());
        if (request == null || request.expired()) return null;
        return request;
    }

    public record Request(UUID requester, long expiresAt) {
        private boolean expired() {
            return System.currentTimeMillis() > expiresAt;
        }
    }
}
