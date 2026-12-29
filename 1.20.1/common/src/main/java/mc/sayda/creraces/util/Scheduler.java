package mc.sayda.creraces.util;

import mc.sayda.creraces.CreRaces;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

public class Scheduler {
    private static final List<DelayedTask> TASKS = new ArrayList<>();
    private static final Queue<DelayedTask> PENDING = new ConcurrentLinkedQueue<>();

    public static void delay(int ticks, Runnable task) {
        PENDING.add(new DelayedTask(ticks, task));
    }

    /** Only on the server thread. delay() can be called from any thread, so new tasks go to PENDING first. */
    public static void tick() {
        DelayedTask pending;
        while ((pending = PENDING.poll()) != null) {
            TASKS.add(pending);
        }

        Iterator<DelayedTask> iterator = TASKS.iterator();
        while (iterator.hasNext()) {
            DelayedTask task = iterator.next();
            task.ticks--;
            if (task.ticks <= 0) {
                try {
                    task.runnable.run();
                } catch (Exception e) {
                    CreRaces.LOGGER.error("Error executing delayed task", e);
                }
                iterator.remove();
            }
        }
    }

    private static class DelayedTask {
        int ticks;
        final Runnable runnable;

        DelayedTask(int ticks, Runnable runnable) {
            this.ticks = ticks;
            this.runnable = runnable;
        }
    }

    /** Called when the server stops, to not run old tasks in another world. */
    public static void clear() {
        TASKS.clear();
        PENDING.clear();
    }
}
