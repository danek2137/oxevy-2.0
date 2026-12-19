package me.alpha432.oxevy.mixin.entity;

import me.alpha432.oxevy.Oxevy;
import me.alpha432.oxevy.features.modules.movement.FreeCam;
import me.alpha432.oxevy.features.modules.render.FreeLookModule;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
//? if < 26.3
import net.minecraft.world.entity.EntityType;
//? if >= 26.3
//import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
public abstract class MixinFreecamLocalPlayer extends AbstractClientPlayer {

    private MixinFreecamLocalPlayer() {
        super(null, null);
    }

    @Inject(method = "isShiftKeyDown", at = @At("HEAD"), cancellable = true)
    private void onIsShiftKeyDown(CallbackInfoReturnable<Boolean> cir) {
        FreeCam freecam = Oxevy.moduleManager.getModuleByClass(FreeCam.class);
        if (freecam.isEnabled()) {
            cir.setReturnValue(false);
        }
    }

    @Override
    public void turn(double deltaYaw, double deltaPitch) {
        FreeCam freecam = Oxevy.moduleManager.getModuleByClass(FreeCam.class);
        if (freecam.isEnabled()) {
            freecam.turn(deltaYaw, deltaPitch);
            return;
        }

        FreeLookModule freelook = Oxevy.moduleManager.getModuleByClass(FreeLookModule.class);
        if (freelook.isEnabled() && freelook.mode.getValue() == FreeLookModule.Mode.Camera) {
            freelook.cameraYaw += (float) deltaYaw;
            freelook.cameraPitch += (float) deltaPitch;
            freelook.cameraPitch = Mth.clamp(freelook.cameraPitch, -90, 90);
            return;
        }

        super.turn(deltaYaw, deltaPitch);
    }

    @Inject(method = "pick", at = @At("HEAD"), cancellable = true)
    private static void onPick(Entity entity, double maxDist, double delta, float partialTicks, CallbackInfoReturnable<HitResult> cir) {
        FreeCam freecam = Oxevy.moduleManager.getModuleByClass(FreeCam.class);
        if (!freecam.isEnabled()) return;

        Vec3 camPos = freecam.getCamPos(partialTicks);
        Vec3 camEnd = camPos.add(freecam.getScaledCamDir(maxDist));

        HitResult blockHit = entity.level().clip(new ClipContext(camPos, camEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, entity));

        Vec3 camStart = freecam.getCamPos(1.0F);
        Vec3 scaledDir = freecam.getScaledCamDir(maxDist);
        Vec3 entityEnd = camStart.add(scaledDir);
        //? if < 26.3
        AABB bounds = EntityType.PLAYER.getDimensions().makeBoundingBox(camStart).expandTowards(scaledDir).inflate(1.0);
        //? if >= 26.3
        //AABB bounds = EntityTypes.PLAYER.getDimensions().makeBoundingBox(camStart).expandTowards(scaledDir).inflate(1.0);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(entity, camStart, entityEnd, bounds, e -> !e.isSpectator() && e.isPickable(), maxDist * maxDist);

        if (entityHit != null && blockHit != null) {
            double blockDist = camStart.distanceToSqr(blockHit.getLocation());
            double entityDist = camStart.distanceToSqr(entityHit.getLocation());
            cir.setReturnValue(blockDist < entityDist ? blockHit : entityHit);
        } else if (entityHit != null) {
            cir.setReturnValue(entityHit);
        } else {
            cir.setReturnValue(blockHit);
        }
    }

    @Inject(method = "aiStep", at = @At("HEAD"), cancellable = true)
    private void onAiStep(CallbackInfo ci) {
        FreeCam freecam = Oxevy.moduleManager.getModuleByClass(FreeCam.class);
        if (freecam.isEnabled()) {
            ci.cancel();
        }
    }

    @Inject(method = "sendPosition", at = @At("HEAD"), cancellable = true)
    private void onSendPosition(CallbackInfo ci) {
        FreeCam freecam = Oxevy.moduleManager.getModuleByClass(FreeCam.class);
        if (freecam.isEnabled()) {
            ci.cancel();
        }
    }
}
