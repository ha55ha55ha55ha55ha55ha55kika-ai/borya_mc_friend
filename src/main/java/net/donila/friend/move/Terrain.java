package net.donila.friend.move;

import net.minecraft.block.AbstractPressurePlateBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ButtonBlock;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FallingBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.InfestedBlock;
import net.minecraft.block.LeverBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction.Axis;
import net.minecraft.util.math.Direction.AxisDirection;
import net.minecraft.util.math.Direction.Type;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;


public final class Terrain {
   private static final double FULL = 0.99;
   private static final double SHALLOW = 0.4;
   private static final double SIDEWAYS = 0.05;
   public static final int FALLING_STACK = 32;
   public static final double SLIPPERY = 0.61;
   private static final int CLIMB_COLUMN = 64;
   private static final int RANK_PLATE = 0;
   private static final int RANK_LEVER = 1;
   private static final int RANK_BUTTON = 2;
   private static final int RANK_NONE = 3;

   private Terrain() {
   }

   public static boolean passable(BlockView level, BlockPos pos) {
      return passable(level, pos, level.getBlockState(pos));
   }

   public static boolean passable(BlockView level, BlockPos pos, BlockState state) {
      if (state.isAir()) {
         return true;
      } else if (state.isIn(BlockTags.field_22414)) {
         return true;
      } else if (!burning(level, pos) && !hurts(state)) {
         if (litCampfire(state)) {
            return false;
         } else if (state.isOf(Blocks.field_10158) && tntBelow(level, pos)) {
            return false;
         } else if (!wet(level, pos) && !state.getFluidState().isEmpty()) {
            return false;
         } else if (openableDoor(state)) {
            return true;
         } else if (openableGate(state)) {
            return true;
         } else {
            return top(level, pos, state) < 0.99;
         }
      } else {
         return false;
      }
   }

   public static boolean fits(BlockView level, BlockPos feet, double height) {
      return fits(level, feet, height, level.getBlockState(feet));
   }

   public static boolean fits(BlockView level, BlockPos feet, double height, BlockState state) {
      return litCampfire(state) ? false : enters(level, feet, footHeight(level, feet, state) + height, state);
   }

   public static boolean litCampfire(BlockState state) {
      return state.getBlock() instanceof CampfireBlock && (Boolean)state.get(CampfireBlock.LIT);
   }

   public static boolean enters(BlockView level, BlockPos feet, double head) {
      return enters(level, feet, head, level.getBlockState(feet));
   }

   public static boolean enters(BlockView level, BlockPos feet, double head, BlockState feetState) {
      if (!passable(level, feet, feetState)) {
         return false;
      } else {
         for(int y = feet.getY() + 1; (double)y < head; ++y) {
            BlockPos cell = new BlockPos(feet.getX(), y, feet.getZ());
            BlockState state = level.getBlockState(cell);
            if (hurts(state) || burning(level, cell)) {
               return false;
            }

            if (!wet(level, cell) && !state.getFluidState().isEmpty()) {
               return false;
            }

            if (!openableDoor(state) && !state.isIn(BlockTags.field_22414) && bottom(level, cell, state) < head - (double)y) {
               return false;
            }
         }

         return true;
      }
   }

   public static double footHeight(BlockView level, BlockPos feet) {
      return footHeight(level, feet, level.getBlockState(feet));
   }

   public static double footHeight(BlockView level, BlockPos feet, BlockState state) {
      double inside = top(level, feet, state);
      if (inside > (double)0.0F && inside < 0.99) {
         return (double)feet.getY() + inside;
      } else {
         double under = top(level, feet.method_10074());
         return under > (double)1.0F ? (double)feet.getY() + (under - (double)1.0F) : (double)feet.getY();
      }
   }

   public static boolean supported(BlockView level, BlockPos feet) {
      return supported(level, feet, level.getBlockState(feet));
   }

   public static boolean unknown(BlockState state) {
      return state.isOf(Blocks.field_10499);
   }

   public static boolean supported(BlockView level, BlockPos feet, BlockState state) {
      if (holds(level, feet, state) && top(level, feet, state) < 0.99) {
         return !drowned(level, feet, state);
      } else {
         return holds(level, feet.method_10074()) && top(level, feet.method_10074()) >= 0.99;
      }
   }

   private static boolean drowned(BlockView level, BlockPos feet, BlockState state) {
      BlockPos above = feet.up();
      FluidState water = level.getFluidState(above);
      if (!water.isIn(FluidTags.field_15517)) {
         return false;
      } else {
         return (double)1.0F + (double)water.getHeight(level, above) - top(level, feet, state) > 0.4;
      }
   }

