package com.ironhorse.entity;

import java.util.List;
import java.util.function.Predicate;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.ironhorse.registry.ModBlocks;
import com.ironhorse.registry.ModItems;
import com.ironhorse.registry.ModSounds;
import com.ironhorse.IronHorse;
import com.ironhorse.block.PoweredFacingBlock;
import com.ironhorse.train.Couplings;
import com.ironhorse.train.FreightActivity;

/**
 * A rideable minecart with a steam engine in it.
 *
 * <p>Controls while riding: W / S step the throttle up and down through notches
 * (five forward, three reverse, zero in the middle), Space blows the whistle and
 * Shift gets off as usual. Each notch is a target speed, so the engine works like
 * cruise control: it accelerates until it reaches the notch's speed, then holds it.
 * Pulling the throttle against the direction of travel brakes.
 *
 * <p>It burns coal, charcoal or coal blocks. Right-click it with fuel, or couple a chest
 * or hopper minecart directly behind it as a tender and it will shovel fuel from there.
 */
public class LocomotiveEntity extends Minecart {
	public static final int FUEL_PER_COAL = 2400; // 2 minutes of work per coal
	public static final int FUEL_PER_COAL_BLOCK = FUEL_PER_COAL * 9;
	public static final int MAX_FUEL = FUEL_PER_COAL * 40;

	public static final int MAX_NOTCH = 5;
	public static final int MIN_NOTCH = -3;

	/**
	 * Full-throttle speed in blocks per tick (7.2 blocks per second). Kept a little under vanilla's
	 * 0.4 cap so coupled wagons always have some speed in hand to close up after a curve.
	 */
	private static final double TOP_SPEED = 0.36;
	private static final double ACCELERATION = 0.008;
	private static final double BRAKING = 0.025;

	private int fuel;
	private int notch;

	/** Which way the front of the engine points. Unit vector on the horizontal plane. */
	private double headingX;
	private double headingZ;
	private boolean hasHeading;

	// Driver input, sent by the client mod while someone rides the locomotive.
	private boolean inputForward;
	private boolean inputBack;
	private boolean inputWhistle;
	private boolean lastForward;
	private boolean lastBack;
	private boolean lastWhistle;

	private int whistleCooldown;
	private int chuffTimer;
	private int smokeTimer;
	private int hudTimer;
	private int tenderTimer;

	// Lineside: station stop boards and whistle posts.
	private static final double STATION_BRAKING = 0.04;
	private int linesideTimer;
	private boolean stationBraking;
	private int atStationTicks;
	private BlockPos lastStopBoard;
	private BlockPos lastWhistlePost;

	// Automatic running (switched on and off with a clock).
	/** Cruising notch when running automatically: 4 of 5, about 5.8 blocks per second. */
	public static final int AUTO_CRUISE_NOTCH = 4;
	private static final int STATION_DWELL_TICKS = 160;
	private static final int TERMINUS_DWELL_TICKS = 100;
	private boolean automatic;
	private int cruiseNotch = AUTO_CRUISE_NOTCH;
	private int dwellTicks;
	private boolean reverseOnDeparture;
	/** Ticks spent waiting past the usual dwell because the train is being loaded. */
	private int freightWaitTicks;
	/** Never wait more than a minute for loading. */
	private static final int MAX_FREIGHT_WAIT_TICKS = 1200;
	/** Loading counts as finished once no goods have moved for a second. */
	private static final int FREIGHT_IDLE_TICKS = 20;
	private boolean bufferBraking;
	private BlockPos lastBufferStop;

	// Signals: a red railway signal facing the engine holds it until it turns green.
	private BlockPos signalHold;
	private int resumeNotch;

	public LocomotiveEntity(EntityType<?> type, Level level) {
		super(type, level);
	}

	// ------------------------------------------------------------------
	// Looks and drops
	// ------------------------------------------------------------------

	/**
	 * Set by the client half of the mod. True when the local player is driving this engine in
	 * first person; the engine then shows its cab view so the chimney and dome don't fill the screen.
	 * Stays false on dedicated servers, which never draw anything.
	 */
	public static Predicate<LocomotiveEntity> showCabView = engine -> false;

	private static final EntityDataAccessor<Float> DATA_FRONT_YAW =
			SynchedEntityData.defineId(LocomotiveEntity.class, EntityDataSerializers.FLOAT);

	/** "X was run over by Y": see data/ironhorse/damage_type/train.json. */
	public static final ResourceKey<DamageType> TRAIN_DAMAGE =
			ResourceKey.create(Registries.DAMAGE_TYPE, IronHorse.id("train"));

