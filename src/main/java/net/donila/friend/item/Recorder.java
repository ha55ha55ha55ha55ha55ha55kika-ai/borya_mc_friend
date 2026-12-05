package net.donila.friend.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import net.donila.friend.McFriend;
import net.donila.friend.debug.TraceMode;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public class Recorder extends Item {
   private static boolean writing;

   public Recorder(Item.Settings properties) {
      super(properties);
   }

   public TypedActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
      ItemStack held = player.getStackInHand(hand);
      if (!level.isClient) {
         toggle(player);
      }

      return TypedActionResult.success(held);
   }

   public ActionResult useOnBlock(ItemUsageContext context) {
      PlayerEntity player = context.getPlayer();
      if (!context.getWorld().isClient && player != null) {
         toggle(player);
      }

      return ActionResult.field_5812;
   }

   private static void toggle(PlayerEntity player) {
      writing = !writing;
      String line = writing ? "самописец: пишу каждый тик — иди и прыгай" : "самописец: остановлен, итог в логе";
      McFriend.LOGGER.info(line);
      player.sendMessage(Text.literal(line), true);
      if (player instanceof ServerPlayerEntity server) {
         ServerPlayNetworking.send(server, new TraceMode(writing));
      }

   }
}
