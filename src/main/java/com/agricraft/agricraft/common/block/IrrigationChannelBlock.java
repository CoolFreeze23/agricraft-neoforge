package com.agricraft.agricraft.common.block;

import com.agricraft.agricraft.common.irrigation.IrrigationChannelBlockEntity;
import com.agricraft.agricraft.common.irrigation.IrrigationComponentBlockEntity;
import com.agricraft.agricraft.common.irrigation.Materials;
import com.agricraft.agricraft.common.registry.AgriBlockEntities;
import com.agricraft.agricraft.common.registry.AgriItems;
import com.agricraft.agricraft.common.registry.AgriSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * An irrigation channel carries water between tanks and to sprinklers. A valve can be put in a channel: in a normal
 * channel it is turned by hand, in a hollow channel a redstone signal closes it.
 */
public class IrrigationChannelBlock extends Block implements EntityBlock {

	public static final BooleanProperty NORTH = BooleanProperty.create("north");
	public static final BooleanProperty EAST = BooleanProperty.create("east");
	public static final BooleanProperty SOUTH = BooleanProperty.create("south");
	public static final BooleanProperty WEST = BooleanProperty.create("west");
	public static final EnumProperty<Valve> VALVE = EnumProperty.create("valve", Valve.class);

	private final boolean hollow;
	private final Map<BlockState, VoxelShape> shapes = new ConcurrentHashMap<>();