	@Override
	public BlockState getDefaultDisplayBlockState() {
		Level level = this.level();
		if (level != null && level.isClientSide() && showCabView.test(this)) {
			return ModBlocks.LOCOMOTIVE_CAB_VIEW.defaultBlockState();
		}
		return ModBlocks.LOCOMOTIVE_BODY.defaultBlockState();
	}

	@Override
	public Item getDropItem() {
		return ModItems.LOCOMOTIVE;
	}

	// ------------------------------------------------------------------
	// Fuel
	// ------------------------------------------------------------------

	public static int fuelValue(ItemStack stack) {
		if (stack.is(Items.COAL_BLOCK)) {
			return FUEL_PER_COAL_BLOCK;
		}
		if (stack.is(Items.COAL) || stack.is(Items.CHARCOAL)) {
			return FUEL_PER_COAL;
		}
		return 0;
	}

	/** Adds the fuel value of one item from the stack. Returns false if it isn't fuel or won't fit. */
	public boolean tryAddFuel(ItemStack stack) {
		int value = fuelValue(stack);
		if (value <= 0 || this.fuel + value > MAX_FUEL) {
			return false;
		}
		this.fuel += value;
		return true;
	}

	public boolean hasRoomFor(int value) {
		return this.fuel + value <= MAX_FUEL;
	}

	public void addFuelUnits(int value) {
		this.fuel = Math.min(MAX_FUEL, this.fuel + value);
	}

	public int getFuel() {
		return this.fuel;
	}

	// ------------------------------------------------------------------
	// Driving
	// ------------------------------------------------------------------

	/** Called from the network handler with the driver's current key state. */
	public void setDriverInput(boolean forward, boolean back, boolean whistle) {
		this.inputForward = forward;
		this.inputBack = back;
		this.inputWhistle = whistle;
	}

	@Override
	public void tick() {
		ServerLevel serverLevel = this.level() instanceof ServerLevel level ? level : null;
		if (serverLevel != null) {
			this.serverTick(serverLevel);
		}
		super.tick();
		if (serverLevel != null && this.hasHeading) {
			this.alignModelWithHeading();
		}
	}