   private static boolean holds(BlockView level, BlockPos pos) {
      return holds(level, pos, level.getBlockState(pos));
   }

   private static boolean holds(BlockView level, BlockPos pos, BlockState state) {
      if (unknown(state)) {
         return false;
      } else if (!state.isAir() && !hurts(state) && !burns(state)) {
         if (!wet(level, pos) && !state.getFluidState().isEmpty()) {
            return false;
         } else if (state.isIn(BlockTags.field_22414)) {
            return false;
         } else {
            return top(level, pos, state) > (double)0.0F;
         }
      } else {
         return false;
      }
   }

   public static boolean clearBand(BlockView level, BlockPos column, double low, double high) {
      for(int y = (int)Math.floor(low); y <= (int)Math.floor(high); ++y) {
         if (intrudes(level, new BlockPos(column.getX(), y, column.getZ()), low, high)) {
            return false;
         }
      }

      return true;
   }

   public static boolean intrudes(BlockView level, BlockPos cell, double low, double high) {
      BlockState state = level.getBlockState(cell);
      if (state.isAir()) {
         return false;
      } else if (!hurts(state) && !burning(level, cell)) {
         if (!wet(level, cell) && !state.getFluidState().isEmpty()) {
            return true;
         } else if (state.isIn(BlockTags.field_22414)) {
            return false;
         } else {
            return (double)cell.getY() + bottom(level, cell, state) < high && (double)cell.getY() + top(level, cell, state) > low;
         }
      } else {
         return true;
      }
   }

   public static BlockPos footing(BlockView level, BlockPos pos, double height) {
      for(int drop = 0; drop <= 2; ++drop) {
         BlockPos cell = pos.method_10087(drop);
         if (standable(level, cell, height)) {
            return cell;
         }
      }

      return pos;
   }

   public static boolean standable(BlockView level, BlockPos feet, double height) {
      return standable(level, feet, height, level.getBlockState(feet));
   }

   public static boolean standable(BlockView level, BlockPos feet, double height, BlockState state) {
      if (climbable(state) && !hanging(level, feet)) {
         return fits(level, feet, height, state);
      } else if (wet(state)) {
         if (!wet(level, feet.up())) {
            return fits(level, feet, height, state);
         } else {
            return Moves.ВОДА_ЧИНИТЬ && подСтруёй(level, feet, state) && fits(level, feet, height, state);
         }
      } else {
         return fits(level, feet, height, state) && supported(level, feet, state);
      }
   }

