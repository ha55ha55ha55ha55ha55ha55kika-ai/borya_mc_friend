package net.donila.friend.client;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.debug.DebugRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction.Axis;

import net.donila.friend.move.Breaking;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;

@Environment(EnvType.CLIENT)
public final class ChiselRenderer {
   private static boolean showing;

   private ChiselRenderer() {
   }

   public static void showing(boolean on) {
      showing = on;
   }

   public static void render(WorldRenderContext context) {
      if (showing) {
         MinecraftClient client = MinecraftClient.getInstance();
         if (client.world != null && client.player != null) {
            HitResult var3 = client.crosshairTarget;
            if (var3 instanceof BlockHitResult) {
               BlockHitResult hit = (BlockHitResult)var3;
               if (client.crosshairTarget.getType() == Type.field_1332) {
                  BlockPos pos = hit.getBlockPos();
                  BlockState state = client.world.getBlockState(pos);
                  if (state.isAir()) {
                     return;
                  }

                  double ticks = Breaking.ticks(client.world, pos, state, (LivingEntity)client.player);
                  String line = ticks >= (double)1000000.0F ? "не сломать" : String.format("%.1f тика · %.2f сек", ticks, ticks / (double)20.0F);
                  double top = state.getOutlineShape(client.world, pos).isEmpty() ? (double)1.0F : state.getOutlineShape(client.world, pos).getMax(Axis.field_11052);
                  DebugRenderer.drawString(context.matrixStack(), context.consumers(), line, (double)pos.getX() + (double)0.5F, (double)pos.getY() + top + 0.55, (double)pos.getZ() + (double)0.5F, -1, 0.012F);
                  return;
               }
            }
         }

      }
   }
}
