package net.donila.friend.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import net.donila.friend.debug.ChiselTest;
import net.donila.friend.debug.Slice;

public class Chisel extends Item {
   public Chisel(Item.Settings properties) {
      super(properties);
   }

   public TypedActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
      ItemStack held = player.getStackInHand(hand);
      if (!level.isClient) {
         ChiselTest.toggle(player);
      }

      return TypedActionResult.success(held);
   }

   public ActionResult useOnBlock(ItemUsageContext context) {
      PlayerEntity player = context.getPlayer();
      if (!context.getWorld().isClient && player != null) {
         if (player.isSneaking()) {
            Slice.dump(player, context.getBlockPos());
         } else {
            ChiselTest.toggle(player);
         }

         return ActionResult.field_5812;
      } else {
         return ActionResult.field_5812;
      }
   }
}