   public static boolean подСтруёй(BlockView level, BlockPos feet, BlockState state) {
      FluidState тут = state.getFluidState();
      if (тут.isIn(FluidTags.field_15517) && !тут.isStill()) {
         FluidState над = level.getFluidState(feet.up());
         if (над.isIn(FluidTags.field_15517) && !над.isStill()) {
            BlockPos низ = feet.method_10074();
            BlockState пол = level.getBlockState(низ);
            return !wet(пол) && holds(level, низ, пол) && top(level, низ, пол) >= 0.99;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean wet(BlockView level, BlockPos pos) {
      return level.getFluidState(pos).isIn(FluidTags.field_15517);
   }

   public static boolean wet(BlockState state) {
      return state.getFluidState().isIn(FluidTags.field_15517);
   }

   public static boolean flowing(BlockView level, BlockPos pos) {
      Vec3d flow = sweep(level, pos);
      return flow.x * flow.x + flow.z * flow.z > 0.0025000000000000005;
   }

   public static Vec3d sweep(BlockView level, BlockPos pos) {
      FluidState fluid = level.getFluidState(pos);
      if (fluid.isIn(FluidTags.field_15517) && !fluid.isStill()) {
         Vec3d flow = fluid.getVelocity(level, pos);
         return new Vec3d(flow.x, (double)0.0F, flow.z);
      } else {
         return Vec3d.ZERO;
      }
   }

   public static boolean burning(BlockView level, BlockPos pos) {
      return level.getFluidState(pos).isIn(FluidTags.field_15518);
   }

   public static boolean surface(BlockView level, BlockPos pos) {
      return wet(level, pos) && !wet(level, pos.up());
   }

   public static boolean pocket(BlockView level, BlockPos feet) {
      if (!(level.getBlockState(feet).getBlock() instanceof DoorBlock)) {
         return false;
      } else if (wet(level, feet.up(2))) {
         return true;
      } else {
         int around = 0;

         for(Direction side : Type.field_11062) {
            if (wet(level, feet.method_10093(side))) {
               ++around;
            }
         }

         return around >= 3;
      }
   }

   public static boolean natural(BlockState state) {
      return state.isIn(BlockTags.field_29822) || state.isIn(BlockTags.field_15466) || state.isIn(BlockTags.field_25806) || state.isIn(BlockTags.field_25807) || state.isIn(BlockTags.field_15503) || state.isIn(BlockTags.field_29823) || state.isOf(Blocks.field_10255) || state.isOf(Blocks.field_10460);
   }

   public static boolean leaky(BlockView level, BlockPos pos, BlockState state) {
      if (!state.isOf(Blocks.field_10295) && !(state.getBlock() instanceof InfestedBlock)) {
         if (sides(level, pos)) {
            return true;
         } else {
            BlockPos up = pos.up();

            for(int i = 0; i < 32 && level.getBlockState(up).getBlock() instanceof FallingBlock; ++i) {
               if (sides(level, up)) {
                  return true;
               }

               up = up.up();
            }

            if (!(level.getBlockState(up).getBlock() instanceof DoorBlock)) {
               return leaks(level, up, true);
            } else {
               BlockPos top = up.up();
               return sides(level, up) || sides(level, top) || leaks(level, top.up(), true);
            }
         }
      } else {
         return true;
      }
   }

   private static boolean sides(BlockView level, BlockPos pos) {
      return leaks(level, pos.east(), false) || leaks(level, pos.west(), false) || leaks(level, pos.south(), false) || leaks(level, pos.north(), false);
   }

   private static boolean leaks(BlockView level, BlockPos pos, boolean above) {
      BlockState state = level.getBlockState(pos);
      if (!above && state.getBlock() instanceof FallingBlock && FallingBlock.canFallThrough(level.getBlockState(pos.method_10074()))) {
         return true;
      } else {
         FluidState fluid = state.getFluidState();
         if (fluid.isEmpty()) {
            return false;
         } else {
            return !above && !fluid.isStill() ? level.getFluidState(pos.method_10074()).isEmpty() : true;
         }
      }
   }

   public static boolean climbable(BlockView level, BlockPos pos) {
      return climbable(level.getBlockState(pos));
   }

   public static boolean slippery(BlockView level, BlockPos feet) {
      return (double)level.getBlockState(feet.method_10074()).getBlock().getSlipperiness() > 0.61;
   }

   public static boolean climbable(BlockState state) {
      return state.isIn(BlockTags.field_22414);
   }

   public static boolean climbTop(BlockView level, BlockPos pos) {
      return climbSafe(level, pos) && !climbable(level, pos.up());
   }

   public static boolean climbFoot(BlockView level, BlockPos pos) {
      return climbSafe(level, pos) && !climbable(level, pos.method_10074());
   }

   public static boolean climbSafe(BlockView level, BlockPos pos) {
      return climbable(level, pos) && !hanging(level, pos);
   }

   public static boolean hanging(BlockView level, BlockPos pos) {
      BlockPos foot = pos;

      for(int i = 0; i < 64 && climbable(level, foot.method_10074()); ++i) {
         foot = foot.method_10074();
      }

      for(int depth = 0; depth <= 3; ++depth) {
         BlockPos feet = foot.method_10087(depth);
         BlockState state = level.getBlockState(feet);
         if (wet(state) || supported(level, feet, state)) {
            return false;
         }
      }

      return true;
   }

   public static BlockPos support(BlockView level, BlockPos feet) {
      return holds(level, feet) ? feet : feet.method_10074();
   }

   public static double edgeHeight(BlockView level, BlockPos pos, Direction from) {
      BlockState state = level.getBlockState(pos);
      if (state.isAir()) {
         return (double)0.0F;
      } else {
         VoxelShape shape = state.getCollisionShape(level, pos);
         if (shape.isEmpty()) {
            return (double)0.0F;
         } else {
            double highest = (double)0.0F;
            boolean reaches = false;

            for(Box box : shape.getBoundingBoxes()) {
               if (touches(box, from)) {
                  reaches = true;
                  highest = Math.max(highest, box.maxY);
               }
            }

            return reaches ? highest : shape.getMax(Axis.field_11052);
         }
      }
   }

   public static double supportReach(BlockView level, BlockPos pos, double ux, double uz, double top) {
      BlockState state = level.getBlockState(pos);
      if (state.isAir()) {
         return (double)0.0F;
      } else {
         VoxelShape shape = state.getCollisionShape(level, pos);
         if (shape.isEmpty()) {
            return (double)0.0F;
         } else {
            double furthest = (double)0.0F;

            for(Box box : shape.getBoundingBoxes()) {
               if (!(box.maxY < top - 1.0E-4)) {
                  double x = (ux > (double)0.0F ? box.maxX : box.minX) - (double)0.5F;
                  double z = (uz > (double)0.0F ? box.maxZ : box.minZ) - (double)0.5F;
                  furthest = Math.max(furthest, x * ux + z * uz);
               }
            }

            return furthest;
         }
      }
   }

   public static double footingReach(BlockView level, BlockPos feet, double ux, double uz) {
      BlockPos stands = support(level, feet);
      double top = footHeight(level, feet) - (double)stands.getY();
      return supportReach(level, stands, ux, uz, top);
   }

   public static double supportReach(BlockView level, BlockPos pos, double ux, double uz) {
      BlockState state = level.getBlockState(pos);
      if (state.isAir()) {
         return (double)0.0F;
      } else {
         VoxelShape shape = state.getCollisionShape(level, pos);
         return shape.isEmpty() ? (double)0.0F : supportReach(level, pos, ux, uz, shape.getMax(Axis.field_11052));
      }
   }

   private static boolean touches(Box box, Direction side) {
      double edge = 1.0E-4;
      boolean var10000;
      switch (side) {
         case field_11043 -> var10000 = box.minZ <= edge;
         case field_11035 -> var10000 = box.maxZ >= (double)1.0F - edge;
         case field_11039 -> var10000 = box.minX <= edge;
         case field_11034 -> var10000 = box.maxX >= (double)1.0F - edge;
         default -> var10000 = true;
      }

      return var10000;
   }

   static double top(BlockView level, BlockPos pos) {
      return top(level, pos, level.getBlockState(pos));
   }

   private static double top(BlockView level, BlockPos pos, BlockState state) {
      if (state.isAir()) {
         return (double)0.0F;
      } else {
         VoxelShape shape = state.getCollisionShape(level, pos);
         return shape.isEmpty() ? (double)0.0F : shape.getMax(Axis.field_11052);
      }
   }

   private static double bottom(BlockView level, BlockPos pos, BlockState state) {
      if (state.isAir()) {
         return Double.MAX_VALUE;
      } else {
         VoxelShape shape = state.getCollisionShape(level, pos);
         return shape.isEmpty() ? Double.MAX_VALUE : shape.getMin(Axis.field_11052);
      }
   }

   public static boolean openableDoor(BlockState state) {
      return state.getBlock() instanceof DoorBlock && DoorBlock.canOpenByHand(state);
   }

   public static boolean door(BlockView level, BlockPos pos) {
      return level.getBlockState(pos).getBlock() instanceof DoorBlock;
   }

   public static boolean openableGate(BlockState state) {
      return state.getBlock() instanceof FenceGateBlock;
   }

   public static boolean shutGate(BlockView level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      return openableGate(state) && !(Boolean)state.get(FenceGateBlock.OPEN);
   }

   public static BlockPos mechPos(BlockView level, BlockPos door, BlockPos from) {
      if (!door(level, door)) {
         return null;
      } else {
         BlockPos found = null;
         int best = 3;

         for(int dy = 0; dy <= 1; ++dy) {
            for(int dx = -1; dx <= 1; ++dx) {
               for(int dz = -1; dz <= 1; ++dz) {
                  if (dx != 0 || dz != 0) {
                     BlockPos cell = door.method_10069(dx, dy, dz);
                     if (onSide(cell, from)) {
                        int rank = rank(level.getBlockState(cell));
                        if ((rank != 0 || cell.equals(from)) && rank < best) {
                           best = rank;
                           found = cell;
                        }
                     }
                  }
               }
            }
         }

         return found;
      }
   }

   private static int rank(BlockState state) {
      if (state.getBlock() instanceof AbstractPressurePlateBlock) {
         return 0;
      } else if (state.getBlock() instanceof LeverBlock) {
         return 1;
      } else {
         return state.getBlock() instanceof ButtonBlock ? 2 : 3;
      }
   }

   public static boolean tntBelow(BlockView level, BlockPos plate) {
      for(int dy = 1; dy <= 3; ++dy) {
         for(int dx = -1; dx <= 1; ++dx) {
            for(int dz = -1; dz <= 1; ++dz) {
               if (level.getBlockState(plate.method_10069(dx, -dy, dz)).isOf(Blocks.field_10375)) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   public static boolean plate(BlockState state) {
      return state.getBlock() instanceof AbstractPressurePlateBlock;
   }

   private static boolean onSide(BlockPos mech, BlockPos from) {
      int dy = mech.getY() - from.getY();
      return Math.abs(mech.getX() - from.getX()) <= 1 && Math.abs(mech.getZ() - from.getZ()) <= 1 && dy >= 0 && dy <= 1;
   }

   public static boolean mechNear(BlockView level, BlockPos door) {
      if (!door(level, door)) {
         return false;
      } else {
         for(int dy = 0; dy <= 1; ++dy) {
            for(int dx = -1; dx <= 1; ++dx) {
               for(int dz = -1; dz <= 1; ++dz) {
                  if ((dx != 0 || dz != 0) && mechanism(level.getBlockState(door.method_10069(dx, dy, dz)))) {
                     return true;
                  }
               }
            }
         }

         return false;
      }
   }

   public static boolean mechanism(BlockState state) {
      return state.getBlock() instanceof AbstractPressurePlateBlock || state.getBlock() instanceof ButtonBlock || state.getBlock() instanceof LeverBlock;
   }

   public static BlockPos doorTwin(BlockView level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      if (!(state.getBlock() instanceof DoorBlock)) {
         return null;
      } else {
         return state.get(DoorBlock.HALF) == DoubleBlockHalf.field_12607 ? pos.up() : pos.method_10074();
      }
   }

   public static boolean shut(BlockState state) {
      return state.getBlock() instanceof DoorBlock && !(Boolean)state.get(DoorBlock.OPEN);
   }

   public static boolean doorBars(BlockView level, BlockPos cell, Direction side, boolean entering, double width) {
      BlockState state = level.getBlockState(cell);
      if (!(state.getBlock() instanceof DoorBlock)) {
         return false;
      } else {
         VoxelShape shape = state.getCollisionShape(level, cell);
         if (shape.isEmpty()) {
            return false;
         } else {
            double half = width / (double)2.0F;
            Direction.Axis aside = side.rotateYClockwise().getAxis();
            if (!(shape.getMax(aside) <= (double)0.5F - half) && !(shape.getMin(aside) >= (double)0.5F + half)) {
               Direction.Axis along = side.getAxis();
               boolean forward = side.getDirection() == AxisDirection.field_11056;
               boolean low = entering == forward;
               double from = low ? (double)0.0F : (double)0.5F - half;
               double to = low ? (double)0.5F + half : (double)1.0F;
               return shape.getMax(along) > from && shape.getMin(along) < to;
            } else {
               return false;
            }
         }
      }
   }

   public static boolean narrow(BlockView level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      if (state.isAir()) {
         return false;
      } else {
         VoxelShape shape = state.getCollisionShape(level, pos);
         if (shape.isEmpty()) {
            return false;
         } else {
            double wide = shape.getMax(Axis.field_11048) - shape.getMin(Axis.field_11048);
            double deep = shape.getMax(Axis.field_11051) - shape.getMin(Axis.field_11051);
            return Math.min(wide, deep) < (double)0.5F;
         }
      }
   }

   public static boolean uneven(BlockView level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      if (state.isAir()) {
         return false;
      } else {
         VoxelShape shape = state.getCollisionShape(level, pos);
         if (shape.isEmpty()) {
            return false;
         } else {
            double high = shape.getMax(Axis.field_11052);

            for(Box part : shape.getBoundingBoxes()) {
               if (part.maxY < high - 1.0E-6) {
                  return true;
               }
            }

            return false;
         }
      }
   }

   private static boolean hurts(BlockState state) {
      return state.isOf(Blocks.field_10343) || state.isOf(Blocks.field_28682) || state.isOf(Blocks.field_16999) || state.isOf(Blocks.field_27879) || state.isOf(Blocks.field_10036) || state.isOf(Blocks.field_22089) || state.isOf(Blocks.field_10027) || state.isOf(Blocks.field_10316) || state.isOf(Blocks.field_10422) || state.isOf(Blocks.field_28048);
   }

   public static boolean ранит(BlockView level, BlockPos cell) {
      BlockState state = level.getBlockState(cell);
      return !state.isAir() && (hurts(state) || burning(level, cell));
   }

   private static boolean burns(BlockState state) {
      return state.isOf(Blocks.field_10092) || state.isOf(Blocks.field_17350) || state.isOf(Blocks.field_23860) || state.isOf(Blocks.field_10029) || state.isOf(Blocks.field_21211);
   }
}
