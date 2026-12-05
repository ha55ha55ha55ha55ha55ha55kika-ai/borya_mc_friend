package net.donila.friend.move;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.List;

public record Danger(List<Vec3d> где) implements Hazard {
   public static final Danger NONE = new Danger(List.of());
   public static final double РАДИУС = (double)16.0F;
   static final double ЗА_БЛОК = (double)2.0F;

   public boolean есть() {
      return !this.где.isEmpty();
   }

   private double ближе(BlockPos feet) {
      double лучше = Double.MAX_VALUE;

      for(Vec3d з : this.где) {
         double д = Math.hypot((double)feet.getX() + (double)0.5F - з.x, (double)feet.getZ() + (double)0.5F - з.z);
         if (д < лучше) {
            лучше = д;
         }
      }

      return лучше;
   }

   public double дальность(BlockPos feet) {
      return this.ближе(feet);
   }

   public int body(BlockPos feet) {
      double д = this.ближе(feet);
      return д >= (double)Integer.MAX_VALUE ? Integer.MAX_VALUE : (int)Math.floor(д);
   }

   public double toll(BlockPos feet, double walkCost) {
      if (this.где.isEmpty()) {
         return (double)0.0F;
      } else {
         double д = this.ближе(feet);
         return д >= (double)16.0F ? (double)0.0F : ((double)16.0F - д) * (double)2.0F * walkCost;
      }
   }
}
