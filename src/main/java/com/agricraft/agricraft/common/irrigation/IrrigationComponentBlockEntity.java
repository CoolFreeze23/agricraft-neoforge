package com.agricraft.agricraft.common.irrigation;

import com.agricraft.agricraft.api.tools.magnifying.MagnifyingInspectable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * An irrigation tank or channel. Each tick a component that holds water levels it out with its horizontal neighbours:
 * water flows from the higher water level to the lower one. Levels are absolute heights in the world, so water can
 * flow down from a tank into a channel and along a line of channels.
 * <p>
 * The logic runs on both sides, so the client can animate the water. The server sends the content to the client when
 * it has drifted more than a set amount from what the client last got.
 */
public abstract class IrrigationComponentBlockEntity extends MaterialBlockEntity implements MagnifyingInspectable {

	/** In the Nether, a component loses 1% of its capacity each tick, so a full one is dry after 5 seconds. */
	public static final float NETHER_DRAIN_FRACTION = 0.01F;

	private int content;
	private int syncedContent;
	private float prevLevel = Float.NaN;

	protected IrrigationComponentBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public static void tick(Level level, BlockPos pos, BlockState state, IrrigationComponentBlockEntity component) {
		component.prevLevel = component.getWaterLevel();
		if (component.getContent() > 0) {
			component.balanceWithNeighbours();
			component.runNetherLogic();
		}
		component.tickComponent();
	}

	protected void tickComponent() {
	}

	/** The capacity of this single block, in mB. */
	protected abstract int getBlockCapacity();

	/** The lowest water level in this block, relative to its position. */
	protected abstract float getBlockMinLevel();

	/** The highest water level in this block, relative to its position. */
	protected abstract float getBlockMaxLevel();

	/** The client is synced when the level has moved more than 1/count of the level range. */
	protected abstract int getLevelIntervalCount();

	/** The client is synced when the content has moved more than this fraction of the capacity. */
	protected abstract float getContentDeltaFraction();

	public abstract boolean canConnect(IrrigationComponentBlockEntity other);

	/** @return whether water can flow between this component and the given one, next to it on the given side */
	public abstract boolean canTransfer(IrrigationComponentBlockEntity other, Direction dir);

