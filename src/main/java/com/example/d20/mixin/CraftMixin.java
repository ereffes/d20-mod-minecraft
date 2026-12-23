package com.example.d20.mixin;

import com.example.d20.game.CraftCheck;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Item.class)
public abstract class CraftMixin {

    @Inject(method = "onCraftByPlayer", at = @At("TAIL"))
    private void d20mod$onCraft(ItemStack stack, World world, PlayerEntity player, CallbackInfo ci) {
        if (player instanceof ServerPlayerEntity sp) CraftCheck.onCrafted(stack, sp);
    }
}
