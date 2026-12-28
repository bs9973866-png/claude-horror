package com.claudehorror.director;

import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Runs a task a number of server ticks later. */
public class Scheduler {
    private record Task(int at, Runnable run) {}

    private static final List<Task> TASKS = new ArrayList<>();

    static {
        MinecraftForge.EVENT_BUS.register(Scheduler.class);
    }

    public static void later(MinecraftServer server, int ticks, Runnable run) {
        TASKS.add(new Task(server.getTickCount() + ticks, run));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        List<Runnable> due = new ArrayList<>();
        for (Iterator<Task> it = TASKS.iterator(); it.hasNext(); ) {
            Task t = it.next();
            if (e.getServer().getTickCount() >= t.at()) {
                due.add(t.run());
                it.remove();
            }
        }
        due.forEach(Runnable::run);
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent e) {
        TASKS.clear();
    }
}
