package com.ironhorse.client;

import java.util.Map;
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
 * <p>Vanilla points a minecart's model along the rail's built-in direction, which differs
 * between straight rails and each kind of curve. That's invisible on a symmetric cart, but
 * it made the engine appear to flip end for end on curves and run "backwards" half the time.
 * The engine's yaw (set on the server from its heading) says where its front is; whenever the
 * rail would draw it the other way round, this turns the model 180 degrees.
 */
public class RailVehicleRenderer extends MinecartRenderer {
	/** Last yaw each locomotive was drawn with, by entity id. Read by the in-game test. */
	public static final Map<Integer, Float> RENDERED_LOCOMOTIVE_YAW = new ConcurrentHashMap<>();

	public RailVehicleRenderer(EntityRendererProvider.Context context) {
		super(context, ModelLayers.MINECART);
	}

	@Override
	public void extractRenderState(AbstractMinecart minecart, MinecartRenderState state, float partialTick) {
		super.extractRenderState(minecart, state, partialTick);
		if (minecart instanceof LocomotiveEntity) {
			if (Math.abs(Mth.wrapDegrees(state.yRot - minecart.getYRot())) > 90.0F) {
				state.yRot += 180.0F;
				state.xRot = -state.xRot; // tilt on slopes follows the turned model
			}
			RENDERED_LOCOMOTIVE_YAW.put(minecart.getId(), state.yRot);
		}
	}
}
