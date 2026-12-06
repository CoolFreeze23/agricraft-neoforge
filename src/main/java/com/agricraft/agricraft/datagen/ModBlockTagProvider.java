package com.agricraft.agricraft.datagen;

import com.agricraft.agricraft.common.registry.AgriBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

public class ModBlockTagProvider extends BlockTagsProvider {

	public ModBlockTagProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider, @Nullable ExistingFileHelper existingFileHelper) {
		super(output, lookupProvider, "minecraft", existingFileHelper);
	}

	@Override
	protected void addTags(HolderLookup.Provider provider) {
		this.tag(BlockTags.MAINTAINS_FARMLAND).add(AgriBlocks.CROP.get());
		// the irrigation blocks are wooden, as in AgriCraft 3
		this.tag(BlockTags.MINEABLE_WITH_AXE).add(AgriBlocks.IRRIGATION_TANK.get(), AgriBlocks.IRRIGATION_CHANNEL.get(),
				AgriBlocks.IRRIGATION_CHANNEL_HOLLOW.get(), AgriBlocks.SPRINKLER.get(), AgriBlocks.GRATE.get());
		this.tag(Tags.Blocks.VILLAGER_FARMLANDS).add(Blocks.CLAY, Blocks.CRIMSON_NYLIUM, Blocks.MYCELIUM, Blocks.PODZOL, Blocks.SAND, Blocks.SOUL_SAND, Blocks.SOUL_SOIL, Blocks.WARPED_NYLIUM, Blocks.GRAVEL);
		// Jaslumine needs aluminum ore below its soil: accept mods that spell it "aluminium"
		this.tag(TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", "ores/aluminum")))
				.addOptionalTag(ResourceLocation.fromNamespaceAndPath("c", "ores/aluminium"));
	}

}
