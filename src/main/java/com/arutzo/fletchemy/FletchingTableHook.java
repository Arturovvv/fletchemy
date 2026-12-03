package com.arutzo.fletchemy;

import com.arutzo.fletchemy.menu.FletchingMenu;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.Blocks;

public class FletchingTableHook {

    public static void register() {
        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            // Shift + ПКМ работает как раньше (можно ставить блоки рядом со столом)
            if (player.isSpectator() || player.isShiftKeyDown()) {
                return InteractionResult.PASS;
            }

            BlockPos pos = hitResult.getBlockPos();
            if (!level.getBlockState(pos).is(Blocks.FLETCHING_TABLE)) {
                return InteractionResult.PASS;
            }

            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
                serverPlayer.openMenu(new ExtendedScreenHandlerFactory<BlockPos>() {
                    @Override
                    public BlockPos getScreenOpeningData(ServerPlayer p) {
                        return pos;
                    }

                    @Override
                    public Component getDisplayName() {
                        return Blocks.FLETCHING_TABLE.getName();
                    }

                    @Override
                    public AbstractContainerMenu createMenu(int syncId, Inventory inventory, Player p) {
                        return new FletchingMenu(syncId, inventory, pos);
                    }
                });
            }
            return InteractionResult.SUCCESS;
        });
    }
}