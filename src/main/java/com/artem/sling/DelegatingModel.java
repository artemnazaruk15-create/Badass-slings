package com.artem.sling;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.EnumFacing;
import org.apache.commons.lang3.tuple.Pair;

import javax.annotation.Nullable;
import javax.vecmath.Matrix4f;
import java.util.List;

/** Forwards everything to another baked model; subclasses change just what they need. */
public class DelegatingModel
    implements IBakedModel {

  protected final IBakedModel base;

  public DelegatingModel(IBakedModel base) {

    this.base = base;
  }

  @Override
  public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side, long rand) {

    return this.base.getQuads(state, side, rand);
  }

  @Override
  public boolean isAmbientOcclusion() {

    return this.base.isAmbientOcclusion();
  }

  @Override
  public boolean isGui3d() {

    return this.base.isGui3d();
  }

  @Override
  public boolean isBuiltInRenderer() {

    return this.base.isBuiltInRenderer();
  }

  @Override
  public TextureAtlasSprite getParticleTexture() {

    return this.base.getParticleTexture();
  }

  @Override
  public ItemCameraTransforms getItemCameraTransforms() {

    return this.base.getItemCameraTransforms();
  }

  @Override
  public ItemOverrideList getOverrides() {

    return this.base.getOverrides();
  }

  @Override
  public Pair<? extends IBakedModel, Matrix4f> handlePerspective(ItemCameraTransforms.TransformType type) {

    Pair<? extends IBakedModel, Matrix4f> p = net.minecraftforge.client.ForgeHooksClient.handlePerspective(this.base, type);
    return Pair.of(this, p.getRight());
  }
}
