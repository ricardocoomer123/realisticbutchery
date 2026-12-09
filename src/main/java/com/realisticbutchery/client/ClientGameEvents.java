package com.realisticbutchery.client;

import com.realisticbutchery.RealisticButcheryMod;
import com.realisticbutchery.butchery.ButcheryWeapons;
import com.realisticbutchery.client.compat.sable.SableClientCompat;
import com.realisticbutchery.client.physics.OrganPhysicsSimulation;
import com.realisticbutchery.config.ButcheryClientConfig;
import com.realisticbutchery.item.AnimalHeadItem;
import com.realisticbutchery.item.ButcherKnifeItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ShearsItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = RealisticButcheryMod.MOD_ID, value = Dist.CLIENT)
public final class ClientGameEvents {
    private static boolean hidPlayerHeadForAnimalHead;
    private static boolean pendingOpenHudEditor;

    private ClientGameEvents() {
    }

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("butcheryhud")
                        .executes(ctx -> {
                            pendingOpenHudEditor = true;
                            return 1;
                        })
                        .then(Commands.literal("reset").executes(ctx -> {
                            ButcheryClientConfig.HUD_ENABLED.set(true);
                            ButcheryClientConfig.HUD_SHOW_PROGRESS_BAR.set(true);
                            ButcheryClientConfig.HUD_ANCHOR.set(ButcheryClientConfig.HudAnchor.ABOVE_HOTBAR);
                            ButcheryClientConfig.HUD_OFFSET_X.set(0);
                            ButcheryClientConfig.HUD_OFFSET_Y.set(0);
                            ButcheryClientConfig.HUD_SCALE.set(1.0D);
                            ButcheryClientConfig.SPEC.save();
                            ctx.getSource().sendSuccess(
                                    () -> Component.translatable("screen.realisticbutchery.hud_editor.reset_done"),
                                    false
                            );
                            return 1;
                        }))
        );
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            pendingOpenHudEditor = false;
            ClientKnifeAnimationState.reset();
            ClientButcheryGestureController.reset();
            SableClientCompat.reset();
            CinematicButcheryCamera.reset();
            ProceduralDeathAnimator.reset();
            OrganPhysicsSimulation.reset();
            return;
        }
        if (pendingOpenHudEditor && mc.screen == null) {
            pendingOpenHudEditor = false;
            mc.setScreen(new HudEditorScreen());
        }
        if (!mc.isPaused()) {
            ClientKnifeAnimationState.tick(mc.level.getGameTime());
            ClientButcheryGestureController.tick(mc);
            SableClientCompat.tick(mc);
            CinematicButcheryCamera.tick(mc);
            OrganPhysicsSimulation.tick(mc.level);
        }
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        float partialTick = (float) event.getPartialTick();
        float pitchKick = ClientButcheryGestureController.getInterpolatedRecoilPitch(partialTick)
                + SableClientCompat.getInterpolatedRecoilPitch(partialTick);
        float yawKick = ClientButcheryGestureController.getInterpolatedRecoilYaw(partialTick);
        float rollKick = ClientButcheryGestureController.getInterpolatedRecoilRoll(partialTick)
                + SableClientCompat.getInterpolatedRecoilRoll(partialTick);
        if (pitchKick != 0.0F || yawKick != 0.0F || rollKick != 0.0F) {
            event.setPitch(event.getPitch() + pitchKick);
            event.setYaw(event.getYaw() + yawKick);
            event.setRoll(event.getRoll() + rollKick);
        }
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        if (event.usedConfiguredFov()) {
            double zoomed = Math.max(38.0D, event.getFOV() + CinematicButcheryCamera.getFovDeltaDeg((float) event.getPartialTick()));
            event.setFOV(zoomed);
            ClientButcheryGestureController.recordFov(zoomed, true);
        } else {
            ClientButcheryGestureController.recordFov(event.getFOV(), false);
        }
    }

    @SubscribeEvent
    public static void onRenderGuiLayerPre(RenderGuiLayerEvent.Pre event) {
        if (VanillaGuiLayers.CROSSHAIR.equals(event.getName())
                && (ClientButcheryGestureController.isHudLocked() || SableClientCompat.isHudLocked())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onInteractionKeyMappingTriggered(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.isUseItem()
                && (ClientButcheryGestureController.shouldInterceptUseClick(mc) || SableClientCompat.shouldInterceptUseClick(mc))) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        ClientButcheryHud.render(event.getGuiGraphics(), event.getPartialTick().getGameTimeDeltaPartialTick(true));
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        if (event.getEntity().getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof AnimalHeadItem
                && event.getRenderer().getModel() instanceof PlayerModel<AbstractClientPlayer> model) {
            model.head.visible = false;
            model.hat.visible = false;
            hidPlayerHeadForAnimalHead = true;
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        if (hidPlayerHeadForAnimalHead
                && event.getRenderer().getModel() instanceof PlayerModel<AbstractClientPlayer> model) {
            model.head.visible = true;
            model.hat.visible = true;
            hidPlayerHeadForAnimalHead = false;
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getHand() == InteractionHand.OFF_HAND) {
            if (ClientButcheryGestureController.shouldHideVanillaOffHand(mc) || SableClientCompat.isCinematicActive(mc)) {
                event.setCanceled(true);
            }
            return;
        }
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        if (SableClientCompat.shouldRenderCustomHand(mc, event.getItemStack())) {
            if (!(event.getItemStack().getItem() instanceof ButcherKnifeItem)) {
                event.setCanceled(true);
            }
            SableClientCompat.renderCustomHand(
                    event.getPoseStack(),
                    event.getMultiBufferSource(),
                    event.getPackedLight(),
                    event.getPartialTick(),
                    event.getEquipProgress(),
                    event.getItemStack()
            );
            SableClientCompat.renderCinematicOffHand(
                    event.getPoseStack(),
                    event.getMultiBufferSource(),
                    event.getPackedLight(),
                    event.getPartialTick()
            );
            return;
        }
        boolean handledAny = false;
        if (event.getItemStack().isEmpty()) {
            if (ClientButcheryGestureController.shouldRenderCustomTurnHand(mc)) {
                event.setCanceled(true);
                ClientButcheryGestureController.renderCustomTurnHand(
                        event.getPoseStack(),
                        event.getMultiBufferSource(),
                        event.getPackedLight(),
                        event.getPartialTick()
                );
                handledAny = true;
            } else if (ClientButcheryGestureController.shouldRenderCustomEmptyHand(mc)) {
                event.setCanceled(true);
                ClientButcheryGestureController.renderCustomPluckingHand(
                        event.getPoseStack(),
                        event.getMultiBufferSource(),
                        event.getPackedLight(),
                        event.getPartialTick()
                );
                handledAny = true;
            } else if (ClientButcheryGestureController.hasHandFeatherSpecks()) {
                ClientButcheryGestureController.renderIdleHandFeatherSpecks(
                        event.getPoseStack(),
                        event.getMultiBufferSource(),
                        event.getPackedLight(),
                        event.getPartialTick()
                );
            }
        } else if (event.getItemStack().getItem() instanceof ShearsItem
                && ClientButcheryGestureController.shouldRenderCustomShears(mc)) {
            event.setCanceled(true);
            ClientButcheryGestureController.renderCustomShearsHand(
                    event.getPoseStack(),
                    event.getMultiBufferSource(),
                    event.getPackedLight(),
                    event.getPartialTick(),
                    event.getItemStack()
            );
            handledAny = true;
        } else if (event.getItemStack().getItem() instanceof ButcherKnifeItem
                && ClientButcheryGestureController.shouldRenderKnifeGrippingArm(mc)) {
            ClientButcheryGestureController.renderKnifeGrippingArm(
                    event.getPoseStack(),
                    event.getMultiBufferSource(),
                    event.getPackedLight(),
                    event.getPartialTick(),
                    event.getEquipProgress()
            );
            handledAny = true;
        } else if (ButcheryWeapons.isVanillaOrModdedSharpWeapon(event.getItemStack())
                && ClientButcheryGestureController.shouldRenderCustomSharpWeapon(mc)) {
            event.setCanceled(true);
            ClientButcheryGestureController.renderCustomSharpWeaponHand(
                    event.getPoseStack(),
                    event.getMultiBufferSource(),
                    event.getPackedLight(),
                    event.getPartialTick(),
                    event.getEquipProgress(),
                    event.getItemStack()
            );
            handledAny = true;
        }
        if (handledAny) {
            ClientButcheryGestureController.renderCinematicOffHand(
                    event.getPoseStack(),
                    event.getMultiBufferSource(),
                    event.getPackedLight(),
                    event.getPartialTick()
            );
        }
    }
}
