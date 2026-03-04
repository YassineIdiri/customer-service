package com.saas.customer.config;

import java.util.Optional;
import java.util.UUID;

/**
 * Stocke le contexte du tenant courant dans un ThreadLocal.
 * Alimenté par TenantFilter à chaque requête (headers injectés par la gateway).
 * Toujours appeler clear() en finally pour éviter les leaks entre threads.
 */
public class TenantContext {

    private record Context(UUID tenantId, UUID userId) {}

    private static final ThreadLocal<Context> holder = new ThreadLocal<>();

    public static void set(String tenantId, String userId) {
        holder.set(new Context(UUID.fromString(tenantId), UUID.fromString(userId)));
    }

    public static UUID getTenantId() {
        return Optional.ofNullable(holder.get())
                .map(Context::tenantId)
                .orElseThrow(() -> new IllegalStateException("No tenant in context — request did not go through gateway?"));
    }

    public static UUID getUserId() {
        return Optional.ofNullable(holder.get())
                .map(Context::userId)
                .orElseThrow(() -> new IllegalStateException("No user in context"));
    }

    public static void clear() {
        holder.remove();
    }
}