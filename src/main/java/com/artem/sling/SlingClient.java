package com.artem.sling;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

import javax.annotation.Nullable;
import java.util.Collections;

@Mod.EventBusSubscriber(modid = SlingMod.MODID, value = Side.CLIENT)
public class SlingClient {

  private static void model(Item item) {

    ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
  }

  @SubscribeEvent
  public static void registerModels(ModelRegistryEvent event) {

    model(ModRegistry.SLING);
    ModelLoader.registerItemVariants(ModRegistry.SLING, new ResourceLocation(SlingMod.MODID, "sling_rest"), new ResourceLocation(SlingMod.MODID, "sling_spin"));
    model(ModRegistry.CLAY);
    model(ModRegistry.BLUE);
    model(ModRegistry.BOMB);
    model(ModRegistry.BEE);
    model(ModRegistry.GLASS);

    for (Item icon : ModRegistry.ICONS) {
      model(icon);
    }

    for (Item flame : ModRegistry.BOMB_FLAME) {
      model(flame);
    }

    RenderingRegistry.registerEntityRenderingHandler(EntitySlingProjectile.class, ProjectileRender::new);
    RenderingRegistry.registerEntityRenderingHandler(EntityGrenade.class, GrenadeRender::new);
    RenderingRegistry.registerEntityRenderingHandler(EntitySpark.class, Invisible::new);
    RenderingRegistry.registerEntityRenderingHandler(EntityBee.class, Invisible::new);
    RenderingRegistry.registerEntityRenderingHandler(EntityToxicCloud.class, Invisible::new);
  }

  @SubscribeEvent
  public static void stitch(TextureStitchEvent.Pre event) {

    event.getMap().registerSprite(new ResourceLocation(SlingMod.MODID, "particles/bee_particle"));

    for (int i = 1; i <= 3; i++) {
      event.getMap().registerSprite(new ResourceLocation(SlingMod.MODID, "particles/potpiece" + i));
      event.getMap().registerSprite(new ResourceLocation(SlingMod.MODID, "particles/hellpiece" + i));
    }
  }

  /** Picks the sling model by where it is drawn (see SlingModel) and whether its holder spins it. */
  @SubscribeEvent
  public static void bake(ModelBakeEvent event) {

    ModelResourceLocation key = new ModelResourceLocation(ModRegistry.SLING.getRegistryName(), "inventory");
    final IBakedModel item = event.getModelRegistry().getObject(key);
    final IBakedModel rest = event.getModelRegistry().getObject(new ModelResourceLocation(SlingMod.MODID + ":sling_rest", "inventory"));
    final IBakedModel spin = event.getModelRegistry().getObject(new ModelResourceLocation(SlingMod.MODID + ":sling_spin", "inventory"));

    if (item == null || rest == null || spin == null) {
      return;
    }

    event.getModelRegistry().putObject(key, new Wrapper(item, rest, spin));
  }

  private static class Wrapper
      extends DelegatingModel {

    private final IBakedModel rest;
    private final IBakedModel spin;
    private boolean lastSpinning;

    Wrapper(IBakedModel item, IBakedModel rest, IBakedModel spin) {

      super(item);
      this.rest = rest;
      this.spin = spin;
    }

    @Override
    public ItemOverrideList getOverrides() {

      return new ItemOverrideList(Collections.emptyList()) {

        @Override
        public IBakedModel handleItemState(IBakedModel model, ItemStack stack, @Nullable World world, @Nullable EntityLivingBase entity) {

          Long spinStart = (entity != null) ? SlingState.CLIENT.get(entity.getEntityId()) : null;
          boolean spinning = spinStart != null;

          if (spinning != lastSpinning && entity instanceof EntityPlayer) {
            lastSpinning = spinning;
            SlingMod.debug((EntityPlayer) entity, "sling model: " + (spinning ? "spin" : "rest"));
          }

          return new SlingModel(Wrapper.this.base, Wrapper.this.rest, Wrapper.this.spin, spinning, spinning ? spinStart : 0L);
        }
      };
    }
  }

