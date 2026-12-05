package net.donila.friend.perception;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.FriendEntity;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;

public final class Eyes {
   private static final int RADIUS = 6;
   private static final double FIELD_OF_VIEW = (double)0.5F;
   private static final int MIN_LIGHT = 5;

   private Eyes() {
   }

   public static boolean isOre(BlockState state) {
      return state.isIn(ConventionalBlockTags.ORES);
   }

   public static Vec3d gaze(FriendEntity friend) {
      return friend.getRotationVector(friend.getPitch(), friend.getHeadYaw());
   }

   public static List<Sighting> look(FriendEntity friend) {
      List<Sighting> seen = new ArrayList();

      for(Sighting sighting : inspect(friend)) {
         if (sighting.verdict() == Eyes.Verdict.SEEN) {
            seen.add(sighting);
         }
      }

      return seen;
   }

   public static List<Sighting> inspect(FriendEntity friend) {
      World level = friend.getWorld();
      BlockPos center = friend.getBlockPos();
      Vec3d eye = friend.getEyePos();
      Vec3d look = gaze(friend);
      List<Sighting> result = new ArrayList();

      for(BlockPos pos : BlockPos.iterate(center.method_10069(-6, -6, -6), center.method_10069(6, 6, 6))) {
         BlockState state = level.getBlockState(pos);
         if (isOre(state)) {
            BlockPos here = pos.toImmutable();
            Block block = state.getBlock();
            Vec3d target = Vec3d.ofCenter(here);
            double distance = eye.distanceTo(target);
            BlockPos air = exposedFace(level, here);
            if (air == null) {
               result.add(new Sighting(here, block, Eyes.Verdict.BURIED, distance));
            } else {
               Vec3d toTarget = target.subtract(eye).normalize();
               if (look.dotProduct(toTarget) < (double)0.5F) {
                  result.add(new Sighting(here, block, Eyes.Verdict.OUT_OF_VIEW, distance));
               } else {
                  BlockHitResult hit = level.raycast(new RaycastContext(eye, target, ShapeType.field_17558, FluidHandling.field_1348, friend));
                  if (hit.getType() == Type.field_1332 && hit.getBlockPos().equals(here)) {
                     if (level.getLightLevel(air) < 5) {
                        result.add(new Sighting(here, block, Eyes.Verdict.TOO_DARK, distance));
                     } else {
                        result.add(new Sighting(here, block, Eyes.Verdict.SEEN, distance));
                     }
                  } else {
                     result.add(new Sighting(here, block, Eyes.Verdict.BLOCKED, distance));
                  }
               }
            }
         }
      }

      return result;
   }

   private static BlockPos exposedFace(World level, BlockPos pos) {
      for(Direction dir : Direction.values()) {
         BlockPos side = pos.method_10093(dir);
         if (level.getBlockState(side).isAir()) {
            return side.toImmutable();
         }
      }

      return null;
   }

   public static enum Verdict {
      SEEN,
      BURIED,
      OUT_OF_VIEW,
      BLOCKED,
      TOO_DARK;

      // $FF: synthetic method
      private static Verdict[] $values() {
         return new Verdict[]{SEEN, BURIED, OUT_OF_VIEW, BLOCKED, TOO_DARK};
      }
   }

   public static record Sighting(BlockPos pos, Block block, Verdict verdict, double distance) {
   }
}
