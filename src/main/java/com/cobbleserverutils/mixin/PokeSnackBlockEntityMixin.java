package com.cobbleserverutils.mixin;

import com.cobblemon.mod.common.block.entity.PokeSnackBlockEntity;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import java.util.Comparator;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=PokeSnackBlockEntity.class,remap=false)
public class PokeSnackBlockEntityMixin {
   private static final float NEAR_INSTANT_TICKS = 0.05F;
   private static final int MAX_NEARBY_WILD = 10;
   private static final String MEGABOSS_TAG = "megabosses_boss";
   private static final int EXTRA_SPAWNS_PER_TICK = 20;
   private static final double PLAYER_RANGE = 128.0;

   @Inject(method = "getRandomTicksBetweenSpawns()F", at = @At("RETURN"), cancellable = true)
   private void roga$fasterSnackConsumption(CallbackInfoReturnable<Float> cir) {
      cir.setReturnValue(0.05F);
   }

   @Inject(method = "randomTick()V", at = @At("HEAD"))
   private void roga$boostSnackRate(CallbackInfo ci) {
      PokeSnackBlockEntity self = (PokeSnackBlockEntity)(Object)this;
      net.minecraft.world.level.Level level = self.getLevel();
      if (level != null) {
         net.minecraft.core.BlockPos pos = self.getBlockPos();
         net.minecraft.world.entity.player.Player player = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 128.0, false);
         if (player != null) {
            for (int i = 0; i < 20; i++) {
               self.attemptSpawn(player);
            }
         }
      }
   }

   @Inject(method = "attemptSpawn(Lnet/minecraft/world/entity/player/Player;)V", at = @At("HEAD"))
   private void roga$makeRoomForSnack(net.minecraft.world.entity.player.Player player, CallbackInfo ci) {
      PokeSnackBlockEntity self = (PokeSnackBlockEntity)(Object)this;
      if (self.getLevel() instanceof net.minecraft.server.level.ServerLevel server) {
         net.minecraft.core.BlockPos pos = self.getBlockPos();
         net.minecraft.world.phys.AABB area = new net.minecraft.world.phys.AABB(pos).inflate(8.0);
         List<PokemonEntity> wild = server.getEntitiesOfClass(
            PokemonEntity.class,
            area,
            entity -> {
               Pokemon p = entity.getPokemon();
               return p.isWild()
                  && entity.getTethering() == null
                  && !entity.isBusy()
                  && entity.getBattle() == null
                  && !p.getPersistentData().getBoolean("megabosses_boss");
            }
         );
         if (wild.size() >= 10) {
            wild.stream().max(Comparator.comparingInt(e -> e.tickCount)).ifPresent(net.minecraft.world.entity.Entity::discard);
         }
      }
   }
}
