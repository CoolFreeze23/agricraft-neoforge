package com.agricraft.agricraft.common.block;

import com.agricraft.agricraft.api.config.AgriCraftConfig;
import com.agricraft.agricraft.common.irrigation.GrateBlockEntity;
import com.agricraft.agricraft.common.item.ClipperItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * A decorative wooden grate. It sits in the middle or at either side of its block, can be climbed when upright, and
 * vines can be grown on either side of it (and cut off with clippers).
 */
public class GrateBlock extends Block implements EntityBlock, SimpleWaterloggedBlock {

	public static final EnumProperty<Direction.Axis> AXIS = EnumProperty.create("direction", Direction.Axis.class);
	public static final EnumProperty<Offset> OFFSET = EnumProperty.create("offset", Offset.class);
	public static final EnumProperty<Vines> VINES = EnumProperty.create("vines", Vines.class);
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	private static final VoxelShape X_DEFAULT = Shapes.or(
			Block.box(7, 1, 0, 9, 3, 16), Block.box(7, 5, 0, 9, 7, 16), Block.box(7, 9, 0, 9, 11, 16), Block.box(7, 13, 0, 9, 15, 16),
			Block.box(7, 0, 1, 9, 16, 3), Block.box(7, 0, 5, 9, 16, 7), Block.box(7, 0, 9, 9, 16, 11), Block.box(7, 0, 13, 9, 16, 15));
	private static final VoxelShape Y_DEFAULT = Shapes.or(
			Block.box(1, 7, 0, 3, 9, 16), Block.box(5, 7, 0, 7, 9, 16), Block.box(9, 7, 0, 11, 9, 16), Block.box(13, 7, 0, 15, 9, 16),
			Block.box(0, 7, 1, 16, 9, 3), Block.box(0, 7, 5, 16, 9, 7), Block.box(0, 7, 9, 16, 9, 11), Block.box(0, 7, 13, 16, 9, 15));
	private static final VoxelShape Z_DEFAULT = Shapes.or(
			Block.box(1, 0, 7, 3, 16, 9), Block.box(5, 0, 7, 7, 16, 9), Block.box(9, 0, 7, 11, 16, 9), Block.box(13, 0, 7, 15, 16, 9),
			Block.box(0, 1, 7, 16, 3, 9), Block.box(0, 5, 7, 16, 7, 9), Block.box(0, 9, 7, 16, 11, 9), Block.box(0, 13, 7, 16, 15, 9));
	private static final VoxelShape[] X_SHAPES = shapes(X_DEFAULT, Direction.Axis.X);
	private static final VoxelShape[] Y_SHAPES = shapes(Y_DEFAULT, Direction.Axis.Y);
	private static final VoxelShape[] Z_SHAPES = shapes(Z_DEFAULT, Direction.Axis.Z);

	private static VoxelShape[] shapes(VoxelShape mid, Direction.Axis axis) {
		VoxelShape[] shapes = new VoxelShape[Offset.values().length];
		for (Offset offset : Offset.values()) {
			double d = offset.getOffset();
			shapes[offset.ordinal()] = mid.move(axis == Direction.Axis.X ? d : 0, axis == Direction.Axis.Y ? d : 0, axis == Direction.Axis.Z ? d : 0);
		}
		return shapes;
	}

