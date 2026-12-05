package net.donila.friend.box;

import net.minecraft.block.BarrelBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.TrappedChestBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.ChestType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.function.Predicate;

public final class Box {
   private Box() {
   }

   public static Inventory at(World level, BlockPos where) {
      if (trapped(level, where)) {
         return null;
      } else {
         BlockState state = level.getBlockState(where);
         Block var4 = state.getBlock();
         if (var4 instanceof ChestBlock) {
            ChestBlock chest = (ChestBlock)var4;
            return ChestBlock.getInventory(chest, state, level, where, true);
         } else {
            BlockEntity var6 = level.getBlockEntity(where);
            Inventory var10000;
            if (var6 instanceof Inventory) {
               Inventory box = (Inventory)var6;
               var10000 = box;
            } else {
               var10000 = null;
            }

            return var10000;
         }
      }
   }

   public static boolean trapped(World level, BlockPos where) {
      return level.getBlockState(where).getBlock() instanceof TrappedChestBlock;
   }

   public static boolean visible(World level, Vec3d eyes, BlockPos where) {
      BlockHitResult hit = level.raycast(new RaycastContext(eyes, Vec3d.ofCenter(where), ShapeType.field_17558, FluidHandling.field_1348, ShapeContext.absent()));
      return hit.getType() == Type.field_1333 || hit.getBlockPos().equals(where);
   }

   public static int moveOne(Inventory from, Inventory into, Predicate<ItemStack> fits) {
      if (from != null && into != null) {
         for(int slot = 0; slot < from.size(); ++slot) {
            ItemStack stack = from.getStack(slot);
            if (!stack.isEmpty() && fits.test(stack)) {
               int was = stack.getCount();
               int left = fit(into, stack.copyWithCount(was));
               int went = was - left;
               if (went != 0) {
                  stack.decrement(went);
                  from.setStack(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
                  from.markDirty();
                  into.markDirty();
                  return went;
               }
            }
         }

         return 0;
      } else {
         return 0;
      }
   }

   public static void open(World level, BlockPos where) {
      lid(level, where, true);
   }

   public static void close(World level, BlockPos where) {
      lid(level, where, false);
   }

   private static void lid(World level, BlockPos where, boolean open) {
      BlockState state = level.getBlockState(where);
      if (state.getBlock() instanceof ChestBlock) {
         level.addSyncedBlockEvent(where, state.getBlock(), 1, open ? 1 : 0);
         Direction other = ChestBlock.getFacing(state);
         if (state.get(Properties.CHEST_TYPE) != ChestType.field_12569) {
            BlockPos half = where.method_10093(other);
            level.addSyncedBlockEvent(half, level.getBlockState(half).getBlock(), 1, open ? 1 : 0);
         }

         sound(level, where, open ? SoundEvents.field_14982 : SoundEvents.field_14823);
      } else {
         if (state.getBlock() instanceof BarrelBlock) {
            sound(level, where, open ? SoundEvents.field_17604 : SoundEvents.field_17603);
         }

      }
   }

   private static void sound(World level, BlockPos where, SoundEvent what) {
      level.playSound((PlayerEntity)null, (double)where.getX() + (double)0.5F, (double)where.getY() + (double)0.5F, (double)where.getZ() + (double)0.5F, what, SoundCategory.field_15245, 0.5F, level.getRandom().nextFloat() * 0.1F + 0.9F);
   }

   public static int count(Inventory box, Predicate<ItemStack> fits) {
      if (box == null) {
         return 0;
      } else {
         int total = 0;

         for(int slot = 0; slot < box.size(); ++slot) {
            ItemStack stack = box.getStack(slot);
            if (!stack.isEmpty() && fits.test(stack)) {
               total += stack.getCount();
            }
         }

         return total;
      }
   }

   public static boolean has(Inventory box, Predicate<ItemStack> fits) {
      if (box == null) {
         return false;
      } else {
         for(int slot = 0; slot < box.size(); ++slot) {
            ItemStack stack = box.getStack(slot);
            if (!stack.isEmpty() && fits.test(stack)) {
               return true;
            }
         }

         return false;
      }
   }

   public static int move(Inventory from, Inventory into, Predicate<ItemStack> fits, int howMany) {
      if (from != null && into != null && howMany > 0) {
         int moved = 0;

         for(int slot = 0; slot < from.size() && moved < howMany; ++slot) {
            ItemStack stack = from.getStack(slot);
            if (!stack.isEmpty() && fits.test(stack)) {
               int want = Math.min(stack.getCount(), howMany - moved);
               ItemStack part = stack.copyWithCount(want);
               int left = fit(into, part);
               int went = want - left;
               if (went == 0) {
                  break;
               }

               stack.decrement(went);
               if (stack.isEmpty()) {
                  from.setStack(slot, ItemStack.EMPTY);
               } else {
                  from.setStack(slot, stack);
               }

               moved += went;
            }
         }

         if (moved > 0) {
            from.markDirty();
            into.markDirty();
         }

         return moved;
      } else {
         return 0;
      }
   }

   private static int fit(Inventory into, ItemStack stack) {
      int left = stack.getCount();

      for(int slot = 0; slot < into.size() && left > 0; ++slot) {
         ItemStack there = into.getStack(slot);
         if (!there.isEmpty() && ItemStack.areItemsAndComponentsEqual(there, stack)) {
            int room = Math.min(there.getMaxCount(), into.getMaxCountPerStack()) - there.getCount();
            if (room > 0) {
               int put = Math.min(room, left);
               there.increment(put);
               into.setStack(slot, there);
               left -= put;
            }
         }
      }

      for(int slot = 0; slot < into.size() && left > 0; ++slot) {
         if (into.getStack(slot).isEmpty()) {
            ItemStack part = stack.copyWithCount(1);
            if (into.isValid(slot, part)) {
               int put = Math.min(Math.min(stack.getMaxCount(), into.getMaxCountPerStack()), left);
               into.setStack(slot, stack.copyWithCount(put));
               left -= put;
            }
         }
      }

      return left;
   }
}
