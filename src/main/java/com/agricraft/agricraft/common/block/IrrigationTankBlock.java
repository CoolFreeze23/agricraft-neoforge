package com.agricraft.agricraft.common.block;

import com.agricraft.agricraft.api.config.AgriCraftConfig;
import com.agricraft.agricraft.common.irrigation.IrrigationChannelBlockEntity;
import com.agricraft.agricraft.common.irrigation.IrrigationComponentBlockEntity;
import com.agricraft.agricraft.common.irrigation.IrrigationTankBlockEntity;
import com.agricraft.agricraft.common.registry.AgriBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * An irrigation tank, made of planks. Tanks that fill a box join into one big tank. Buckets and other fluid containers
 * fill and drain it, it collects rain, and a ladder can be put on its sides.
 */
public class IrrigationTankBlock extends Block implements EntityBlock {

	public static final EnumProperty<Connection> NORTH = EnumProperty.create("north", Connection.class);
	public static final EnumProperty<Connection> EAST = EnumProperty.create("east", Connection.class);
	public static final EnumProperty<Connection> SOUTH = EnumProperty.create("south", Connection.class);
	public static final EnumProperty<Connection> WEST = EnumProperty.create("west", Connection.class);
	/** Whether the tank continues below this block (no floor). */
	public static final BooleanProperty DOWN = BooleanProperty.create("down");
	public static final BooleanProperty LADDER = BooleanProperty.create("ladder");
	/** Whether the water fills at least half of this block. */
	public static final BooleanProperty WATER = BooleanProperty.create("water");

	private static final VoxelShape SHAPE_DOWN = Block.box(0, 0, 0, 16, 2, 16);
	private static final Map<BlockState, VoxelShape> SHAPES = new ConcurrentHashMap<>();

	public IrrigationTankBlock() {
		super(Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F).sound(SoundType.WOOD).noOcclusion().ignitedByLava());
		this.registerDefaultState(this.stateDefinition.any()
				.setValue(NORTH, Connection.NONE).setValue(EAST, Connection.NONE)
				.setValue(SOUTH, Connection.NONE).setValue(WEST, Connection.NONE)
				.setValue(DOWN, false).setValue(LADDER, false).setValue(WATER, false));
	}

	public static EnumProperty<Connection> connection(Direction direction) {
		return switch (direction) {
			case NORTH -> NORTH;
			case EAST -> EAST;
			case SOUTH -> SOUTH;
			case WEST -> WEST;
			default -> throw new IllegalArgumentException("No tank connection for " + direction);
		};
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(NORTH, EAST, SOUTH, WEST, DOWN, LADDER, WATER);
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new IrrigationTankBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return type == AgriBlockEntities.IRRIGATION_TANK.get() ? (l, p, s, be) -> IrrigationComponentBlockEntity.tick(l, p, s, (IrrigationComponentBlockEntity) be) : null;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof IrrigationTankBlockEntity tank) {
			// the material is known now: connect to channels, and to the channels next to us
			tank.updateConnections();
			state.updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
			tank.checkAndFormMultiBlock();
		}
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
		if (!direction.getAxis().isHorizontal() || state.getValue(connection(direction)) == Connection.TANK) {
			return state;
		}
		Connection connection = Connection.NONE;
		if (level.getBlockEntity(pos) instanceof IrrigationTankBlockEntity tank
				&& level.getBlockEntity(neighborPos) instanceof IrrigationChannelBlockEntity channel && channel.canConnect(tank)) {
			connection = Connection.CHANNEL;
		}
		return state.setValue(connection(direction), connection);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
		if (level.getBlockEntity(pos) instanceof IrrigationTankBlockEntity tank) {
			tank.onNeighbourChanged(neighborPos);
		}
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof IrrigationTankBlockEntity tank) {
			tank.unFormMultiBlock(pos);
		}
		super.onRemove(state, level, pos, newState, movedByPiston);
	}

	@Override
	public void destroy(LevelAccessor level, BlockPos pos, BlockState state) {
		super.destroy(level, pos, state);
		// a broken tank lets its water out
		if (state.getValue(WATER) && AgriCraftConfig.get(AgriCraftConfig.TANK_SPAWNS_WATER)
				&& !level.dimensionType().ultraWarm() && level.getBlockState(pos).isAir()) {
			level.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
		}
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
		if (FluidUtil.getFluidHandler(stack).isPresent()) {
			// buckets and other fluid containers; the server decides, so a bucket never places its water next to the tank
			if (!level.isClientSide()) {
				FluidUtil.interactWithFluidHandler(player, hand, level, pos, hitResult.getDirection());
			}
			return ItemInteractionResult.sidedSuccess(level.isClientSide());
		}
		if (stack.is(Items.LADDER) && !state.getValue(LADDER)) {
			if (!level.isClientSide()) {
				level.setBlock(pos, state.setValue(LADDER, true), Block.UPDATE_ALL);
				stack.consume(1, player);
				level.playSound(null, pos, SoundType.LADDER.getPlaceSound(), net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.8F);
			}
			return ItemInteractionResult.sidedSuccess(level.isClientSide());
		}
		return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
	}

	@Override
	public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
		return state.getValue(LADDER);
	}

	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		List<ItemStack> drops = MaterialBlocks.drops(this, params);
		if (state.getValue(LADDER)) {
			drops.add(new ItemStack(Items.LADDER));
		}
		return drops;
	}

	@Override
	public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
		return MaterialBlocks.cloneStack(this, level, pos);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.computeIfAbsent(state, IrrigationTankBlock::computeShape);
	}

	private static VoxelShape computeShape(BlockState state) {
		VoxelShape shape = state.getValue(DOWN) ? Shapes.empty() : SHAPE_DOWN;
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			shape = Shapes.join(shape, state.getValue(connection(dir)).getShape(dir), BooleanOp.OR);
		}
		return shape.optimize();
	}

	@Override
	protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
		return true;
	}

	public enum Connection implements StringRepresentable {
		NONE(Block.box(0, 0, 0, 16, 16, 2), Block.box(0, 0, 0, 2, 16, 16)),
		TANK(Shapes.empty(), Shapes.empty()),
		CHANNEL(
				Shapes.or(Block.box(0, 0, 0, 16, 6, 2), Block.box(0, 6, 0, 6, 10, 2), Block.box(10, 6, 0, 16, 10, 2), Block.box(0, 10, 0, 16, 16, 2)),
				Shapes.or(Block.box(0, 0, 0, 2, 6, 16), Block.box(0, 6, 0, 2, 10, 6), Block.box(0, 6, 10, 2, 10, 16), Block.box(0, 10, 0, 2, 16, 16)));

		private final VoxelShape north;
		private final VoxelShape east;
		private final VoxelShape south;
		private final VoxelShape west;

		Connection(VoxelShape north, VoxelShape west) {
			this.north = north;
			this.south = north.move(0, 0, 14 / 16.0);
			this.west = west;
			this.east = west.move(14 / 16.0, 0, 0);
		}

		public VoxelShape getShape(Direction direction) {
			return switch (direction) {
				case NORTH -> this.north;
				case SOUTH -> this.south;
				case EAST -> this.east;
				case WEST -> this.west;
				default -> Shapes.empty();
			};
		}

		@Override
		public String getSerializedName() {
			return this.name().toLowerCase(java.util.Locale.ROOT);
		}
	}

}
