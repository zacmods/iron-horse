package com.zacmods.ironhorse.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import com.zacmods.ironhorse.block.PaintableBodyBlock;

/** Engines and coaches: rideable carts whose body can be repainted with dye. */
public abstract class PaintableMinecart extends Minecart {
	private static final EntityDataAccessor<Integer> DATA_PAINT =
			SynchedEntityData.defineId(PaintableMinecart.class, EntityDataSerializers.INT);

	protected PaintableMinecart(EntityType<?> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_PAINT, 0);
	}

	/** 0 for the original livery, 1 to 16 for a dye colour. */
	public int getPaint() {
		return this.entityData.get(DATA_PAINT);
	}

	public void setPaint(int paint) {
		this.entityData.set(DATA_PAINT, Math.clamp(paint, 0, 16));
	}

	/** Whether this vehicle's body takes paint (wagons for coal and logs don't). */
	public boolean canBePainted() {
		return this.getDefaultDisplayBlockState().hasProperty(PaintableBodyBlock.PAINT);
	}

	/** The body in this vehicle's current paint. */
	protected BlockState painted(BlockState body) {
		return body.hasProperty(PaintableBodyBlock.PAINT)
				? body.setValue(PaintableBodyBlock.PAINT, Math.clamp(this.getPaint(), 0, 16))
				: body;
	}

	@Override
	public void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("IronHorsePaint", this.getPaint());
	}

	@Override
	public void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.setPaint(input.getIntOr("IronHorsePaint", 0));
	}
}