	public IrrigationChannelBlock(boolean hollow) {
		super(Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F).sound(SoundType.WOOD).noOcclusion().ignitedByLava());
		this.hollow = hollow;
		this.registerDefaultState(this.stateDefinition.any()
				.setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false).setValue(WEST, false)
				.setValue(VALVE, Valve.NONE));
	}

	public boolean isHollow() {
		return this.hollow;
	}

	public static BooleanProperty connection(Direction direction) {
		return switch (direction) {
			case NORTH -> NORTH;
			case EAST -> EAST;
			case SOUTH -> SOUTH;
			case WEST -> WEST;
			default -> throw new IllegalArgumentException("No channel connection for " + direction);
		};
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(NORTH, EAST, SOUTH, WEST, VALVE);
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new IrrigationChannelBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return type == AgriBlockEntities.IRRIGATION_CHANNEL.get() ? (l, p, s, be) -> IrrigationComponentBlockEntity.tick(l, p, s, (IrrigationComponentBlockEntity) be) : null;
	}

	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = this.defaultBlockState();
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			BlockPos neighbour = context.getClickedPos().relative(dir);
			if (context.getLevel().getBlockEntity(neighbour) instanceof IrrigationComponentBlockEntity component
					&& component.getMaterial() == Materials.get(context.getItemInHand())) {
				state = state.setValue(connection(dir), true);
			}
		}
		return state;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (!level.isClientSide()) {
			// the material is known now: update our connections and those of the tanks and channels next to us
			BlockState updated = state;
			for (Direction dir : Direction.Plane.HORIZONTAL) {
				updated = this.updateShape(updated, dir, level.getBlockState(pos.relative(dir)), level, pos, pos.relative(dir));
			}
			if (updated != state) {
				level.setBlock(pos, updated, Block.UPDATE_ALL);
			}
			updated.updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
		}
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
		if (!direction.getAxis().isHorizontal()) {
			return state;
		}
		boolean connected = level.getBlockEntity(pos) instanceof IrrigationChannelBlockEntity channel
				&& level.getBlockEntity(neighborPos) instanceof IrrigationComponentBlockEntity other
				&& other.canConnect(channel);
		return state.setValue(connection(direction), connected);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
		if (this.hollow) {
			this.updateRedstone(state, level, pos);
		}
	}

	/** Hollow channels close their valve while they get a redstone signal. */
	public void updateRedstone(BlockState state, Level level, BlockPos pos) {
		Valve valve = state.getValue(VALVE);
		if (level.isClientSide() || !valve.hasValve()) {
			return;
		}
		boolean shouldBeClosed = level.hasNeighborSignal(pos);
		if (shouldBeClosed != (valve == Valve.CLOSED)) {
			level.setBlock(pos, state.setValue(VALVE, valve.toggle()), Block.UPDATE_ALL);
			playValveSound(level, pos);
		}
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		Valve valve = state.getValue(VALVE);
		if (this.hollow || !valve.hasValve()) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			level.setBlock(pos, state.setValue(VALVE, valve.toggle()), Block.UPDATE_ALL);
			playValveSound(level, pos);
		}
		return InteractionResult.sidedSuccess(level.isClientSide());
	}

	public static void playValveSound(Level level, BlockPos pos) {
		level.playSound(null, pos, AgriSounds.VALVE.get(), SoundSource.BLOCKS,
				2.5F, 2.6F + (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.8F);
	}

	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		List<ItemStack> drops = MaterialBlocks.drops(this, params);
		if (state.getValue(VALVE).hasValve()) {
			drops.add(new ItemStack(AgriItems.CHANNEL_VALVE.get()));
		}
		return drops;
	}

	@Override
	public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
		return MaterialBlocks.cloneStack(this, level, pos);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return this.shapes.computeIfAbsent(state, this.hollow ? IrrigationChannelBlock::hollowShape : IrrigationChannelBlock::normalShape);
	}

	private static VoxelShape normalShape(BlockState state) {
		VoxelShape shape = state.getValue(VALVE).hasValve() ? NormalShapes.BASE_VALVE : NormalShapes.BASE;
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			boolean connected = state.getValue(connection(dir));
			shape = Shapes.or(shape, switch (dir) {
				case NORTH -> connected ? NormalShapes.CHANNEL_NORTH : NormalShapes.NONE_NORTH;
				case SOUTH -> connected ? NormalShapes.CHANNEL_SOUTH : NormalShapes.NONE_SOUTH;
				case WEST -> connected ? NormalShapes.CHANNEL_WEST : NormalShapes.NONE_WEST;
				default -> connected ? NormalShapes.CHANNEL_EAST : NormalShapes.NONE_EAST;
			});
		}
		return shape.optimize();
	}

	private static VoxelShape hollowShape(BlockState state) {
		VoxelShape shape = HollowShapes.BASE;
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			if (!state.getValue(connection(dir))) {
				shape = Shapes.or(shape, switch (dir) {
					case NORTH -> HollowShapes.NONE_NORTH;
					case SOUTH -> HollowShapes.NONE_SOUTH;
					case WEST -> HollowShapes.NONE_WEST;
					default -> HollowShapes.NONE_EAST;
				});
			}
		}
		return shape.optimize();
	}

	public enum Valve implements StringRepresentable {
		NONE(true, false),
		OPEN(true, true),
		CLOSED(false, true);

		private final boolean transfer;
		private final boolean valve;

		Valve(boolean transfer, boolean valve) {
			this.transfer = transfer;
			this.valve = valve;
		}

		public boolean canTransfer() {
			return this.transfer;
		}

		public boolean hasValve() {
			return this.valve;
		}

		public Valve toggle() {
			if (this.hasValve()) {
				return this.canTransfer() ? CLOSED : OPEN;
			}
			return NONE;
		}

		@Override
		public String getSerializedName() {
			return this.name().toLowerCase(Locale.ROOT);
		}
	}

	private static final class NormalShapes {
		static final VoxelShape BASE = Shapes.or(
				Block.box(5, 5, 5, 11, 6, 11),
				Block.box(5, 6, 5, 6, 10, 6),
				Block.box(5, 6, 10, 6, 10, 11),
				Block.box(10, 6, 5, 11, 10, 6),
				Block.box(10, 6, 10, 11, 10, 11));
		static final VoxelShape BASE_VALVE = Shapes.or(BASE, Block.box(5, 10, 5, 11, 16, 11));
		static final VoxelShape CHANNEL_NORTH = Shapes.or(
				Block.box(5, 5, 0, 11, 6, 5),
				Block.box(5, 6, 0, 6, 10, 5),
				Block.box(10, 6, 0, 11, 10, 5));
		static final VoxelShape CHANNEL_SOUTH = CHANNEL_NORTH.move(0, 0, 11 / 16.0);
		static final VoxelShape CHANNEL_WEST = Shapes.or(
				Block.box(0, 5, 5, 5, 6, 11),
				Block.box(0, 6, 5, 5, 10, 6),
				Block.box(0, 6, 10, 5, 10, 11));
		static final VoxelShape CHANNEL_EAST = CHANNEL_WEST.move(11 / 16.0, 0, 0);
		static final VoxelShape NONE_NORTH = Block.box(6, 6, 5, 10, 10, 6);
		static final VoxelShape NONE_SOUTH = NONE_NORTH.move(0, 0, 5 / 16.0);
		static final VoxelShape NONE_WEST = Block.box(5, 6, 6, 6, 10, 10);
		static final VoxelShape NONE_EAST = NONE_WEST.move(5 / 16.0, 0, 0);
	}

	private static final class HollowShapes {
		static final VoxelShape BASE = Shapes.or(
				Block.box(0, 0, 0, 16, 6, 16),
				Block.box(0, 10, 0, 16, 16, 16),
				Block.box(0, 6, 0, 6, 10, 6),
				Block.box(0, 6, 10, 6, 10, 16),
				Block.box(10, 6, 0, 16, 10, 6),
				Block.box(10, 6, 10, 16, 10, 16));
		static final VoxelShape NONE_NORTH = Block.box(6, 6, 0, 10, 10, 6);
		static final VoxelShape NONE_SOUTH = NONE_NORTH.move(0, 0, 10 / 16.0);
		static final VoxelShape NONE_WEST = Block.box(0, 6, 6, 6, 10, 10);
		static final VoxelShape NONE_EAST = NONE_WEST.move(10 / 16.0, 0, 0);
	}

}
