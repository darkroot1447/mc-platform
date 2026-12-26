package com.mcplatform.core.economy;

/** Simple immutable holder for a saved home/warp location. */
public record Home(String name, String world, double x, double y, double z, float yaw, float pitch) {
}
