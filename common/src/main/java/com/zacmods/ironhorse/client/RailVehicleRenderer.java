package com.zacmods.ironhorse.client;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MinecartRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.vehicle.AbstractMinecart;

import com.zacmods.ironhorse.entity.LocomotiveEntity;

/**
 * The stock minecart renderer, made to respect which end of a locomotive is the front.
 *
 * <p>On a rail, vanilla points a minecart's model from a point just behind it to a point just
 * ahead of it along the rail piece's own built-in direction (frontPos / backPos below), which differs between straight rails and each kind of curve. That's invisible on a
 * symmetric cart, but a one-ended engine would appear to flip end for end. For each frame there
 * are two ways to draw the engine (as the rail says, or with those two points swapped). We pick the one closest
 * to how the engine was drawn last frame, so it can only ever turn smoothly. The engine's own
 * yaw (set on the server from its heading) decides only when there is no recent frame, or when
 * the smooth choice would put the engine more than 135 degrees against it (a turn-around).
 */
public class RailVehicleRenderer extends MinecartRenderer<AbstractMinecart> {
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

	/**
	 * Draws an engine as vanilla's 1.21.1 minecart renderer would, except for which way round it
	 * points on a rail. Other rail vehicles are left to vanilla.
	 */
	@Override
	public void render(AbstractMinecart minecart, float entityYaw, float partialTick, PoseStack poseStack,
			MultiBufferSource buffers, int light) {
		if (!(minecart instanceof LocomotiveEntity engine)) {
			super.render(minecart, entityYaw, partialTick, poseStack, buffers, light);
			return;
		}
		if (this.shouldShowName(minecart)) {
			this.renderNameTag(minecart, minecart.getDisplayName(), poseStack, buffers, light);
		}

		poseStack.pushPose();
		// Vanilla's tiny per-cart offset, so carts side by side don't flicker into each other.
		long seed = (long) minecart.getId() * 493286711L;
		seed = seed * seed * 4392167121L + seed * 98761L;
		float jitterX = (((float) (seed >> 16 & 7L) + 0.5F) / 8.0F - 0.5F) * 0.004F;
		float jitterY = (((float) (seed >> 20 & 7L) + 0.5F) / 8.0F - 0.5F) * 0.004F;
		float jitterZ = (((float) (seed >> 24 & 7L) + 0.5F) / 8.0F - 0.5F) * 0.004F;
		poseStack.translate(jitterX, jitterY, jitterZ);

		double x = Mth.lerp(partialTick, minecart.xOld, minecart.getX());
		double y = Mth.lerp(partialTick, minecart.yOld, minecart.getY());
		double z = Mth.lerp(partialTick, minecart.zOld, minecart.getZ());
		float pitch = Mth.lerp(partialTick, minecart.xRotO, minecart.getXRot());

		// The engine's real front, synced by the server (the minecart's own yaw follows its motion).
		float frontYaw = engine.getFrontYaw();
		float engineYaw = Float.isNaN(frontYaw) ? minecart.getYRot() : frontYaw;
		long now = System.nanoTime();
		Memory memory = MEMORY.get(minecart);
		boolean fresh = memory == null || now - memory.time > STALE_NANOS;

		float drawn = engineYaw;
		Vec3 onRail = minecart.getPos(x, y, z);
		if (onRail != null) {
			Vec3 frontPos = minecart.getPosOffs(x, y, z, 0.3F);
			Vec3 backPos = minecart.getPosOffs(x, y, z, -0.3F);
			if (frontPos == null) {
				frontPos = onRail;
			}
			if (backPos == null) {
				backPos = onRail;
			}
			poseStack.translate(onRail.x - x, (frontPos.y + backPos.y) / 2.0 - y, onRail.z - z);
			Vec3 along = backPos.subtract(frontPos);
			if (along.x * along.x + along.z * along.z > 1.0E-8) {
				// On a rail, vanilla points the model from frontPos to backPos (two points along the
				// rail's own direction) and ignores yaw. Turning round swaps them.
				along = along.normalize();
				float railYaw = (float) Math.toDegrees(Math.atan2(along.z, along.x));
				float railPitch = (float) (Math.atan(along.y) * 73.0);

				// Of the two ways round, take the one closest to last frame's...
				float reference = fresh ? engineYaw : memory.drawnYaw;
				boolean turn = Math.abs(Mth.wrapDegrees(railYaw - reference)) > 90.0F;
				drawn = turn ? railYaw + 180.0F : railYaw;
				// ...unless that puts the engine clearly against its real front. Coming out of a bend
				// the synced front can lag up to about 90 degrees; only a turn-around gets past 135.
				if (Math.abs(Mth.wrapDegrees(drawn - engineYaw)) > 135.0F) {
					turn = !turn;
					drawn = turn ? railYaw + 180.0F : railYaw;
				}
				pitch = turn ? -railPitch : railPitch;
			}
		}
		// Off the rails vanilla uses the yaw, which follows the motion: the real front is used instead.
		drawn = Mth.wrapDegrees(drawn);

		poseStack.translate(0.0F, 0.375F, 0.0F);
		poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - drawn));
		poseStack.mulPose(Axis.ZP.rotationDegrees(-pitch));
		float hurt = (float) minecart.getHurtTime() - partialTick;
		float damage = Math.max(0.0F, minecart.getDamage() - partialTick);
		if (hurt > 0.0F) {
			poseStack.mulPose(Axis.XP.rotationDegrees(Mth.sin(hurt) * hurt * damage / 10.0F * (float) minecart.getHurtDir()));
		}

		BlockState body = minecart.getDisplayBlockState();
		if (body.getRenderShape() != RenderShape.INVISIBLE) {
			poseStack.pushPose();
			poseStack.scale(0.75F, 0.75F, 0.75F);
			poseStack.translate(-0.5F, (float) (minecart.getDisplayOffset() - 8) / 16.0F, 0.5F);
			poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
			this.renderMinecartContents(minecart, partialTick, body, poseStack, buffers, light);
			poseStack.popPose();
		}

		poseStack.scale(-1.0F, -1.0F, 1.0F);
		this.model.setupAnim(minecart, 0.0F, 0.0F, -0.1F, 0.0F, 0.0F);
		VertexConsumer vertices = buffers.getBuffer(this.model.renderType(this.getTextureLocation(minecart)));
		this.model.renderToBuffer(poseStack, vertices, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
		poseStack.popPose();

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
