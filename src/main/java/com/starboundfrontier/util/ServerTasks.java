package com.starboundfrontier.util;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Minimal delayed execution on the server thread (transient: not persisted, cleared on shutdown). */
public final class ServerTasks {

    private record Task(long due, Runnable action) {}

    private static final List<Task> TASKS = new ArrayList<>();

    private ServerTasks() {}

    public static void schedule(MinecraftServer server, int delayTicks, Runnable action) {
        TASKS.add(new Task(server.getTickCount() + delayTicks, action));
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (TASKS.isEmpty()) return;
            List<Task> due = new ArrayList<>();
            for (Iterator<Task> it = TASKS.iterator(); it.hasNext(); ) {
                Task t = it.next();
                if (t.due() <= server.getTickCount()) {
                    due.add(t);
                    it.remove();
                }
            }
            due.forEach(t -> t.action().run());
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> TASKS.clear());
    }
}
