package com.agricraft.agricraft.common.irrigation;

import com.agricraft.agricraft.common.registry.AgriDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

/**
 * A block entity that remembers the planks its block is made of, syncs them to the client and hands them to the
 * block model.
 */
public abstract class MaterialBlockEntity extends BlockEntity {

	public static final ModelProperty<Block> MATERIAL = new ModelProperty<>();

	private Block material = Materials.DEFAULT;

	protected MaterialBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public Block getMaterial() {
		return this.material;
	}

	public void setMaterial(Block material) {
		if (this.material != material) {
			this.material = material;
			this.setChanged();
			this.onMaterialChanged();
		}
	}

	public boolean isSameMaterial(@Nullable MaterialBlockEntity other) {
		return other != null && other.material == this.material;
	}

	public boolean isSameMaterial(ItemStack stack) {
		return Materials.get(stack) == this.material;
	}

	protected void onMaterialChanged() {
		if (this.level != null) {
			if (this.level.isClientSide()) {
				this.requestModelDataUpdate();
				this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_IMMEDIATE);
			} else {
				this.sync();
			}
		}
	}

	/** Sends this block entity's data to the clients that see it. */
	public void sync() {
		if (this.level != null && !this.level.isClientSide()) {
			this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	public ModelData getModelData() {
		return ModelData.builder().with(MATERIAL, this.material).build();
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		Block loaded = Materials.load(tag);
		boolean changed = loaded != this.material;
		this.material = loaded;
		this.loadData(tag, registries);
		if (changed && this.level != null && this.level.isClientSide()) {
			this.onMaterialChanged();
		}
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		Materials.save(tag, this.material);
		this.saveData(tag, registries);
	}

	protected void loadData(CompoundTag tag, HolderLookup.Provider registries) {
	}

	protected void saveData(CompoundTag tag, HolderLookup.Provider registries) {
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return this.saveWithoutMetadata(registries);
	}

	@Nullable
	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	protected void applyImplicitComponents(DataComponentInput componentInput) {
		super.applyImplicitComponents(componentInput);
		Block material = componentInput.get(AgriDataComponents.MATERIAL.get());
		if (material != null) {
			this.setMaterial(material);
		}
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);
		if (this.material != Materials.DEFAULT) {
			components.set(AgriDataComponents.MATERIAL.get(), this.material);
		}
	}

	@Override
	public void removeComponentsFromTag(CompoundTag tag) {
		super.removeComponentsFromTag(tag);
		tag.remove("material");
	}

}
