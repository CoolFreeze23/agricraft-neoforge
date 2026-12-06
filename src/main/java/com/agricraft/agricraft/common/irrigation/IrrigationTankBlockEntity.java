package com.agricraft.agricraft.common.irrigation;

import com.agricraft.agricraft.api.config.AgriCraftConfig;
import com.agricraft.agricraft.common.block.IrrigationTankBlock;
import com.agricraft.agricraft.common.registry.AgriBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/**
 * An irrigation tank. Tanks of the same material that fill a box form one multi-block tank. The block at the lowest
 * corner of the box (the origin) holds the water of the whole tank; the other blocks pass everything on to it.
 */
public class IrrigationTankBlockEntity extends IrrigationComponentBlockEntity implements IFluidHandler {

	private static final float MIN_Y = 2 / 16.0F;
	private static final float MAX_Y = 1;
	private static final int HEIGHT_INTERVALS = 16;
	private static final float CONTENT_DELTA_FRACTION = 0.05F;
	/** Larger structures are not scanned for a multi-block. */
	public static final int MAX_MULTI_BLOCK_SIZE = 4096;
	private static final int RAIN_INTERVAL = 20;

	private BlockPos min;
	private BlockPos max;

	public IrrigationTankBlockEntity(BlockPos pos, BlockState state) {
		super(AgriBlockEntities.IRRIGATION_TANK.get(), pos, state);
		this.min = pos;
		this.max = pos;
	}

	public BlockPos getMultiBlockMin() {
		return this.min;
	}

	public BlockPos getMultiBlockMax() {
		return this.max;
	}

	public boolean isMultiBlock() {
		return !this.min.equals(this.max);
	}

	public boolean isMultiBlockOrigin() {
		return this.min.equals(this.worldPosition);
	}

	public boolean isInMultiBlock(BlockPos pos) {
		return pos.getX() >= this.min.getX() && pos.getY() >= this.min.getY() && pos.getZ() >= this.min.getZ()
				&& pos.getX() <= this.max.getX() && pos.getY() <= this.max.getY() && pos.getZ() <= this.max.getZ();
	}

	public int getMultiBlockVolume() {
		return (this.max.getX() - this.min.getX() + 1) * (this.max.getY() - this.min.getY() + 1) * (this.max.getZ() - this.min.getZ() + 1);
	}

	/** @return the block entity holding the water of this tank, or null when its chunk is not loaded */
	@Nullable
	public IrrigationTankBlockEntity getMultiBlockOrigin() {
		if (this.isMultiBlockOrigin()) {
			return this;
		}
		if (this.level == null || !this.level.isLoaded(this.min)) {
			return null;
		}
		if (this.level.getBlockEntity(this.min) instanceof IrrigationTankBlockEntity origin
				&& origin.min.equals(this.min) && origin.max.equals(this.max)) {
			return origin;
		}
		return null;
	}

	@Override
	protected void tickComponent() {
		if (this.level == null || this.level.isClientSide() || this.worldPosition.getY() != this.max.getY()) {
			return;
		}
		if ((this.level.getGameTime() + this.worldPosition.hashCode()) % RAIN_INTERVAL == 0) {
			int rate = AgriCraftConfig.get(AgriCraftConfig.RAIN_FILL_RATE);
			if (rate > 0 && this.level.isRainingAt(this.worldPosition.above())) {
				this.pushWater(rate * RAIN_INTERVAL, true);
			}
		}
	}

	@Override
	protected void runNetherLogic() {
		// only the layer with the water surface evaporates, so a tall tank does not lose water once per layer
		int surface = Math.min((int) Math.floor(this.getWaterLevel()), this.max.getY());
		if (this.worldPosition.getY() == surface && this.isAtSurfaceColumn()) {
			super.runNetherLogic();
		}
	}

	private boolean isAtSurfaceColumn() {
		return this.worldPosition.getX() == this.min.getX() && this.worldPosition.getZ() == this.min.getZ();
	}

	@Override
	protected float getNetherEvaporationRate() {
		// evaporate as fast as a single block would
		return super.getNetherEvaporationRate() * this.getBlockCapacity() / this.getCapacity();
	}