  /** The arm that is waving, or null. Sling: the main hand while spinning. Grenade: the hand that prepares it. */
  public static EnumHandSide waveSide(EntityPlayer player) {

    if (SlingState.CLIENT.containsKey(player.getEntityId())) {
      return player.getPrimaryHand();
    }

    if (player == Minecraft.getMinecraft().player && preparing()) {
      return (SlingState.PREP_HAND == EnumHand.MAIN_HAND) ? player.getPrimaryHand() : player.getPrimaryHand().opposite();
    }

    if (player != Minecraft.getMinecraft().player && player.isHandActive() && player.getActiveItemStack().getItem() instanceof ItemGrenade) {
      return (player.getActiveHand() == EnumHand.MAIN_HAND) ? player.getPrimaryHand() : player.getPrimaryHand().opposite();
    }

    return null;
  }

  /**
   * "Bow" arm pose is never wanted in the third person (the sling and grenades only have the bow draw in the first person):
   * an arm that would get it keeps the normal item pose. Covers the active grenade and the hand that holds a grenade next to a spinning sling.
   */
  @SubscribeEvent
  public static void noBowPose(RenderLivingEvent.Pre<?> event) {

    if (!(event.getEntity() instanceof EntityPlayer) || !(event.getRenderer().getMainModel() instanceof ModelBiped)) {
      return;
    }

    EntityPlayer player = (EntityPlayer) event.getEntity();
    ModelBiped model = (ModelBiped) event.getRenderer().getMainModel();
    boolean rightMain = player.getPrimaryHand() == EnumHandSide.RIGHT;
    ItemStack rightHand = rightMain ? player.getHeldItemMainhand() : player.getHeldItemOffhand();
    ItemStack leftHand = rightMain ? player.getHeldItemOffhand() : player.getHeldItemMainhand();

    if (model.rightArmPose == ModelBiped.ArmPose.BOW_AND_ARROW && (rightHand.getItem() instanceof ItemGrenade || rightHand.getItem() instanceof ItemSling)) {
      model.rightArmPose = ModelBiped.ArmPose.ITEM;
    }

    if (model.leftArmPose == ModelBiped.ArmPose.BOW_AND_ARROW && (leftHand.getItem() instanceof ItemGrenade || leftHand.getItem() instanceof ItemSling)) {
      model.leftArmPose = ModelBiped.ArmPose.ITEM;
    }
  }

  /** Puts the player model that can wave in place of the normal one (once per player renderer). */
  @SubscribeEvent
  public static void installWave(RenderLivingEvent.Pre<?> event) {

    if (!(event.getRenderer() instanceof RenderPlayer) || event.getRenderer().getMainModel() instanceof WaveModel) {
      return;
    }

    RenderPlayer renderer = (RenderPlayer) event.getRenderer();
    boolean slim = Minecraft.getMinecraft().getRenderManager().getSkinMap().get("slim") == renderer;

    try {
      ReflectionHelper.setPrivateValue(RenderLivingBase.class, renderer, new WaveModel(slim), "mainModel", "field_77045_g");
    } catch (Throwable t) {
      System.err.println("[badasssling] could not install the waving player model: " + t);
    }
  }

  /** Spinning the sling or preparing a grenade does not slow the player down (the game slows to 20% while an item is in use). */
  @SubscribeEvent
  public static void noSlowdown(InputUpdateEvent event) {

    EntityPlayer player = event.getEntityPlayer();

    if (!SlingConfig.get().slowdownWhileUsing && player.isHandActive() && !player.isRiding()
        && (player.getActiveItemStack().getItem() instanceof ItemGrenade || player.getActiveItemStack().getItem() instanceof ItemSling)) {
      event.getMovementInput().moveStrafe *= 5;
      event.getMovementInput().moveForward *= 5;
    }
  }

  /**
   * True while the local player holds the use button with a grenade in the hand that would throw it.
   * Own timer, from the button alone: nothing here depends on the game's "using item" state.
   */
  private static boolean preparing() {

    Minecraft mc = Minecraft.getMinecraft();

    if (mc.player == null || mc.world == null || mc.currentScreen != null || !mc.gameSettings.keyBindUseItem.isKeyDown()) {
      SlingState.PREP_START = -1;
      return false;
    }

    boolean main = mc.player.getHeldItemMainhand().getItem() instanceof ItemGrenade;
    boolean off = mc.player.getHeldItemMainhand().isEmpty() && mc.player.getHeldItemOffhand().getItem() instanceof ItemGrenade;

    if (!main && !off) {
      SlingState.PREP_START = -1;
      return false;
    }

    if (SlingState.PREP_START < 0) {
      SlingState.PREP_START = mc.world.getTotalWorldTime();
      SlingMod.debug(mc.player, "preparing a grenade: button down, " + (main ? "main hand" : "off hand"));
    }

    SlingState.PREP_HAND = main ? EnumHand.MAIN_HAND : EnumHand.OFF_HAND;
    return true;
  }

