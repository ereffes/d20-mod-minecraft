package com.example.d20.mixin;

import com.example.d20.game.TradeCheck;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VillagerEntity.class)
public abstract class VillagerTradeMixin {

    @Inject(method = "prepareOffersFor", at = @At("TAIL"))
    private void d20mod$bargain(PlayerEntity player, CallbackInfo ci) {
        if (player instanceof ServerPlayerEntity sp) TradeCheck.bargain((VillagerEntity) (Object) this, sp);
    }
}