	@Override
	protected int getBlockCapacity() {
		return AgriCraftConfig.get(AgriCraftConfig.TANK_CAPACITY);
	}

	@Override
	public int getCapacity() {
		return this.getBlockCapacity() * this.getMultiBlockVolume();
	}

	@Override
	protected float getBlockMinLevel() {
		return MIN_Y;
	}

	@Override
	protected float getBlockMaxLevel() {
		return MAX_Y;
	}

	@Override
	public float getMinLevel() {
		return this.min.getY() + MIN_Y;
	}

	@Override
	public float getMaxLevel() {
		return this.max.getY() + MAX_Y;
	}

	@Override
	public int getContent() {
		IrrigationTankBlockEntity origin = this.getMultiBlockOrigin();
		return origin == null ? 0 : origin.getStoredContent();
	}

	@Override
	public float getRenderLevel(float partialTicks) {
		IrrigationTankBlockEntity origin = this.getMultiBlockOrigin();
		if (origin == null) {
			return this.getMinLevel();
		}
		float level = origin == this ? super.getRenderLevel(partialTicks) : origin.getRenderLevel(partialTicks);
		// keep the surface of a full tank inside its top layer
		return Math.min(level, this.getMaxLevel() - 0.0001F);
	}

	@Override
	protected void setContent(int content) {
		IrrigationTankBlockEntity origin = this.getMultiBlockOrigin();
		if (origin == null) {
			return;
		}
		if (origin != this) {
			origin.setContent(content);
			return;
		}
		float before = this.getWaterLevel();
		this.setStoredContent(content);
		this.updateWaterStates(before, this.getWaterLevel());
	}

	@Override
	protected int getLevelIntervalCount() {
		return HEIGHT_INTERVALS;
	}

	@Override
	protected float getContentDeltaFraction() {
		return CONTENT_DELTA_FRACTION;
	}

	@Override
	public boolean canConnect(IrrigationComponentBlockEntity other) {
		return other instanceof IrrigationChannelBlockEntity && this.isSameMaterial(other);
	}

	@Override
	public boolean canTransfer(IrrigationComponentBlockEntity other, Direction dir) {
		return this.canConnect(other);
	}

