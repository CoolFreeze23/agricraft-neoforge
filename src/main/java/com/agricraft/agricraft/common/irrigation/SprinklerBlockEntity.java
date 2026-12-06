package com.agricraft.agricraft.common.irrigation;

import com.agricraft.agricraft.api.config.AgriCraftConfig;
import com.agricraft.agricraft.api.tools.magnifying.MagnifyingInspectable;
import com.agricraft.agricraft.common.registry.AgriBlockEntities;
import com.agricraft.agricraft.common.registry.AgriParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.IntSupplier;

/**
 * A sprinkler hangs under an irrigation channel and takes water from it. While it has water it waters a 7x7 area
 * below it, one column per tick: farmland gets wet and plants have a chance to grow.
 */
public class SprinklerBlockEntity extends MaterialBlockEntity implements MagnifyingInspectable {

	private static final int WORK_HEIGHT = 5;
	private static final int WORK_RADIUS = 3;
	private static final int WORK_DIAMETER = 1 + 2 * WORK_RADIUS;
	private static final int WORK_AREA = WORK_DIAMETER * WORK_DIAMETER;
	private static final int WORK_COOLDOWN = 20;
	/** One full rotation every 2 seconds. */
	private static final int ROTATION_SPEED = 360 / (20 * 2);

	/** Reads the client's particle setting (0 all, 1 decreased, 2 minimal); set by the client. */
	public static IntSupplier particleSetting = () -> 0;

	private boolean active;
	private int buffer;
	private int columnCounter;
	private int remainingWater;
	private int remainingTicks;
	private int angle;
	private int prevAngle;
	private int particleCounter;

	public SprinklerBlockEntity(BlockPos pos, BlockState state) {
		super(AgriBlockEntities.SPRINKLER.get(), pos, state);
	}

