package com.ironhorse.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MinecartRenderer;
import net.minecraft.client.renderer.entity.state.MinecartRenderState;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;

import com.ironhorse.entity.LocomotiveEntity;
import com.ironhorse.registry.ModBlocks;

/**
 * The stock minecart renderer, plus one change: when you drive a locomotive in first person,
 * you see the cab view of its body, with the chimney, dome and lamp left out of your sightline.
 * Everyone else, and you in third person, sees the full engine.
 */
public class RailVehicleRenderer extends MinecartRenderer {
	public RailVehicleRenderer(EntityRendererProvider.Context context) {
		super(context, ModelLayers.MINECART);
	}

	@Override
	public void extractRenderState(AbstractMinecart minecart, MinecartRenderState state, float partialTick) {
		super.extractRenderState(minecart, state, partialTick);
		Minecraft client = Minecraft.getInstance();
		if (minecart instanceof LocomotiveEntity
				&& client.player != null
				&& client.player.getVehicle() == minecart
				&& client.options.getCameraType().isFirstPerson()) {
			state.displayBlockState = ModBlocks.LOCOMOTIVE_CAB_VIEW.defaultBlockState();
		}
	}
}