	/** Updates the {@link IrrigationTankBlock#WATER} state of the layers whose water changed between the two levels. */
	protected void updateWaterStates(float before, float after) {
		if (this.level == null || this.level.isClientSide()) {
			return;
		}
		int layersBefore = this.waterLayers(before);
		int layersAfter = this.waterLayers(after);
		if (layersBefore == layersAfter) {
			return;
		}
		int fromY = this.min.getY() + Math.min(layersBefore, layersAfter);
		int toY = this.min.getY() + Math.max(layersBefore, layersAfter) - 1;
		for (BlockPos pos : BlockPos.betweenClosed(this.min.getX(), fromY, this.min.getZ(), this.max.getX(), toY, this.max.getZ())) {
			BlockState state = this.level.getBlockState(pos);
			if (state.getBlock() instanceof IrrigationTankBlock) {
				boolean water = pos.getY() < this.min.getY() + layersAfter;
				if (state.getValue(IrrigationTankBlock.WATER) != water) {
					this.level.setBlock(pos, state.setValue(IrrigationTankBlock.WATER, water), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				}
			}
		}
	}

	/** @return the number of layers, counted from the bottom, that are at least half full at the given level */
	private int waterLayers(float level) {
		int layers = 0;
		for (int y = this.min.getY(); y <= this.max.getY(); y++) {
			if (level - y > 0.5F) {
				layers++;
			}
		}
		return layers;
	}

	/**
	 * Looks for a box of tanks of the same material around this one, and joins them into one multi-block tank. Water
	 * of the tanks that are joined is kept.
	 */
	public void checkAndFormMultiBlock() {
		if (this.level == null || this.level.isClientSide()) {
			return;
		}
		Set<BlockPos> found = new HashSet<>();
		Deque<BlockPos> queue = new ArrayDeque<>();
		found.add(this.worldPosition);
		queue.add(this.worldPosition);
		int minX = this.worldPosition.getX(), minY = this.worldPosition.getY(), minZ = this.worldPosition.getZ();
		int maxX = minX, maxY = minY, maxZ = minZ;
		while (!queue.isEmpty()) {
			BlockPos pos = queue.poll();
			for (Direction dir : Direction.values()) {
				BlockPos next = pos.relative(dir);
				if (found.contains(next) || !this.level.isLoaded(next)) {
					continue;
				}
				if (this.level.getBlockEntity(next) instanceof IrrigationTankBlockEntity tank && this.isSameMaterial(tank)) {
					found.add(next);
					queue.add(next);
					if (found.size() > MAX_MULTI_BLOCK_SIZE) {
						return;
					}
					minX = Math.min(minX, next.getX());
					minY = Math.min(minY, next.getY());
					minZ = Math.min(minZ, next.getZ());
					maxX = Math.max(maxX, next.getX());
					maxY = Math.max(maxY, next.getY());
					maxZ = Math.max(maxZ, next.getZ());
				}
			}
		}
		int volume = (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
		if (volume != found.size() || volume == 1) {
			// the connected tanks do not fill a box
			return;
		}
		BlockPos newMin = new BlockPos(minX, minY, minZ);
		BlockPos newMax = new BlockPos(maxX, maxY, maxZ);
		if (newMin.equals(this.min) && newMax.equals(this.max)) {
			return;
		}
		// collect the water of the (multi-block) tanks that are joined
		long water = 0;
		for (BlockPos pos : found) {
			if (this.level.getBlockEntity(pos) instanceof IrrigationTankBlockEntity tank && tank.isMultiBlockOrigin()) {
				water += tank.getStoredContent();
			}
		}
		// first move every block into the new multi-block, then update the block states,
		// so the neighbour updates of the state changes find a consistent multi-block
		IrrigationTankBlockEntity origin = null;
		for (BlockPos pos : found) {
			IrrigationTankBlockEntity tank = (IrrigationTankBlockEntity) this.level.getBlockEntity(pos);
			tank.setStoredContent(0);
			tank.min = newMin;
			tank.max = newMax;
			tank.setChanged();
			if (pos.equals(newMin)) {
				origin = tank;
			}
		}
		for (BlockPos pos : found) {
			IrrigationTankBlockEntity tank = (IrrigationTankBlockEntity) this.level.getBlockEntity(pos);
			tank.updateConnections();
			tank.sync();
		}
		if (origin != null) {
			origin.setStoredContent((int) Math.min(water, origin.getCapacity()));
			origin.updateWaterStates(origin.getMinLevel() - 1, origin.getWaterLevel());
			origin.sync();
		}
	}

	/**
	 * Splits the multi-block this tank is part of into single tanks. Each of them keeps the water that was in its own
	 * block.
	 *
	 * @param excluded a block that is being removed, which gets no water
	 */
	public void unFormMultiBlock(@Nullable BlockPos excluded) {
		if (this.level == null || this.level.isClientSide() || !this.isMultiBlock()) {
			return;
		}
		IrrigationTankBlockEntity origin = this.getMultiBlockOrigin();
		float waterLevel = origin == null ? this.getMinLevel() : origin.getWaterLevel();
		BlockPos oldMin = this.min;
		BlockPos oldMax = this.max;
		Set<IrrigationTankBlockEntity> tanks = new HashSet<>();
		for (BlockPos pos : BlockPos.betweenClosed(oldMin, oldMax)) {
			if (!this.level.isLoaded(pos)) {
				continue;
			}
			if (this.level.getBlockEntity(pos) instanceof IrrigationTankBlockEntity tank && tank.min.equals(oldMin) && tank.max.equals(oldMax)) {
				tank.min = tank.worldPosition;
				tank.max = tank.worldPosition;
				tank.setStoredContent(0);
				tank.setChanged();
				tanks.add(tank);
			}
		}
		for (IrrigationTankBlockEntity tank : tanks) {
			if (excluded == null || !excluded.equals(tank.worldPosition)) {
				tank.setStoredContent((int) (Math.max(0, Math.min(1, (waterLevel - tank.getMinLevel()) / (tank.getMaxLevel() - tank.getMinLevel()))) * tank.getCapacity()));
				tank.updateConnections();
				tank.updateWaterStates(tank.getMinLevel() - 1, tank.getWaterLevel());
				tank.sync();
			}
		}
	}

	/** Sets the sides of this block that face other blocks of the multi-block open, and the others closed. */
	public void updateConnections() {
		if (this.level == null) {
			return;
		}
		BlockState state = this.getBlockState();
		if (!(state.getBlock() instanceof IrrigationTankBlock)) {
			return;
		}
		BlockState updated = state.setValue(IrrigationTankBlock.DOWN, this.worldPosition.getY() > this.min.getY());
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			updated = updated.setValue(IrrigationTankBlock.connection(dir), this.connectionTo(dir));
		}
		if (updated != state) {
			this.level.setBlock(this.worldPosition, updated, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	public IrrigationTankBlock.Connection connectionTo(Direction dir) {
		BlockPos pos = this.worldPosition.relative(dir);
		if (this.isMultiBlock() && this.isInMultiBlock(pos)) {
			return IrrigationTankBlock.Connection.TANK;
		}
		if (this.level != null && this.level.isLoaded(pos)
				&& this.level.getBlockEntity(pos) instanceof IrrigationChannelBlockEntity channel && channel.canConnect(this)) {
			return IrrigationTankBlock.Connection.CHANNEL;
		}
		return IrrigationTankBlock.Connection.NONE;
	}

	/** Called when a block next to this one changed. A changed block inside the multi-block breaks it up. */
	public void onNeighbourChanged(BlockPos fromPos) {
		if (this.level == null || this.level.isClientSide() || !this.isMultiBlock() || !this.isInMultiBlock(fromPos) || fromPos.equals(this.worldPosition)) {
			return;
		}
		if (this.level.isLoaded(fromPos)) {
			BlockEntity blockEntity = this.level.getBlockEntity(fromPos);
			if (blockEntity instanceof IrrigationTankBlockEntity tank && tank.min.equals(this.min) && tank.max.equals(this.max) && this.isSameMaterial(tank)) {
				return;
			}
			this.unFormMultiBlock(null);
		}
	}

	@Override
	protected void loadData(CompoundTag tag, HolderLookup.Provider registries) {
		this.min = NbtUtils.readBlockPos(tag, "min").orElse(this.worldPosition);
		this.max = NbtUtils.readBlockPos(tag, "max").orElse(this.worldPosition);
		super.loadData(tag, registries);
	}

	@Override
	protected void saveData(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveData(tag, registries);
		tag.put("min", NbtUtils.writeBlockPos(this.min));
		tag.put("max", NbtUtils.writeBlockPos(this.max));
	}

	// Fluid handler: the tank holds water

	@Override
	public int getTanks() {
		return 1;
	}

	@Override
	public FluidStack getFluidInTank(int tank) {
		int content = this.getContent();
		return tank == 0 && content > 0 ? new FluidStack(Fluids.WATER, content) : FluidStack.EMPTY;
	}

	@Override
	public int getTankCapacity(int tank) {
		return tank == 0 ? this.getCapacity() : 0;
	}

	@Override
	public boolean isFluidValid(int tank, FluidStack stack) {
		return tank == 0 && stack.getFluid() == Fluids.WATER;
	}

	@Override
	public int fill(FluidStack resource, FluidAction action) {
		return resource.getFluid() == Fluids.WATER ? this.pushWater(resource.getAmount(), action.execute()) : 0;
	}

	@Override
	public FluidStack drain(FluidStack resource, FluidAction action) {
		return resource.getFluid() == Fluids.WATER ? this.drain(resource.getAmount(), action) : FluidStack.EMPTY;
	}

	@Override
	public FluidStack drain(int maxDrain, FluidAction action) {
		int drained = this.drainWater(maxDrain, action.execute());
		return drained > 0 ? new FluidStack(Fluids.WATER, drained) : FluidStack.EMPTY;
	}

	/** @return whether the tank's water covers at least half of the given block */
	public static boolean isHalfFull(Level level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof IrrigationTankBlockEntity tank && tank.getWaterLevel() - pos.getY() > 0.5F;
	}

}