	@Override
	public void addMagnifyingTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(Component.translatable("agricraft.tooltip.water", this.getContent(), this.getCapacity()));
	}

	public int getContent() {
		return this.content;
	}

	public int getCapacity() {
		return this.getBlockCapacity();
	}

	public float getMinLevel() {
		return this.worldPosition.getY() + this.getBlockMinLevel();
	}

	public float getMaxLevel() {
		return this.worldPosition.getY() + this.getBlockMaxLevel();
	}

	/** @return the absolute height of the water surface */
	public float getWaterLevel() {
		return this.getMinLevel() + this.getContent() * (this.getMaxLevel() - this.getMinLevel()) / this.getCapacity();
	}

	public float getRenderLevel(float partialTicks) {
		float level = this.getWaterLevel();
		return Float.isNaN(this.prevLevel) ? level : Mth.lerp(partialTicks, this.prevLevel, level);
	}

	/** @return the amount of water one unit of level holds */
	public float getSurfaceFactor() {
		return this.getCapacity() / (this.getMaxLevel() - this.getMinLevel());
	}

	public int pushWater(int max, boolean execute) {
		int fill = Math.max(0, Math.min(this.getCapacity() - this.getContent(), max));
		if (execute && fill > 0) {
			this.setContent(this.getContent() + fill);
		}
		return fill;
	}

	public int drainWater(int max, boolean execute) {
		int drain = Math.max(0, Math.min(this.getContent(), max));
		if (execute && drain > 0) {
			this.setContent(this.getContent() - drain);
		}
		return drain;
	}

	protected void setContent(int content) {
		this.setStoredContent(content);
	}

	/** Sets the content to match an absolute water level. */
	public void setLevel(float level) {
		float fraction = (level - this.getMinLevel()) / (this.getMaxLevel() - this.getMinLevel());
		this.setContent((int) (Mth.clamp(fraction, 0, 1) * this.getCapacity()));
	}

	/** The water held in this block entity itself. */
	protected int getStoredContent() {
		return this.content;
	}

	protected void setStoredContent(int content) {
		this.content = Mth.clamp(content, 0, this.getCapacity());
		if (this.level != null && !this.level.isClientSide()) {
			this.level.blockEntityChanged(this.worldPosition);
			this.syncIfNeeded();
		}
	}

	protected void syncIfNeeded() {
		float range = this.getMaxLevel() - this.getMinLevel();
		float levelDelta = Math.abs(this.content - this.syncedContent) * range / this.getCapacity();
		boolean level = levelDelta >= range / this.getLevelIntervalCount();
		boolean content = Math.abs(this.content - this.syncedContent) >= this.getContentDeltaFraction() * this.getCapacity();
		boolean emptied = (this.content == 0) != (this.syncedContent == 0);
		if (level || content || emptied) {
			this.syncedContent = this.content;
			this.sync();
		}
	}

	protected void balanceWithNeighbours() {
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			IrrigationComponentBlockEntity other = this.getNeighbour(dir);
			if (other == null || !this.canTransfer(other, dir) || !other.canTransfer(this, dir.getOpposite())) {
				continue;
			}
			float ownLevel = this.getWaterLevel();
			float otherLevel = other.getWaterLevel();
			if (ownLevel > otherLevel) {
				float ownFactor = this.getSurfaceFactor();
				float otherFactor = other.getSurfaceFactor();
				// the volume above the other's level (or above our own bottom), shared out by surface
				float volume = (ownLevel - Math.max(otherLevel, this.getMinLevel())) * ownFactor;
				float delta = otherFactor * volume / (ownFactor + otherFactor);
				if (delta > 0) {
					int transfer = Math.min((int) delta, this.getContent());
					transfer = other.pushWater(transfer, true);
					this.drainWater(transfer, true);
				}
			}
		}
	}

	protected void runNetherLogic() {
		if (this.level == null || !this.level.dimensionType().ultraWarm()) {
			return;
		}
		this.drainWater(Math.max(1, (int) (this.getNetherEvaporationRate() * this.getCapacity())), true);
		if (this.level instanceof ServerLevel serverLevel && serverLevel.getRandom().nextDouble() <= 0.20) {
			double x = this.worldPosition.getX() + 0.5 + 0.5 * (serverLevel.getRandom().nextDouble() - 0.5);
			double y = this.getWaterLevel();
			double z = this.worldPosition.getZ() + 0.5 + 0.5 * (serverLevel.getRandom().nextDouble() - 0.5);
			serverLevel.sendParticles(ParticleTypes.CLOUD, x, y, z, 1, 0, 0.15, 0, 0.01);
			serverLevel.playSound(null, this.worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS,
					0.5F, 2.6F + (serverLevel.getRandom().nextFloat() - serverLevel.getRandom().nextFloat()) * 0.8F);
		}
	}

	protected float getNetherEvaporationRate() {
		return NETHER_DRAIN_FRACTION;
	}

	/** @return the component next to this one that it connects to, if its chunk is loaded */
	@Nullable
	public IrrigationComponentBlockEntity getNeighbour(Direction dir) {
		if (this.level == null || !dir.getAxis().isHorizontal()) {
			return null;
		}
		BlockPos pos = this.worldPosition.relative(dir);
		if (!this.level.isLoaded(pos)) {
			return null;
		}
		BlockEntity blockEntity = this.level.getBlockEntity(pos);
		if (blockEntity instanceof IrrigationComponentBlockEntity component && !component.isRemoved() && this.canConnect(component)) {
			return component;
		}
		return null;
	}

	@Override
	protected void loadData(CompoundTag tag, HolderLookup.Provider registries) {
		this.content = Math.max(0, tag.getInt("content"));
		this.syncedContent = this.content;
	}

	@Override
	protected void saveData(CompoundTag tag, HolderLookup.Provider registries) {
		tag.putInt("content", this.content);
	}

}
