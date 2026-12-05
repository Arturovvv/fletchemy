package com.arutzo.fletchemy.client.mixin;

import com.arutzo.fletchemy.item.QuiverItem;
import com.arutzo.fletchemy.network.CycleQuiverArrowPayload;
import com.mojang.blaze3d.platform.InputConstants;
import com.arutzo.fletchemy.client.QuiverCycleInput;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class QuiverCycleClickMixin {

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void fletchemy$cycleQuiverArrow(CallbackInfo ci) {
        Minecraft client = (Minecraft) (Object) this;

        if (client.player == null || client.screen != null) {
            return;
        }

        if (QuiverItem.findQuiver(client.player).isEmpty()) {
            return;
        }

        long window = client.getWindow().getWindow();
        boolean shift = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT_SHIFT)
                || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_RIGHT_SHIFT);
        boolean ctrl = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT_CONTROL)
                || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_RIGHT_CONTROL);

        if (shift && ctrl) {
            if (!QuiverCycleInput.handled) {
                QuiverCycleInput.handled = true;
                ClientPlayNetworking.send(new CycleQuiverArrowPayload());
            }
            ci.cancel();
        }
    }
}