	@Override
	public void addMagnifyingTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(Component.translatable(this.active ? "agricraft.tooltip.sprinkler.active" : "agricraft.tooltip.sprinkler.idle"));
	}

	public boolean isActive() {
		return this.active;
	}

	public int getBuffer() {
		return this.buffer;
	}

	public float getAngle(float partialTicks) {
		float angle = this.angle < this.prevAngle ? this.angle + 360 : this.angle;
		return Mth.lerp(partialTicks, this.prevAngle, angle);
	}

	public static void tick(Level level, BlockPos pos, BlockState state, SprinklerBlockEntity sprinkler) {
		if (!level.isClientSide()) {
			if ((level.getGameTime() + pos.hashCode()) % 20 == 0) {
				// look like the channel it hangs on
				IrrigationChannelBlockEntity channel = sprinkler.getChannel();
				if (channel != null) {
					sprinkler.setMaterial(channel.getMaterial());
				}
			}
			sprinkler.pullWater();
			sprinkler.runSprinklerLogic();
		}
		sprinkler.prevAngle = sprinkler.angle;
		if (sprinkler.isActive()) {
			sprinkler.angle = (sprinkler.angle + ROTATION_SPEED) % 360;
			if (level.isClientSide()) {
				sprinkler.spawnSprinklerParticles();
			}
		}
	}

	@Nullable
	public IrrigationChannelBlockEntity getChannel() {
		if (this.level == null) {
			return null;
		}
		return this.level.getBlockEntity(this.worldPosition.above()) instanceof IrrigationChannelBlockEntity channel ? channel : null;
	}

	protected int getBufferSize() {
		return 2 * AgriCraftConfig.get(AgriCraftConfig.SPRINKLER_WATER_USAGE);
	}

	protected void pullWater() {
		IrrigationChannelBlockEntity channel = this.getChannel();
		if (channel != null) {
			this.buffer += channel.drainWater(Math.max(this.getBufferSize() - this.buffer, 0), true);
		}
	}

	protected void runSprinklerLogic() {
		if (this.remainingTicks <= 0 || this.remainingWater < 0) {
			this.remainingWater = Math.abs(AgriCraftConfig.get(AgriCraftConfig.SPRINKLER_WATER_USAGE));
			this.remainingTicks = WORK_COOLDOWN;
		}
		int waterUsageThisTick = this.remainingWater / this.remainingTicks;
		this.remainingWater -= waterUsageThisTick;
		this.remainingTicks -= 1;
		boolean active = this.buffer >= waterUsageThisTick && this.buffer > 0;
		if (active != this.active) {
			this.active = active;
			this.setChanged();
			this.sync();
		}
		if (!this.active) {
			return;
		}
		this.buffer -= waterUsageThisTick;
		if (this.columnCounter >= 0 && this.columnCounter < WORK_AREA) {
			this.irrigateCurrentColumn();
		}
		this.columnCounter += 1;
		if (this.columnCounter >= WORK_AREA && this.columnCounter >= AgriCraftConfig.get(AgriCraftConfig.SPRINKLE_INTERVAL) || this.columnCounter < 0) {
			this.columnCounter = 0;
		}
		this.setChanged();
	}

	protected void irrigateCurrentColumn() {
		int targetX = this.worldPosition.getX() - WORK_RADIUS + (this.columnCounter % WORK_DIAMETER);
		int targetZ = this.worldPosition.getZ() - WORK_RADIUS + (this.columnCounter / WORK_DIAMETER);
		int startY = this.worldPosition.getY() - 1;
		int stopY = Math.max(this.worldPosition.getY() - WORK_HEIGHT, this.level.getMinBuildHeight());
		this.irrigateColumn(targetX, targetZ, startY, stopY);
	}

	/**
	 * Searches a column from the top down, past air and plants. Plants get a growth tick by chance. Farmland is made
	 * wet and ends the search, like any other block. A plant at the lowest position is out of reach.
	 */
	protected void irrigateColumn(int targetX, int targetZ, int highestY, int lowestY) {
		if (!(this.level instanceof ServerLevel serverLevel)) {
			return;
		}
		for (int targetY = highestY; targetY >= lowestY; targetY--) {
			BlockPos target = new BlockPos(targetX, targetY, targetZ);
			if (!serverLevel.isLoaded(target)) {
				return;
			}
			BlockState state = serverLevel.getBlockState(target);
			if (state.isAir()) {
				continue;
			}
			if (isPlant(state) && targetY != lowestY) {
				if (state.isRandomlyTicking() && serverLevel.getRandom().nextDouble() < AgriCraftConfig.get(AgriCraftConfig.SPRINKLE_GROWTH_CHANCE)) {
					state.randomTick(serverLevel, target, serverLevel.getRandom());
				}
				continue;
			}
			if (state.getBlock() instanceof FarmBlock && state.getValue(FarmBlock.MOISTURE) < FarmBlock.MAX_MOISTURE) {
				serverLevel.setBlock(target, state.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE), Block.UPDATE_CLIENTS);
			}
			return;
		}
	}

	public static boolean isPlant(BlockState state) {
		Block block = state.getBlock();
		return block instanceof BonemealableBlock || block instanceof BushBlock || block instanceof SugarCaneBlock
				|| block instanceof CactusBlock || state.is(BlockTags.CROPS) || state.is(BlockTags.SAPLINGS);
	}

	protected void spawnSprinklerParticles() {
		if (this.level == null) {
			return;
		}
		boolean vapour = this.level.dimensionType().ultraWarm();
		int setting = particleSetting.getAsInt() + (vapour ? 6 : 2);
		this.particleCounter = (this.particleCounter + 1) % setting;
		if (this.particleCounter != 0) {
			return;
		}
		double x = this.worldPosition.getX() + 0.5;
		double y = this.worldPosition.getY() + 0.35;
		double z = this.worldPosition.getZ() + 0.5;
		for (int i = 0; i < 4; i++) {
			float alpha = -(this.angle + 90 * i) * Mth.DEG_TO_RAD;
			float cosA = Mth.cos(alpha);
			float sinA = Mth.sin(alpha);
			double xOffset = (4 / 16.0) * cosA;
			double zOffset = (4 / 16.0) * sinA;
			float radius = 0.35F;
			if (vapour) {
				this.level.addParticle(ParticleTypes.CLOUD, x + xOffset, y, z + zOffset, 0.15 * cosA, 0.25, 0.15 * sinA);
			} else {
				for (int j = 0; j <= 4; j++) {
					float beta = -j * Mth.PI / 8.0F;
					this.level.addParticle(AgriParticles.SPRINKLER.get(),
							x + xOffset * (4 - j) / 4, y, z + zOffset * (4 - j) / 4,
							radius * cosA, radius * Mth.sin(beta), radius * sinA);
				}
			}
		}
		if (vapour) {
			this.level.playLocalSound(this.worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS,
					0.5F, 2.6F + (this.level.getRandom().nextFloat() - this.level.getRandom().nextFloat()) * 0.8F, false);
		}
	}

	@Override
	protected void loadData(CompoundTag tag, HolderLookup.Provider registries) {
		this.active = tag.getBoolean("active");
		this.buffer = tag.getInt("buffer");
		this.columnCounter = tag.getInt("column");
		this.remainingWater = tag.getInt("remaining_water");
		this.remainingTicks = tag.getInt("remaining_ticks");
	}

	@Override
	protected void saveData(CompoundTag tag, HolderLookup.Provider registries) {
		tag.putBoolean("active", this.active);
		tag.putInt("buffer", this.buffer);
		tag.putInt("column", this.columnCounter);
		tag.putInt("remaining_water", this.remainingWater);
		tag.putInt("remaining_ticks", this.remainingTicks);
	}

}
