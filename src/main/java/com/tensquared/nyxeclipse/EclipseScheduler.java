package com.tensquared.nyxeclipse;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.server.MinecraftServer;

/** Tiny server-side task runner for multi-tick abilities. */
public final class EclipseScheduler {
	/** A task ticked once per server tick. Return true when it is finished. */
	public interface Task {
		boolean tick(MinecraftServer server);
	}

	private static final List<Task> TASKS = new ArrayList<>();

	private EclipseScheduler() {}

	public static void add(Task task) {
		TASKS.add(task);
	}

	public static void tick(MinecraftServer server) {
		if (TASKS.isEmpty()) return;
		// Copy so tasks can schedule new tasks safely.
		List<Task> snapshot = new ArrayList<>(TASKS);
		for (Task t : snapshot) {
			boolean done;
			try {
				done = t.tick(server);
			} catch (RuntimeException e) {
				NyxEclipseMod.LOGGER.error("Nyx's Eclipse task crashed, cancelling it", e);
				done = true;
			}
			if (done) TASKS.remove(t);
		}
	}
}
