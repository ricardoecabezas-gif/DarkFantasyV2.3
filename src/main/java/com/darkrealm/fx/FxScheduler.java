package com.darkrealm.fx;

import com.darkrealm.DarkRealm;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** Programa efectos visuales que duran varios ticks (círculos mágicos, portales, ondas...). */
@Mod.EventBusSubscriber(modid = DarkRealm.MODID)
public final class FxScheduler {
    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Task> PENDING = new ArrayList<>();

    private FxScheduler() {}

    private static final class Task {
        final int duration;
        final IntConsumer perTick;
        final Runnable onEnd;
        int age = 0;

        Task(int duration, IntConsumer perTick, Runnable onEnd) {
            this.duration = duration;
            this.perTick = perTick;
            this.onEnd = onEnd;
        }
    }

    /** perTick recibe el tick actual (0..duration-1); onEnd se ejecuta al terminar (puede ser null). */
    public static void schedule(int duration, IntConsumer perTick, Runnable onEnd) {
        PENDING.add(new Task(duration, perTick, onEnd));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (!PENDING.isEmpty()) {
            TASKS.addAll(PENDING);
            PENDING.clear();
        }
        if (TASKS.isEmpty()) return;
        List<Task> done = new ArrayList<>();
        for (Task t : TASKS) {
            try {
                if (t.age < t.duration) {
                    if (t.perTick != null) t.perTick.accept(t.age);
                    t.age++;
                }
                if (t.age >= t.duration) {
                    done.add(t);
                    if (t.onEnd != null) t.onEnd.run();
                }
            } catch (Exception ex) {
                done.add(t);
            }
        }
        TASKS.removeAll(done);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent e) {
        TASKS.clear();
        PENDING.clear();
    }
}
