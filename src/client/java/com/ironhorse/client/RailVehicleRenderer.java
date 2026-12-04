package com.ironhorse.client;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MinecartRenderer;
import net.minecraft.client.renderer.entity.state.MinecartRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;

import com.ironhorse.entity.LocomotiveEntity;

/**
 * The stock minecart renderer, made to respect which end of a locomotive is the front.
 *
 * <p>Vanilla points a minecart's model along the rail piece's own built-in direction, which
 * differs between straight rails and each kind of curve. That's invisible on a symmetric cart,
 * but a one-ended engine would appear to flip end for end. For each frame the rail offers two
 * ways to draw the engine (its direction, or that turned 180 degrees). We pick the one closest
 * to how the engine was drawn last frame, so it can only ever turn smoothly. The engine's own
 * yaw (set on the server from its heading) decides only when there is no recent frame, or when
 * the smooth choice would put the engine more than 135 degrees against it (a turn-around).
 */
public class RailVehicleRenderer extends MinecartRenderer {
	/** Last yaw each locomotive was drawn with, by entity id. Read by the in-game test. */
	public static final Map<Integer, Float> RENDERED_LOCOMOTIVE_YAW = new ConcurrentHashMap<>();
	/** Times any locomotive's drawn direction jumped by more than 150 degrees between frames. Read by the in-game test. */
	public static volatile int suddenFlips;

	private static final long STALE_NANOS = 500_000_000L;

	/** Per-engine memory of the previous frame. Render thread only. */
	private static final Map<AbstractMinecart, Memory> MEMORY = new WeakHashMap<>();

	private static final class Memory {
		float drawnYaw;
		long time;
	}

	public RailVehicleRenderer(EntityRendererProvider.Context context) {
		super(context, ModelLayers.MINECART);
	}

	@Override
	public void extractRenderState(AbstractMinecart minecart, MinecartRenderState state, float partialTick) {
		super.extractRenderState(minecart, state, partialTick);
		if (!(minecart instanceof LocomotiveEntity engine)) {
			return;
		}

		float railYaw = state.yRot;
		// The engine's real front, synced by the server (the minecart's own yaw follows its motion).
		float frontYaw = engine.getFrontYaw();
		float engineYaw = Float.isNaN(frontYaw) ? minecart.getYRot() : frontYaw;
		long now = System.nanoTime();
		Memory memory = MEMORY.get(minecart);
		boolean fresh = memory == null || now - memory.time > STALE_NANOS;

		// Of the two ways the rail offers, take the one closest to last frame's...
		float reference = fresh ? engineYaw : memory.drawnYaw;
		boolean turn = Math.abs(Mth.wrapDegrees(railYaw - reference)) > 90.0F;
		float drawn = turn ? railYaw + 180.0F : railYaw;
		// ...unless that puts the engine clearly against its own yaw. Coming out of a bend the
		// synced yaw can lag up to about 90 degrees; only a real turn-around gets past 135.
		if (Math.abs(Mth.wrapDegrees(drawn - engineYaw)) > 135.0F) {
			turn = !turn;
			drawn = turn ? railYaw + 180.0F : railYaw;
		}

		if (turn) {
			state.yRot = drawn;
			state.xRot = -state.xRot; // tilt on slopes follows the turned model
		}

		if (memory == null) {
			memory = new Memory();
			MEMORY.put(minecart, memory);
		} else if (!fresh
				&& Math.abs(Mth.wrapDegrees(drawn - memory.drawnYaw)) > 150.0F
				&& Math.abs(Mth.wrapDegrees(memory.drawnYaw - engineYaw)) <= 90.0F) {
			// It jumped end for end although it was already the right way round: a real flicker.
			suddenFlips++;
		}
		memory.drawnYaw = drawn;
		memory.time = now;
		RENDERED_LOCOMOTIVE_YAW.put(minecart.getId(), drawn);
	}
}
