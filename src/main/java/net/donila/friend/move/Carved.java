package net.donila.friend.move;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;

import java.util.Set;

public final class Carved implements BlockView {
   private final BlockView under;
   private final Set<BlockPos> gone;
   private final Set<BlockPos> laid;
   private final BlockState brick;
   private final Set<BlockPos> drained;

   public Carved(BlockView under, Set<BlockPos> gone) {
      this(under, gone, Set.of(), (BlockState)null);
   }

   Carved(BlockView under, Set<BlockPos> gone, Set<BlockPos> laid, BlockState brick) {
      this(under, gone, laid, brick, Set.of());
   }

   Carved(BlockView under, Set<BlockPos> gone, Set<BlockPos> laid, BlockState brick, Set<BlockPos> drained) {
      this.under = under;
      this.gone = gone;
      this.laid = laid;
      this.brick = brick;
      this.drained = drained;
   }

   public BlockState getBlockState(BlockPos pos) {
      if (!this.laid.isEmpty() && this.laid.contains(pos)) {
         return this.brick;
      } else if (!this.drained.isEmpty() && this.drained.contains(pos)) {
         return Blocks.field_10124.getDefaultState();
      } else if (this.gone.contains(pos)) {
         return this.soaked(pos) ? Blocks.field_10382.getDefaultState() : Blocks.field_10124.getDefaultState();
      } else {
         return this.under.getBlockState(pos);
      }
   }

   private boolean soaked(BlockPos pos) {
      return this.under.getFluidState(pos).isIn(FluidTags.field_15517);
   }

   public FluidState getFluidState(BlockPos pos) {
      if (!this.laid.isEmpty() && this.laid.contains(pos)) {
         return this.brick.getFluidState();
      } else if (!this.drained.isEmpty() && this.drained.contains(pos)) {
         return Fluids.field_15906.getDefaultState();
      } else if (this.gone.contains(pos)) {
         return this.soaked(pos) ? Fluids.WATER.getStill(false) : Fluids.field_15906.getDefaultState();
      } else {
         return this.under.getFluidState(pos);
      }
   }

   public BlockEntity getBlockEntity(BlockPos pos) {
      if (!this.laid.isEmpty() && this.laid.contains(pos)) {
         return null;
      } else {
         return this.gone.contains(pos) ? null : this.under.getBlockEntity(pos);
      }
   }

   public int getHeight() {
      return this.under.getHeight();
   }

   public int getBottomY() {
      return this.under.getBottomY();
   }
}
