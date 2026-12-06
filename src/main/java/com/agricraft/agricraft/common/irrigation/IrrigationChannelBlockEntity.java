package com.agricraft.agricraft.common.irrigation;

import com.agricraft.agricraft.api.config.AgriCraftConfig;
import com.agricraft.agricraft.common.block.IrrigationChannelBlock;
import com.agricraft.agricraft.common.registry.AgriBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * An irrigation channel, normal or hollow. Water flows between channels and tanks of the same material, unless the
 * channel has a closed valve.
 */
public class IrrigationChannelBlockEntity extends IrrigationComponentBlockEntity {

	private static final float MIN_Y = 6 / 16.0F;
	private static final float MAX_Y = 10 / 16.0F;
	private static final int HEIGHT_INTERVALS = 6;
	private static final float CONTENT_DELTA_FRACTION = 0.10F;

	// client side valve animation
	@Nullable
	private IrrigationChannelBlock.Valve lastValve;
	private ValveState valveState = ValveState.NONE;
	private int counter;

	public IrrigationChannelBlockEntity(BlockPos pos, BlockState state) {
		super(AgriBlockEntities.IRRIGATION_CHANNEL.get(), pos, state);
	}

	public IrrigationChannelBlock.Valve getValve() {
		BlockState state = this.getBlockState();
		return state.hasProperty(IrrigationChannelBlock.VALVE) ? state.getValue(IrrigationChannelBlock.VALVE) : IrrigationChannelBlock.Valve.NONE;
	}

	@Override
	public void addMagnifyingTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		super.addMagnifyingTooltip(tooltip, isPlayerSneaking);
		if (this.hasValve()) {
			tooltip.add(Component.translatable(this.isOpen() ? "agricraft.tooltip.valve.open" : "agricraft.tooltip.valve.closed"));
		}
	}

	public boolean hasValve() {
		return this.getValve().hasValve();
	}

	public boolean isOpen() {
		return this.getValve().canTransfer();
	}

	public boolean isClosed() {
		return this.getValve() == IrrigationChannelBlock.Valve.CLOSED;
	}

	/** Only normal channels show a hand wheel; hollow channels are opened and closed by redstone. */
	public boolean hasHandWheel() {
		return this.getBlockState().getBlock() instanceof IrrigationChannelBlock channel && !channel.isHollow();
	}

	public ValveState getValveState() {
		return this.valveState;
	}

	/** @return the position of the valve: 1 for open, 0 for closed */
	public float getValveAnimationProgress(float partialTicks) {
		return this.valveState.getAnimationProgress(this.counter, partialTicks);
	}

	@Override
	protected void tickComponent() {
		if (this.level == null || !this.level.isClientSide()) {
			return;
		}
		IrrigationChannelBlock.Valve valve = this.getValve();
		if (valve != this.lastValve) {
			if (this.lastValve != null && this.lastValve.hasValve() && valve.hasValve()) {
				this.valveState = valve.canTransfer() ? ValveState.OPENING : ValveState.CLOSING;
				this.counter = this.valveState.getDuration();
			} else {
				this.valveState = !valve.hasValve() ? ValveState.NONE : valve.canTransfer() ? ValveState.OPEN : ValveState.CLOSED;
				this.counter = 0;
			}
			this.lastValve = valve;
		}
		if (this.counter > 0) {
			this.counter--;
			if (this.counter <= 0) {
				this.valveState = this.valveState.getResult();
			}
		}
	}

	@Override
	protected int getBlockCapacity() {
		return AgriCraftConfig.get(AgriCraftConfig.CHANNEL_CAPACITY);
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
	protected int getLevelIntervalCount() {
		return HEIGHT_INTERVALS;
	}

	@Override
	protected float getContentDeltaFraction() {
		return CONTENT_DELTA_FRACTION;
	}

	@Override
	public boolean canConnect(IrrigationComponentBlockEntity other) {
		return this.isSameMaterial(other);
	}

	@Override
	public boolean canTransfer(IrrigationComponentBlockEntity other, Direction dir) {
		return this.canConnect(other) && this.isOpen();
	}

	public enum ValveState {
		NONE(0),
		OPEN(1),
		CLOSED(0),
		OPENING(CLOSED, OPEN, 20),
		CLOSING(OPEN, CLOSED, 20);

		private final ValveState from;
		private final ValveState to;
		private final int duration;
		private final float target;

		ValveState(float target) {
			this.from = this;
			this.to = this;
			this.duration = -1;
			this.target = target;
		}

		ValveState(ValveState from, ValveState to, int duration) {
			this.from = from;
			this.to = to;
			this.duration = duration;
			this.target = to.target;
		}

		public float getAnimationProgress(int counter, float partialTicks) {
			if (this.duration > 0) {
				return Mth.lerp(Math.min(1.0F, Math.max(0, counter - partialTicks) / this.duration), this.to.target, this.from.target);
			}
			return this.target;
		}

		public ValveState getResult() {
			return this.to;
		}

		public int getDuration() {
			return this.duration;
		}
	}

}