  /**
   * A throw can change the stack in the hand (one grenade is taken at once). The game then thinks the player
   * switched items and drops the "using item" state. This puts the new stack back in as the one in use.
   */
  @SubscribeEvent
  public static void keepUse(net.minecraftforge.fml.common.gameevent.TickEvent.ClientTickEvent event) {

    if (event.phase != net.minecraftforge.fml.common.gameevent.TickEvent.Phase.START) {
      return;
    }

    Minecraft mc = Minecraft.getMinecraft();

    if (mc.player == null || !mc.player.isHandActive()) {
      return;
    }

    ItemStack held = mc.player.getHeldItem(mc.player.getActiveHand());
    ItemStack active = mc.player.getActiveItemStack();

    if (held != active && !held.isEmpty() && !active.isEmpty() && held.getItem() == active.getItem()) {

      try {
        ReflectionHelper.setPrivateValue(EntityLivingBase.class, mc.player, held, "activeItemStack", "field_184627_bm");
      } catch (Throwable t) {
        // nothing more can be done
      }
    }
  }


  @SubscribeEvent
  public static void hotbarStart(net.minecraftforge.client.event.RenderGameOverlayEvent.Pre event) {

    if (event.getType() == net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType.HOTBAR) {
      SlingState.GUI_DRAW = true;
    }
  }

  @SubscribeEvent
  public static void hotbarEnd(net.minecraftforge.client.event.RenderGameOverlayEvent.Post event) {

    if (event.getType() == net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType.HOTBAR) {
      SlingState.GUI_DRAW = false;
    }
  }

  @SubscribeEvent
  public static void screenStart(net.minecraftforge.client.event.GuiScreenEvent.DrawScreenEvent.Pre event) {

    SlingState.GUI_DRAW = true;
  }

  @SubscribeEvent
  public static void screenEnd(net.minecraftforge.client.event.GuiScreenEvent.DrawScreenEvent.Post event) {

    SlingState.GUI_DRAW = false;
  }

  public static class ProjectileRender
      extends RenderSnowball<EntitySlingProjectile> {

    public ProjectileRender(RenderManager manager) {

      super(manager, ModRegistry.ICONS[0], Minecraft.getMinecraft().getRenderItem());
    }

    @Override
    public ItemStack getStackToRender(EntitySlingProjectile entity) {

      return new ItemStack(ModRegistry.icon(entity.getAmmoIndex()));
    }
  }

  public static class GrenadeRender
      extends RenderSnowball<EntityGrenade> {

    public GrenadeRender(RenderManager manager) {

      super(manager, ModRegistry.CLAY, Minecraft.getMinecraft().getRenderItem());
    }

    @Override
    public ItemStack getStackToRender(EntityGrenade entity) {

      ItemGrenade item;

      switch (entity.getKind()) {
        case BLUE:
          item = ModRegistry.BLUE;
          break;
        case BOMB:
          item = ModRegistry.BOMB;
          break;
        case BEE:
          item = ModRegistry.BEE;
          break;
        case GLASS:
          item = ModRegistry.GLASS;
          break;
        default:
          item = ModRegistry.CLAY;
          break;
      }

      if (entity.isLit() && entity.getKind() == ItemGrenade.Kind.BOMB) {
        return new ItemStack(ModRegistry.BOMB_FLAME[(entity.ticksExisted / 2) % 2]); // burning, the flame flickers
      }

      return new ItemStack(item);
    }
  }

  public static class Invisible<T extends Entity>
      extends Render<T> {

    public Invisible(RenderManager manager) {

      super(manager);
    }

    @Override
    public void doRender(T entity, double x, double y, double z, float yaw, float partialTicks) {
      // drawn with particles
    }

    @Nullable
    @Override
    protected ResourceLocation getEntityTexture(T entity) {

      return null;
    }
  }
}
