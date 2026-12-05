package net.donila.friend.move;

import net.minecraft.block.BlockState;
import net.minecraft.block.FluidBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;

import net.donila.friend.item.Чары;

public final class Breaking {
   private static final double WITH_TOOL = (double)30.0F;
   private static final double WITHOUT_TOOL = (double)100.0F;

   private Breaking() {
   }

   public static double ticks(BlockView level, BlockPos pos, BlockState state, ItemStack tool) {
      return ticks(level, pos, state, tool, (double)0.0F, (double)1.0F, true);
   }

   public static double ticks(BlockView level, BlockPos pos, BlockState state, LivingEntity holder) {
      return ticks(level, pos, state, holder.getMainHandStack(), mining(holder), haste(holder), holder.isOnGround());
   }

   public static double ticksКакНаЗемле(BlockView level, BlockPos pos, BlockState state, LivingEntity holder) {
      return ticks(level, pos, state, holder.getMainHandStack(), mining(holder), haste(holder), true);
   }

   public static double mining(LivingEntity holder) {
      return value(holder, EntityAttributes.field_51581, (double)0.0F);
   }

   public static double haste(LivingEntity holder) {
      return value(holder, EntityAttributes.field_49076, (double)1.0F);
   }

   private static double value(LivingEntity holder, RegistryEntry<EntityAttribute> what, double fallback) {
      EntityAttributeInstance instance = holder.getAttributeInstance(what);
      return instance == null ? fallback : instance.getValue();
   }

   public static double ticks(BlockView level, BlockPos pos, BlockState state, ItemStack tool, double efficiency, double haste, boolean onGround) {
      if (state.isAir()) {
         return (double)0.0F;
      } else if (state.getBlock() instanceof FluidBlock) {
         return (double)1000000.0F;
      } else {
         double hardness = (double)state.getHardness(level, pos);
         if (hardness < (double)0.0F) {
            return (double)1000000.0F;
         } else if (hardness == (double)0.0F) {
            return (double)0.0F;
         } else {
            double per = perHardness(state, tool, efficiency, haste, onGround);
            return per >= (double)1000000.0F ? (double)1000000.0F : hardness * per;
         }
      }
   }

   public static double perHardness(BlockState state, ItemStack tool, double efficiency, double haste, boolean onGround) {
      double speed = tool.isEmpty() ? (double)1.0F : (double)tool.getMiningSpeedMultiplier(state);
      if (speed > (double)1.0F) {
         speed += Чары.эффективность(tool);
      }

      speed *= haste;
      if (!onGround) {
         speed /= (double)5.0F;
      }

      return speed <= (double)0.0F ? (double)1000000.0F : divisor(state, tool) / speed;
   }

   private static double divisor(BlockState state, ItemStack tool) {
      if (!state.isToolRequired()) {
         return (double)30.0F;
      } else {
         return !tool.isEmpty() && tool.isSuitableFor(state) ? (double)30.0F : (double)100.0F;
      }
   }

   public static boolean сДобычей(BlockState state, ItemStack tool) {
      return !state.isToolRequired() || !tool.isEmpty() && tool.isSuitableFor(state);
   }

   public static boolean лучшеДляДобычи(boolean сДобычейНовой, double ценаНовой, boolean сДобычейВыбранной, double цена) {
      return сДобычейНовой != сДобычейВыбранной ? сДобычейНовой : ценаНовой < цена;
   }

   public static boolean breakable(BlockView level, BlockPos pos, BlockState state) {
      return !state.isAir() && !(state.getBlock() instanceof FluidBlock) && (double)state.getHardness(level, pos) >= (double)0.0F;
   }
}