	/**
	 * Vanilla picks a minecart's facing from whichever way it first moves, which would leave
	 * the engine driving backwards half the time. Point the model's front along our heading.
	 * The minecart renderer turns by (180 - yaw) and the body model's front is its +Z side.
	 */
	private void alignModelWithHeading() {
		float yaw = Mth.wrapDegrees((float) (180.0 - Math.toDegrees(Math.atan2(-this.headingZ, this.headingX))));
		this.setYRot(yaw);
		// Clients recompute a minecart's yaw from its motion, which is backwards when reversing,
		// so the real front travels separately in synced entity data.
		this.entityData.set(DATA_FRONT_YAW, yaw);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_FRONT_YAW, Float.NaN);
	}

	/**
	 * The yaw that points the model's front (chimney end) forward, as last set by the server,
	 * or NaN if the engine has no front yet. Same convention as entity yaw.
	 */
	public float getFrontYaw() {
		return this.entityData.get(DATA_FRONT_YAW);
	}

	private void serverTick(ServerLevel level) {
		Entity rider = this.getFirstPassenger();
		ServerPlayer driver = rider instanceof ServerPlayer player ? player : null;

		if (driver == null) {
			this.inputForward = false;
			this.inputBack = false;
			this.inputWhistle = false;
			if (!this.automatic) {
				// Dead man's switch: with nobody at the controls the throttle closes.
				this.notch = 0;
			}
		}

		boolean changed = false;
		if (this.automatic && driver != null
				&& ((this.inputForward && !this.lastForward) || (this.inputBack && !this.lastBack))) {
			// A driver touching the controls takes over from automatic running.
			this.stopAutomatic();
			driver.sendOverlayMessage(Component.translatable("message.ironhorse.auto_takeover").withStyle(ChatFormatting.YELLOW));
			this.hudTimer = -30;
		}
		if (this.inputForward && !this.lastForward) {
			changed |= this.stepNotch(1, driver);
		}
		if (this.inputBack && !this.lastBack) {
			changed |= this.stepNotch(-1, driver);
		}
		if (this.inputWhistle && !this.lastWhistle && this.whistleCooldown <= 0) {
			this.blowWhistle(level);
		}
		this.lastForward = this.inputForward;
		this.lastBack = this.inputBack;
		this.lastWhistle = this.inputWhistle;
		if (this.whistleCooldown > 0) {
			this.whistleCooldown--;
		}

		if (++this.tenderTimer >= 20) {
			this.tenderTimer = 0;
			if (this.hasRoomFor(FUEL_PER_COAL)) {
				Couplings.shovelFuelFromTender(this);
			}
		}

		this.updateHeading(driver);

		if (++this.linesideTimer >= 2) {
			this.linesideTimer = 0;
			this.checkLineside(level);
		}
		this.releaseSignalIfGreen(level);
		if (this.signalHold != null) {
			this.notch = 0;
			this.brakeTowardStop();
		} else if (this.stationBraking || this.bufferBraking) {
			this.notch = 0;
			this.brakeForStop(level, driver);
		} else if (this.automatic) {
			this.runAutomatically(level);
		}
		if (this.atStationTicks > 0) {
			this.atStationTicks--;
		}

		this.clearTheLine(level);

		boolean working = this.notch != 0 && this.fuel > 0;
		if (working) {
			this.fuel--;
			this.applyTraction(level);
		}

		this.makeSmokeAndSound(level, working);

		if (driver != null && (changed || ++this.hudTimer >= 10)) {
			this.hudTimer = 0;
			driver.sendOverlayMessage(this.buildHud());
		}
	}

	/**
	 * Looks for lineside blocks around the engine while it moves. Within two blocks: an unpowered
	 * station stop board makes it brake to a halt, a whistle post makes it whistle. Up to five and a
	 * half blocks ahead: a red railway signal facing the engine holds it, and (when running
	 * automatically) a buffer stop on the line ahead makes it stop and reverse. Stop boards,
	 * whistle posts and buffer stops trigger once per pass: each is remembered until the engine is
	 * more than 5 blocks away.
	 */
	private void checkLineside(ServerLevel level) {
		BlockPos here = this.blockPosition();
		if (this.lastStopBoard != null && farApart(here, this.lastStopBoard)) {
			this.lastStopBoard = null;
		}
		if (this.lastWhistlePost != null && farApart(here, this.lastWhistlePost)) {
			this.lastWhistlePost = null;
		}
		if (this.lastBufferStop != null && farApart(here, this.lastBufferStop)) {
			this.lastBufferStop = null;
		}

		Vec3 v = this.getDeltaMovement();
		double speed = Math.sqrt(v.x * v.x + v.z * v.z);
		if (speed < 0.03) {
			return;
		}
		double ux = v.x / speed;
		double uz = v.z / speed;

		// Stop boards and whistle posts: right beside the engine.
		for (int dx = -2; dx <= 2; dx++) {
			for (int dy = -1; dy <= 1; dy++) {
				for (int dz = -2; dz <= 2; dz++) {
					BlockPos pos = here.offset(dx, dy, dz);
					BlockState state = level.getBlockState(pos);
					if (state.is(ModBlocks.STATION_STOP_BOARD)) {
						if (!pos.equals(this.lastStopBoard)) {
							this.lastStopBoard = pos;
							// A powered board shows GO: run straight through.
							if (!state.getValue(PoweredFacingBlock.POWERED)) {
								this.stationBraking = true;
							}
						}
					} else if (state.is(ModBlocks.WHISTLE_POST) && !pos.equals(this.lastWhistlePost)) {
						this.lastWhistlePost = pos;
						if (this.whistleCooldown <= 0) {
							this.blowWhistle(level);
						}
					}
				}
			}
		}

		// Signals and buffer stops: along the line ahead of the front of the train. When the
		// engine is pushing, its cars are in front of it, so it looks that much further.
		double lead = this.pushedLength(ux, uz);
		double signalRange = 5.5 + lead;
		double bufferRange = 3.0 + lead;
		double reach = Math.max(signalRange, this.automatic ? bufferRange : 0.0);
		int minX = Mth.floor(Math.min(this.getX(), this.getX() + ux * reach) - 3.0);
		int maxX = Mth.floor(Math.max(this.getX(), this.getX() + ux * reach) + 3.0);
		int minZ = Mth.floor(Math.min(this.getZ(), this.getZ() + uz * reach) - 3.0);
		int maxZ = Mth.floor(Math.max(this.getZ(), this.getZ() + uz * reach) + 3.0);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int bx = minX; bx <= maxX; bx++) {
			for (int bz = minZ; bz <= maxZ; bz++) {
				double rx = bx + 0.5 - this.getX();
				double rz = bz + 0.5 - this.getZ();
				double along = rx * ux + rz * uz;
				double lateral = Math.abs(rx * -uz + rz * ux);
				if (along <= 0.3 || along >= reach || lateral >= 2.6) {
					continue;
				}
				for (int by = here.getY() - 1; by <= here.getY() + 1; by++) {
					pos.set(bx, by, bz);
					BlockState state = level.getBlockState(pos);
					if (state.is(ModBlocks.RAILWAY_SIGNAL)) {
						if (this.signalHold == null && along > 0.5 && along < signalRange
								&& !state.getValue(PoweredFacingBlock.POWERED)) {
							// Only signals whose lamps face the train apply to it.
							Direction facing = state.getValue(PoweredFacingBlock.FACING);
							if (facing.getStepX() * ux + facing.getStepZ() * uz < -0.5) {
								this.signalHold = pos.immutable();
								this.resumeNotch = this.notch;
							}
						}
					} else if (this.automatic && state.is(ModBlocks.BUFFER_STOP)
							&& along < bufferRange && lateral < 0.8 && !pos.equals(this.lastBufferStop)) {
						this.lastBufferStop = pos.immutable();
						this.bufferBraking = true;
					}
				}
			}
		}
	}

	private static boolean farApart(BlockPos a, BlockPos b) {
		int dx = a.getX() - b.getX();
		int dy = a.getY() - b.getY();
		int dz = a.getZ() - b.getZ();
		return dx * dx + dy * dy + dz * dz > 25;
	}

	/** How far the train extends in front of the engine: 0 when pulling, more when pushing. */
	private double pushedLength(double ux, double uz) {
		AbstractMinecart first = Couplings.followerOf(this);
		if (first == null || (first.getX() - this.getX()) * ux + (first.getZ() - this.getZ()) * uz <= 0.0) {
			return 0.0;
		}
		int cars = 0;
		AbstractMinecart current = this;
		while (cars < 64 && (current = Couplings.followerOf(current)) != null) {
			cars++;
		}
		return cars * Couplings.SPACING;
	}

	/** Slows the engine by the station braking rate; returns true once it has stopped. */
	private boolean brakeTowardStop() {
		Vec3 v = this.getDeltaMovement();
		double speed = Math.sqrt(v.x * v.x + v.z * v.z);
		if (speed > STATION_BRAKING) {
			double keep = (speed - STATION_BRAKING) / speed;
			this.setDeltaMovement(v.x * keep, v.y, v.z * keep);
			return false;
		}
		this.setDeltaMovement(0.0, v.y, 0.0);
		return true;
	}

	/** Brakes for a station stop board or (automatic only) a buffer stop, and handles arriving. */
	private void brakeForStop(ServerLevel level, ServerPlayer driver) {
		if (!this.brakeTowardStop()) {
			return;
		}
		boolean terminus = this.bufferBraking;
		this.stationBraking = false;
		this.bufferBraking = false;

		if (terminus) {
			// End of the line: wait, then head back the other way.
			this.dwellTicks = TERMINUS_DWELL_TICKS;
			this.reverseOnDeparture = true;
			return;
		}

		this.atStationTicks = 100;
		level.playSound(null, this.getX(), this.getY() + 1.0, this.getZ(),
				ModSounds.STATION_CHIME, SoundSource.NEUTRAL, 2.0F, 1.0F);
		if (this.automatic) {
			this.dwellTicks = STATION_DWELL_TICKS;
		}
		if (driver != null && !this.automatic) {
			driver.sendOverlayMessage(Component.translatable("message.ironhorse.arrived").withStyle(ChatFormatting.AQUA));
			this.hudTimer = -30; // leave the arrival message up for a couple of seconds
		}
	}

	/** A held engine moves off again once its signal shows green (or is removed). */
	private void releaseSignalIfGreen(ServerLevel level) {
		if (this.signalHold == null) {
			return;
		}
		BlockState state = level.getBlockState(this.signalHold);
		if (!state.is(ModBlocks.RAILWAY_SIGNAL) || state.getValue(PoweredFacingBlock.POWERED)) {
			this.signalHold = null;
			this.notch = this.automatic ? 0 : this.resumeNotch;
		}
	}

	private void runAutomatically(ServerLevel level) {
		if (this.dwellTicks > 0) {
			this.notch = 0;
			if (this.dwellTicks == 1 && this.freightWaitTicks < MAX_FREIGHT_WAIT_TICKS
					&& FreightActivity.trainWorkedWithin(this, level.getGameTime(), FREIGHT_IDLE_TICKS)) {
				// Goods are still going in or out: wait until the loaders have finished.
				this.freightWaitTicks++;
				return;
			}
			if (--this.dwellTicks == 0) {
				this.freightWaitTicks = 0;
				if (this.reverseOnDeparture) {
					this.cruiseNotch = -this.cruiseNotch;
					this.reverseOnDeparture = false;
				}
				this.notch = this.cruiseNotch;
				if (this.whistleCooldown <= 0) {
					this.blowWhistle(level); // right away!
				}
			}
			return;
		}
		this.notch = this.cruiseNotch;
	}

	/**
	 * Switches automatic running on or off (with a clock). Switching on: the engine runs at a steady
	 * speed in the direction the player is looking along the track, stops at station boards, obeys
	 * signals, and reverses at buffer stops. Returns the new state.
	 */
	public boolean toggleAutomatic(Vec3 playerLook) {
		if (this.automatic) {
			this.stopAutomatic();
			this.notch = 0;
			return false;
		}
		double len = Math.sqrt(playerLook.x * playerLook.x + playerLook.z * playerLook.z);
		if (!this.hasHeading && len > 1.0E-4) {
			this.headingX = playerLook.x / len;
			this.headingZ = playerLook.z / len;
			this.hasHeading = true;
			if (this.level() instanceof ServerLevel level) {
				Direction along = this.findRailExit(level, this.headingX, this.headingZ);
				if (along != null) {
					this.headingX = along.getStepX();
					this.headingZ = along.getStepZ();
				}
			}
			this.alignModelWithHeading();
		}
		boolean forward = playerLook.x * this.headingX + playerLook.z * this.headingZ >= 0.0;
		this.cruiseNotch = forward ? AUTO_CRUISE_NOTCH : -AUTO_CRUISE_NOTCH;
		this.automatic = true;
		this.dwellTicks = 0;
		this.reverseOnDeparture = false;
		return true;
	}

	private void stopAutomatic() {
		this.automatic = false;
		this.dwellTicks = 0;
		this.reverseOnDeparture = false;
		this.bufferBraking = false;
		this.freightWaitTicks = 0;
	}

	public boolean isAutomatic() {
		return this.automatic;
	}

	/**
	 * Anything standing on the line in front of a moving engine gets thrown clear to one side.
	 * Mobs are also hurt, harder the faster the train goes. Players and tamed pets are only
	 * pushed aside. Riders of any minecart are left alone.
	 */
	private void clearTheLine(ServerLevel level) {
		Vec3 v = this.getDeltaMovement();
		double speed = Math.sqrt(v.x * v.x + v.z * v.z);
		if (speed < 0.01) {
			return;
		}
		double ux = v.x / speed;
		double uz = v.z / speed;
		AABB ahead = this.getBoundingBox().move(ux * 0.7, 0.0, uz * 0.7).inflate(0.15, 0.2, 0.15);
		List<LivingEntity> inTheWay = level.getEntitiesOfClass(LivingEntity.class, ahead,
				e -> e.isAlive() && !e.isPassenger() && !(e instanceof Player p && (p.isCreative() || p.isSpectator())));
		for (LivingEntity victim : inTheWay) {
			// Throw it off the side it is already nearer to (or a random side if dead centre).
			double sideways = (victim.getX() - this.getX()) * -uz + (victim.getZ() - this.getZ()) * ux;
			double side = Math.abs(sideways) > 0.05 ? Math.signum(sideways) : (level.getRandom().nextBoolean() ? 1.0 : -1.0);
			double fling = 0.35 + speed;
			victim.push(-uz * side * fling + ux * speed, 0.25 + speed * 0.5, ux * side * fling + uz * speed);

			boolean spare = victim instanceof Player || (victim instanceof TamableAnimal pet && pet.isTame());
			if (!spare && speed > 0.08) {
				Entity driver = this.getFirstPassenger();
				DamageSource source = new DamageSource(
						level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(TRAIN_DAMAGE),
						this, driver != null ? driver : this);
				victim.hurtServer(level, source, (float) (speed * 30.0));
			}
		}
	}

	private boolean stepNotch(int delta, ServerPlayer driver) {
		if (this.signalHold != null) {
			// Held at a red signal: the driver sets the notch to move off with once it clears.
			int resume = Mth.clamp(this.resumeNotch + delta, MIN_NOTCH, MAX_NOTCH);
			if (resume == this.resumeNotch) {
				return false;
			}
			this.resumeNotch = resume;
			this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
					SoundEvents.COMPARATOR_CLICK, SoundSource.NEUTRAL, 0.5F, 0.9F);
			return true;
		}
		int next = Mth.clamp(this.notch + delta, MIN_NOTCH, MAX_NOTCH);
		if (next == this.notch) {
			return false;
		}
		if (this.notch == 0 && !this.hasHeading && driver != null) {
			// First time this engine moves: its front is wherever the driver is looking.
			// Pushing forward means "go that way", pulling back means "back up".
			Vec3 look = driver.getLookAngle();
			double len = Math.sqrt(look.x * look.x + look.z * look.z);
			if (len > 1.0E-4) {
				this.headingX = look.x / len;
				this.headingZ = look.z / len;
				this.hasHeading = true;
				// Line the front up with the track it stands on.
				if (this.level() instanceof ServerLevel level) {
					Direction along = this.findRailExit(level, this.headingX, this.headingZ);
					if (along != null) {
						this.headingX = along.getStepX();
						this.headingZ = along.getStepZ();
					}
				}
			}
		}
		this.notch = next;
		// The driver taking the controls overrides an automatic station stop.
		this.stationBraking = false;
		this.atStationTicks = 0;
		this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
				SoundEvents.COMPARATOR_CLICK, SoundSource.NEUTRAL, 0.5F, next == 0 ? 0.6F : 0.9F);
		return true;
	}

	/**
	 * Keeps the heading lined up with the track as the engine moves, without ever flipping its front.
	 * The front itself is only chosen deliberately: by the first driver's look direction, or by
	 * turning the engine around. Being pushed or rolling never picks it.
	 */
	private void updateHeading(ServerPlayer driver) {
		Vec3 v = this.getDeltaMovement();
		double speed = Math.sqrt(v.x * v.x + v.z * v.z);
		if (this.hasHeading && speed > 0.02) {
			double vx = v.x / speed;
			double vz = v.z / speed;
			if (vx * this.headingX + vz * this.headingZ >= 0.0) {
				this.headingX = vx;
				this.headingZ = vz;
			} else {
				this.headingX = -vx;
				this.headingZ = -vz;
			}
		} else if (!this.hasHeading) {
			// Fall back on the entity's rotation so smoke has somewhere to come from.
			float yaw = this.getYRot() * Mth.DEG_TO_RAD;
			this.headingX = -Mth.sin(yaw);
			this.headingZ = Mth.cos(yaw);
		}
	}

	/**
	 * Turns a stopped engine end for end, so its front points the other way. Returns false if
	 * it is moving or the throttle is open.
	 */
	public boolean turnAround(Vec3 playerLook) {
		Vec3 v = this.getDeltaMovement();
		if (this.notch != 0 || v.x * v.x + v.z * v.z > 0.01 * 0.01) {
			return false;
		}
		if (this.hasHeading) {
			this.headingX = -this.headingX;
			this.headingZ = -this.headingZ;
		} else {
			// No front yet: point it where the player is looking.
			double len = Math.sqrt(playerLook.x * playerLook.x + playerLook.z * playerLook.z);
			if (len < 1.0E-4) {
				return false;
			}
			this.headingX = playerLook.x / len;
			this.headingZ = playerLook.z / len;
			this.hasHeading = true;
		}
		if (this.level() instanceof ServerLevel level) {
			Direction along = this.findRailExit(level, this.headingX, this.headingZ);
			if (along != null) {
				this.headingX = along.getStepX();
				this.headingZ = along.getStepZ();
			}
		}
		this.alignModelWithHeading();
		return true;
	}

	/**
	 * Pushes the engine toward this notch's target speed. Once it is rolling, speed is added along
	 * whatever direction the track is already carrying it, so curves don't bleed speed away.
	 */
	private void applyTraction(ServerLevel level) {
		// Forward notches drive toward the front, reverse notches toward the rear.
		double sign = this.notch > 0 ? 1.0 : -1.0;
		double wantX = this.headingX * sign;
		double wantZ = this.headingZ * sign;

		Direction exit = this.findRailExit(level, wantX, wantZ);
		if (exit == null) {
			return; // Engines only pull on rails.
		}

		double target = Math.abs(this.notch) / (double) MAX_NOTCH * TOP_SPEED;
		Vec3 v = this.getDeltaMovement();
		double speed = Math.sqrt(v.x * v.x + v.z * v.z);

		if (speed < 1.0E-3) {
			// Standing start: push out along the rail toward the way we want to go.
			this.setDeltaMovement(exit.getStepX() * ACCELERATION, v.y, exit.getStepZ() * ACCELERATION);
			return;
		}

		double ux = v.x / speed;
		double uz = v.z / speed;
		if (ux * wantX + uz * wantZ > 0.0) {
			if (speed >= target) {
				return; // At or above this notch's speed: coast.
			}
			double next = Math.min(speed + ACCELERATION, target);
			this.setDeltaMovement(ux * next, v.y, uz * next);
		} else {
			// Rolling the wrong way for this notch: brake. Traction takes over once stopped.
			double next = Math.max(0.0, speed - BRAKING);
			this.setDeltaMovement(ux * next, v.y, uz * next);
		}
	}

	/**
	 * Of the two ends of the rail under the engine, returns the one that points most nearly
	 * along (wantX, wantZ), or null when the engine isn't on a rail.
	 */
	private Direction findRailExit(ServerLevel level, double wantX, double wantZ) {
		BlockPos pos = BlockPos.containing(this.getX(), this.getY(), this.getZ());
		BlockState state = level.getBlockState(pos);
		if (!BaseRailBlock.isRail(state)) {
			pos = pos.below();
			state = level.getBlockState(pos);
			if (!BaseRailBlock.isRail(state)) {
				return null;
			}
		}

		RailShape shape = state.getValue(((BaseRailBlock) state.getBlock()).getShapeProperty());
		Direction[] exits = exitsOf(shape);

		Direction best = exits[0];
		double bestDot = -Double.MAX_VALUE;
		for (Direction d : exits) {
			double dot = d.getStepX() * wantX + d.getStepZ() * wantZ;
			if (dot > bestDot) {
				bestDot = dot;
				best = d;
			}
		}
		return best;
	}

	private static Direction[] exitsOf(RailShape shape) {
		return switch (shape) {
			case NORTH_SOUTH, ASCENDING_NORTH, ASCENDING_SOUTH -> new Direction[] {Direction.NORTH, Direction.SOUTH};
			case EAST_WEST, ASCENDING_EAST, ASCENDING_WEST -> new Direction[] {Direction.EAST, Direction.WEST};
			case SOUTH_EAST -> new Direction[] {Direction.SOUTH, Direction.EAST};
			case SOUTH_WEST -> new Direction[] {Direction.SOUTH, Direction.WEST};
			case NORTH_WEST -> new Direction[] {Direction.NORTH, Direction.WEST};
			case NORTH_EAST -> new Direction[] {Direction.NORTH, Direction.EAST};
			default -> new Direction[] {Direction.NORTH, Direction.SOUTH};
		};
	}

	private void blowWhistle(ServerLevel level) {
		this.whistleCooldown = 30;
		level.playSound(null, this.getX(), this.getY() + 1.0, this.getZ(),
				ModSounds.LOCOMOTIVE_WHISTLE, SoundSource.NEUTRAL, 4.0F, 1.0F);
		double[] stack = this.stackPosition();
		level.sendParticles(ParticleTypes.CLOUD, stack[0], stack[1] - 0.2, stack[2], 6, 0.05, 0.15, 0.05, 0.02);
	}

	private void makeSmokeAndSound(ServerLevel level, boolean working) {
		if (this.fuel <= 0) {
			return;
		}
		double[] stack = this.stackPosition();

		if (working) {
			Vec3 v = this.getDeltaMovement();
			double speed = Math.sqrt(v.x * v.x + v.z * v.z);

			if (++this.smokeTimer >= 3) {
				this.smokeTimer = 0;
				level.sendParticles(ParticleTypes.LARGE_SMOKE, stack[0], stack[1], stack[2], 1, 0.06, 0.02, 0.06, 0.03);
			}

			// Chuffs come faster as the engine picks up speed.
			int interval = Mth.clamp((int) Math.round(18.0 - speed * 35.0), 4, 18);
			if (--this.chuffTimer <= 0) {
				this.chuffTimer = interval;
				float pitch = 0.9F + level.getRandom().nextFloat() * 0.2F;
				level.playSound(null, this.getX(), this.getY(), this.getZ(),
						ModSounds.LOCOMOTIVE_CHUFF, SoundSource.NEUTRAL, 0.7F, pitch);
				level.sendParticles(ParticleTypes.CLOUD, stack[0], stack[1], stack[2], 2, 0.08, 0.05, 0.08, 0.01);
			}
		} else if (++this.smokeTimer >= 15) {
			// Banked fire: a lazy wisp while it waits.
			this.smokeTimer = 0;
			level.sendParticles(ParticleTypes.SMOKE, stack[0], stack[1], stack[2], 1, 0.03, 0.02, 0.03, 0.01);
		}
	}

	/** World position just above the top of the chimney, clear of the driver's eye line. */
	private double[] stackPosition() {
		return new double[] {
				this.getX() + this.headingX * 0.46,
				this.getY() + 1.6,
				this.getZ() + this.headingZ * 0.46
		};
	}

	private Component buildHud() {
		MutableComponent bar = Component.literal("");
		for (int i = MIN_NOTCH; i <= MAX_NOTCH; i++) {
			if (i == 0) {
				bar.append(Component.literal(this.notch == 0 ? " ◆ " : " ◇ ")
						.withStyle(this.notch == 0 ? ChatFormatting.WHITE : ChatFormatting.DARK_GRAY));
				continue;
			}
			boolean lit = i > 0 ? this.notch >= i : this.notch <= i;
			ChatFormatting color = lit ? (i > 0 ? ChatFormatting.GREEN : ChatFormatting.GOLD) : ChatFormatting.DARK_GRAY;
			bar.append(Component.literal(i > 0 ? "▶" : "◀").withStyle(color));
		}

		Component mode;
		if (this.signalHold != null) {
			mode = Component.translatable("hud.ironhorse.signal_hold").withStyle(ChatFormatting.RED);
		} else if (this.automatic) {
			mode = this.freightWaitTicks > 0
					? Component.translatable("hud.ironhorse.auto_loading").withStyle(ChatFormatting.AQUA)
					: this.dwellTicks > 0
					? Component.translatable("hud.ironhorse.auto_waiting", Mth.ceil(this.dwellTicks / 20.0)).withStyle(ChatFormatting.AQUA)
					: Component.translatable("hud.ironhorse.auto_running").withStyle(ChatFormatting.AQUA);
		} else if (this.notch > 0) {
			mode = Component.translatable("hud.ironhorse.forward", this.notch).withStyle(ChatFormatting.GREEN);
		} else if (this.notch < 0) {
			mode = Component.translatable("hud.ironhorse.reverse", -this.notch).withStyle(ChatFormatting.GOLD);
		} else if (this.stationBraking) {
			mode = Component.translatable("hud.ironhorse.station_braking").withStyle(ChatFormatting.AQUA);
		} else if (this.atStationTicks > 0) {
			mode = Component.translatable("hud.ironhorse.at_station").withStyle(ChatFormatting.AQUA);
		} else {
			mode = Component.translatable("hud.ironhorse.idle").withStyle(ChatFormatting.GRAY);
		}

		Component fuelText;
		if (this.fuel <= 0) {
			fuelText = Component.translatable("hud.ironhorse.no_fuel").withStyle(ChatFormatting.RED);
		} else {
			int percent = Mth.ceil(this.fuel * 100.0 / MAX_FUEL);
			fuelText = Component.translatable("hud.ironhorse.fuel", percent)
					.withStyle(percent <= 10 ? ChatFormatting.RED : ChatFormatting.YELLOW);
		}

		return Component.literal("")
				.append(bar)
				.append(Component.literal("  "))
				.append(mode)
				.append(Component.literal("  |  ").withStyle(ChatFormatting.DARK_GRAY))
				.append(fuelText);
	}

	// ------------------------------------------------------------------
	// Saving
	// ------------------------------------------------------------------

	@Override
	public void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("IronHorseFuel", this.fuel);
		output.putInt("IronHorseHasHeading", this.hasHeading ? 1 : 0);
		output.putInt("IronHorseHeadingX", (int) Math.round(this.headingX * 10000.0));
		output.putInt("IronHorseHeadingZ", (int) Math.round(this.headingZ * 10000.0));
		output.putInt("IronHorseAutomatic", this.automatic ? 1 : 0);
		output.putInt("IronHorseCruiseNotch", this.cruiseNotch);
		output.putInt("IronHorseDwell", this.dwellTicks);
		output.putInt("IronHorseReverseOnDeparture", this.reverseOnDeparture ? 1 : 0);
	}

	@Override
	public void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.fuel = Mth.clamp(input.getIntOr("IronHorseFuel", 0), 0, MAX_FUEL);
		this.hasHeading = input.getIntOr("IronHorseHasHeading", 0) == 1;
		this.headingX = input.getIntOr("IronHorseHeadingX", 0) / 10000.0;
		this.headingZ = input.getIntOr("IronHorseHeadingZ", 10000) / 10000.0;
		this.automatic = input.getIntOr("IronHorseAutomatic", 0) == 1;
		this.cruiseNotch = input.getIntOr("IronHorseCruiseNotch", AUTO_CRUISE_NOTCH);
		this.dwellTicks = Math.max(0, input.getIntOr("IronHorseDwell", 0));
		this.reverseOnDeparture = input.getIntOr("IronHorseReverseOnDeparture", 0) == 1;
	}
}