	public GrateBlock() {
		super(Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F).sound(SoundType.WOOD).noOcclusion().ignitedByLava());
		this.registerDefaultState(this.stateDefinition.any()
				.setValue(AXIS, Direction.Axis.X).setValue(OFFSET, Offset.MID)
				.setValue(VINES, Vines.NONE).setValue(WATERLOGGED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS, OFFSET, VINES, WATERLOGGED);
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new GrateBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = this.defaultBlockState()
				.setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
		Direction face = context.getClickedFace();
		// continue a grate that was clicked on its edge
		BlockState target = context.getLevel().getBlockState(context.getClickedPos().relative(face.getOpposite()));
		if (target.getBlock() instanceof GrateBlock && face.getAxis() != target.getValue(AXIS)) {
			return state.setValue(AXIS, target.getValue(AXIS)).setValue(OFFSET, target.getValue(OFFSET));
		}
		Vec3 hit = context.getClickLocation();
		double offset;
		if (face.getAxis() == Direction.Axis.Y) {
			if (context.getHorizontalDirection().getAxis() == Direction.Axis.X) {
				state = state.setValue(AXIS, Direction.Axis.X);
				offset = hit.x - Math.floor(hit.x);
			} else {
				state = state.setValue(AXIS, Direction.Axis.Z);
				offset = hit.z - Math.floor(hit.z);
			}
		} else {
			state = state.setValue(AXIS, Direction.Axis.Y);
			offset = hit.y - Math.floor(hit.y);
		}
		if (offset >= 11 / 16.0) {
			return state.setValue(OFFSET, Offset.FAR);
		} else if (offset <= 5 / 16.0) {
			return state.setValue(OFFSET, Offset.NEAR);
		}
		return state.setValue(OFFSET, Offset.MID);
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
		Vines vines = state.getValue(VINES);
		Direction side = hitResult.getDirection().getOpposite();
		if (stack.is(Items.VINE)) {
			if (vines.hasVines(side)) {
				return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
			}
			if (!level.isClientSide()) {
				level.setBlock(pos, state.setValue(VINES, vines.addVines(side)), Block.UPDATE_ALL);
				stack.consume(1, player);
				level.playSound(null, pos, SoundEvents.VINE_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
			}
			return ItemInteractionResult.sidedSuccess(level.isClientSide());
		}
		if (stack.getItem() instanceof ClipperItem && vines.hasVines(side)) {
			if (!level.isClientSide()) {
				level.setBlock(pos, state.setValue(VINES, vines.removeVines(side)), Block.UPDATE_ALL);
				level.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 1.0F, 1.0F);
				if (!player.isCreative()) {
					ItemStack vine = new ItemStack(Items.VINE);
					if (!player.getInventory().add(vine)) {
						player.drop(vine, false);
					}
				}
			}
			return ItemInteractionResult.sidedSuccess(level.isClientSide());
		}
		return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
	}

	@Override
	public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
		return AgriCraftConfig.get(AgriCraftConfig.GRATES_CLIMBABLE) && state.getValue(AXIS) != Direction.Axis.Y;
	}

	@Override
	protected FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
		if (state.getValue(WATERLOGGED)) {
			level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}
		return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
	}

	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		List<ItemStack> drops = MaterialBlocks.drops(this, params);
		int vineCount = state.getValue(VINES).getVineCount();
		if (vineCount > 0) {
			drops.add(new ItemStack(Items.VINE, vineCount));
		}
		return drops;
	}

	@Override
	public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
		return MaterialBlocks.cloneStack(this, level, pos);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		VoxelShape[] shapes = switch (state.getValue(AXIS)) {
			case X -> X_SHAPES;
			case Y -> Y_SHAPES;
			case Z -> Z_SHAPES;
		};
		return shapes[state.getValue(OFFSET).ordinal()];
	}

	public enum Offset implements StringRepresentable {
		NEAR(-6.99 / 16),
		MID(0),
		FAR(6.99 / 16);

		private final double offset;

		Offset(double offset) {
			this.offset = offset;
		}

		public double getOffset() {
			return this.offset;
		}

		@Override
		public String getSerializedName() {
			return this.name().toLowerCase(Locale.ROOT);
		}
	}

	public enum Vines implements StringRepresentable {
		NONE(0),
		FRONT(1),
		BACK(1),
		BOTH(2);

		private final int vineCount;

		Vines(int vineCount) {
			this.vineCount = vineCount;
		}

		public int getVineCount() {
			return this.vineCount;
		}

		public boolean hasVines(Direction direction) {
			return switch (this) {
				case FRONT -> direction.getAxisDirection() == Direction.AxisDirection.POSITIVE;
				case BACK -> direction.getAxisDirection() == Direction.AxisDirection.NEGATIVE;
				case BOTH -> true;
				case NONE -> false;
			};
		}

		public Vines addVines(Direction direction) {
			boolean positive = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE;
			return switch (this) {
				case NONE -> positive ? FRONT : BACK;
				case FRONT -> positive ? FRONT : BOTH;
				case BACK -> positive ? BOTH : BACK;
				case BOTH -> BOTH;
			};
		}

		public Vines removeVines(Direction direction) {
			boolean positive = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE;
			return switch (this) {
				case NONE -> NONE;
				case FRONT -> positive ? NONE : FRONT;
				case BACK -> positive ? BACK : NONE;
				case BOTH -> positive ? BACK : FRONT;
			};
		}

		@Override
		public String getSerializedName() {
			return this.name().toLowerCase(Locale.ROOT);
		}
	}

}
