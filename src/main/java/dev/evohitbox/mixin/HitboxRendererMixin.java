package dev.evohitbox.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.evohitbox.Config;
import dev.evohitbox.render.BoxRenderer;
import dev.evohitbox.render.Highlight;
import net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Вызывается игрой только при включённых хитбоксах (F3+B). */
@Mixin(EntityHitboxDebugRenderer.class)
public class HitboxRendererMixin {

    @Inject(method = "showHitboxes(Lnet/minecraft/world/entity/Entity;FZ)V", at = @At("TAIL"))
    private void evohitbox$draw(Entity entity, float partialTick, boolean serverEntity, CallbackInfo ci) {
        if (serverEntity) return;
        Config.Entry entry = Highlight.entryFor(entity);
        if (entry != null) BoxRenderer.draw(Highlight.renderBox(entity, partialTick), Config.get(), entry);
    }

    /** Прячет белую коробку под нашей. Линии глаз и взгляда остаются. */
    @WrapOperation(
            method = "showHitboxes(Lnet/minecraft/world/entity/Entity;FZ)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/gizmos/Gizmos;cuboid(Lnet/minecraft/world/phys/AABB;Lnet/minecraft/gizmos/GizmoStyle;)Lnet/minecraft/gizmos/GizmoProperties;"),
            require = 0)
    private GizmoProperties evohitbox$hideVanilla(AABB box, GizmoStyle style, Operation<GizmoProperties> original,
                                                  Entity entity, float partialTick, boolean serverEntity) {
        if (!serverEntity && Highlight.entryFor(entity) != null
                && box.equals(Highlight.renderBox(entity, partialTick))) {
            return original.call(box, GizmoStyle.stroke(0));
        }
        return original.call(box, style);
    }
}
