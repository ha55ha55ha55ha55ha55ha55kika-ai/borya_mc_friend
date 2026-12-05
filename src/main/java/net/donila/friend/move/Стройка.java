package net.donila.friend.move;

import net.minecraft.util.math.BlockPos;

import java.util.List;

public final class Стройка implements Hazard {
   private final List<BlockPos> блоки;

   public Стройка(List<BlockPos> блоки) {
      this.блоки = блоки;
   }

   public int body(BlockPos feet) {
      int ближе = Integer.MAX_VALUE;

      for(BlockPos блок : this.блоки) {
         ближе = Math.min(ближе, Math.max(Math.abs(блок.getX() - feet.getX()), Math.max(Math.abs(блок.getY() - feet.getY()), Math.abs(блок.getZ() - feet.getZ()))));
      }

      return ближе;
   }

   public double toll(BlockPos feet, double walkCost) {
      return (double)0.0F;
   }
}
