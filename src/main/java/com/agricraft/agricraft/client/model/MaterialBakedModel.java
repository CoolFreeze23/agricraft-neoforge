package com.agricraft.agricraft.client.model;

import com.agricraft.agricraft.common.irrigation.MaterialBlockEntity;
import com.agricraft.agricraft.common.irrigation.Materials;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Wraps the model of a tank, channel, grate or sprinkler. The models are drawn with oak planks; this model swaps the
 * oak planks texture for the texture of the planks the block (from its block entity) or item (from its material
 * component) is made of.
 */
public class MaterialBakedModel extends BakedModelWrapper<BakedModel> {

	private static final ResourceLocation OAK_PLANKS = ResourceLocation.withDefaultNamespace("block/oak_planks");
	private static final Map<Block, TextureAtlasSprite> SPRITES = new ConcurrentHashMap<>();
	private static final Map<TextureAtlasSprite, Map<BakedQuad, BakedQuad>> QUADS = new ConcurrentHashMap<>();
	@Nullable
	private static TextureAtlasSprite oakSprite;

	@Nullable
	private final TextureAtlasSprite fixedSprite;
	private final Map<TextureAtlasSprite, MaterialBakedModel> itemModels;
	private final ItemOverrides overrides;

	public MaterialBakedModel(BakedModel originalModel) {
		this(originalModel, null);
	}

	private MaterialBakedModel(BakedModel originalModel, @Nullable TextureAtlasSprite fixedSprite) {
		super(originalModel);
		this.fixedSprite = fixedSprite;
		this.itemModels = new ConcurrentHashMap<>();
		this.overrides = fixedSprite != null ? ItemOverrides.EMPTY : new ItemOverrides() {
			@Override
			public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
				TextureAtlasSprite sprite = spriteOf(Materials.get(stack));
				return MaterialBakedModel.this.itemModels.computeIfAbsent(sprite, s -> new MaterialBakedModel(MaterialBakedModel.this.originalModel, s));
			}
		};
	}

	/** Forgets the textures found so far; called when resources are reloaded. */
	public static void clearCaches() {
		SPRITES.clear();
		QUADS.clear();
		oakSprite = null;
	}

	private static TextureAtlasSprite oakSprite() {
		if (oakSprite == null) {
			oakSprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(OAK_PLANKS);
		}
		return oakSprite;
	}

	/** @return the texture of a material: the particle texture of its block model */
	public static TextureAtlasSprite spriteOf(@Nullable Block material) {
		if (material == null || material == Materials.DEFAULT) {
			return oakSprite();
		}
		return SPRITES.computeIfAbsent(material, block ->
				Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getBlockModel(block.defaultBlockState()).getParticleIcon(ModelData.EMPTY));
	}

	private TextureAtlasSprite sprite(ModelData data) {
		return this.fixedSprite != null ? this.fixedSprite : spriteOf(data.get(MaterialBlockEntity.MATERIAL));
	}

	@Override
	public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {
		return this.getQuads(state, side, rand, ModelData.EMPTY, null);
	}

	@Override
	public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand, ModelData extraData, @Nullable RenderType renderType) {
		List<BakedQuad> quads = this.originalModel.getQuads(state, side, rand, extraData, renderType);
		TextureAtlasSprite target = this.sprite(extraData);
		TextureAtlasSprite oak = oakSprite();
		if (target == oak || quads.isEmpty()) {
			return quads;
		}
		Map<BakedQuad, BakedQuad> cache = QUADS.computeIfAbsent(target, s -> new ConcurrentHashMap<>());
		List<BakedQuad> result = new ArrayList<>(quads.size());
		for (BakedQuad quad : quads) {
			result.add(quad.getSprite() == oak ? cache.computeIfAbsent(quad, q -> retexture(q, oak, target)) : quad);
		}
		return result;
	}

	private static BakedQuad retexture(BakedQuad quad, TextureAtlasSprite from, TextureAtlasSprite to) {
		int[] vertices = quad.getVertices().clone();
		for (int i = 0; i < 4; i++) {
			int offset = i * IQuadTransformer.STRIDE + IQuadTransformer.UV0;
			float u = Float.intBitsToFloat(vertices[offset]);
			float v = Float.intBitsToFloat(vertices[offset + 1]);
			vertices[offset] = Float.floatToRawIntBits(to.getU(from.getUOffset(u)));
			vertices[offset + 1] = Float.floatToRawIntBits(to.getV(from.getVOffset(v)));
		}
		return new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), to, quad.isShade(), quad.hasAmbientOcclusion());
	}

	@Override
	public TextureAtlasSprite getParticleIcon(ModelData data) {
		TextureAtlasSprite particle = this.originalModel.getParticleIcon(data);
		return particle == oakSprite() ? this.sprite(data) : particle;
	}

	@Override
	public TextureAtlasSprite getParticleIcon() {
		return this.getParticleIcon(ModelData.EMPTY);
	}

	@Override
	public ItemOverrides getOverrides() {
		return this.overrides;
	}

	@Override
	public BakedModel applyTransform(ItemDisplayContext context, PoseStack poseStack, boolean applyLeftHandTransform) {
		// apply the transform of the wrapped model, but keep drawing through this one
		this.originalModel.applyTransform(context, poseStack, applyLeftHandTransform);
		return this;
	}

	@Override
	public List<BakedModel> getRenderPasses(ItemStack itemStack, boolean fabulous) {
		return List.of(this);
	}

}
