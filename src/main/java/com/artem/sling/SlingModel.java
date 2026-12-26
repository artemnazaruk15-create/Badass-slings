package com.artem.sling;

import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraftforge.client.ForgeHooksClient;
import org.apache.commons.lang3.tuple.Pair;

import javax.vecmath.Matrix4f;

/**
 * Inventory, hotbar, dropped and framed: only the item sprite.
 * In a hand: "sling_rest" (placed by SlingPose) or, while it is being spun, the "sling_spin" sprite turned by SlingPose.
 */
public class SlingModel
    extends DelegatingModel {

  private final IBakedModel rest;
  private final IBakedModel spin;
  private final boolean spinning;
  private final long spinStart;

  public SlingModel(IBakedModel item, IBakedModel rest, IBakedModel spin, boolean spinning, long spinStart) {

    super(item);
    this.rest = rest;
    this.spin = spin;
    this.spinning = spinning;
    this.spinStart = spinStart;
  }

  @Override
  public Pair<? extends IBakedModel, Matrix4f> handlePerspective(ItemCameraTransforms.TransformType type) {

    switch (type) {
      case FIRST_PERSON_LEFT_HAND:
      case FIRST_PERSON_RIGHT_HAND:
      case THIRD_PERSON_LEFT_HAND:
      case THIRD_PERSON_RIGHT_HAND:

        boolean first = type == ItemCameraTransforms.TransformType.FIRST_PERSON_LEFT_HAND || type == ItemCameraTransforms.TransformType.FIRST_PERSON_RIGHT_HAND;
        boolean left = type == ItemCameraTransforms.TransformType.FIRST_PERSON_LEFT_HAND || type == ItemCameraTransforms.TransformType.THIRD_PERSON_LEFT_HAND;

        if (!this.spinning) {
          Pair<? extends IBakedModel, Matrix4f> p = ForgeHooksClient.handlePerspective(this.rest, type);
          return Pair.of(this.rest, SlingPose.rest(p.getRight(), first, left));
        }

        Pair<? extends IBakedModel, Matrix4f> s = ForgeHooksClient.handlePerspective(this.spin, type);
        return Pair.of(this.spin, SlingPose.spin(s.getRight(), first, left, SpinModel.phase(this.spinStart)));

      default:
        Pair<? extends IBakedModel, Matrix4f> q = ForgeHooksClient.handlePerspective(this.base, type);
        return Pair.of(this.base, q.getRight());
    }
  }
}
