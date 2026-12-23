package com.example.d20.mixin;

import com.example.d20.game.ItemCheck;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** В Fabric API нет события «еда доедена», поэтому перехватываем сами. */
@Mixin(LivingEntity.class)
public abstract class FoodEatenMixin {

    @Inject(method = "eatFood", at = @At("HEAD"))
    private void d20mod$onEatFood(World world, ItemStack stack, FoodComponent food,
                                  CallbackInfoReturnable<ItemStack> cir) {
        if ((Object) this instanceof ServerPlayerEntity player) ItemCheck.onEaten(player);
    }
}
