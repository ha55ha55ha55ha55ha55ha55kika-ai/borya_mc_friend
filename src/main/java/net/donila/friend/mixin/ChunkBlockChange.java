package net.donila.friend.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;

import net.donila.friend.home.Placed;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({WorldChunk.class})
public abstract class ChunkBlockChange {
   @Inject(
      method = {"setBlockState"},
      at = {@At("RETURN")}
   )
   private void mcfriend$сменился(BlockPos pos, BlockState state, boolean moved, CallbackInfoReturnable<BlockState> cir) {
      BlockState было = (BlockState)cir.getReturnValue();
      if (было != null && было.getBlock() != state.getBlock()) {
         World var7 = ((WorldChunk)this).getWorld();
         if (var7 instanceof ServerWorld) {
            ServerWorld server = (ServerWorld)var7;
            Placed.сменился(server, pos, было, state);
         }
      }

   }
}
