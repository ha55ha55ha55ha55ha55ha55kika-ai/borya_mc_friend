package net.donila.friend.place;

import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;

public final class Watch {
   private static final List<Pending> waiting = new ArrayList();

   private Watch() {
   }

   public static void register() {
      UseBlockCallback.EVENT.register((UseBlockCallback)(player, level, hand, hit) -> {
         if (!level.isClient && level instanceof ServerWorld server) {
            ItemStack held = player.getStackInHand(hand);
            Item patt0$temp = held.getItem();
            if (patt0$temp instanceof BlockItem item) {
               if (item.getBlock() instanceof BlockEntityProvider) {
                  watch(server, hit.getBlockPos(), player);
                  watch(server, hit.getBlockPos().method_10093(hit.getSide()), player);
                  return ActionResult.field_5811;
               }
            }

            return ActionResult.field_5811;
         } else {
            return ActionResult.field_5811;
         }
      });
      ServerTickEvents.END_SERVER_TICK.register((ServerTickEvents.EndTick)(server) -> look());
   }

   private static void watch(ServerWorld level, BlockPos where, PlayerEntity who) {
      if (box(level, where) == null) {
         waiting.add(new Pending(level, where.toImmutable(), who));
      }
   }

   private static void look() {
      if (!waiting.isEmpty()) {
         for(Pending one : waiting) {
            if (box(one.level(), one.where()) != null) {
               Book.of(one.level()).own(one.where(), Book.Whose.OWN);
               McFriend.LOGGER.info("Места: {} поставил ящик в {} — теперь он хозяйский", one.who().getName().getString(), one.where().toShortString());
            }
         }

         waiting.clear();
      }
   }

   private static Inventory box(ServerWorld level, BlockPos where) {
      BlockEntity var3 = level.getBlockEntity(where);
      Inventory var10000;
      if (var3 instanceof Inventory container) {
         var10000 = container;
      } else {
         var10000 = null;
      }

      return var10000;
   }

   private static record Pending(ServerWorld level, BlockPos where, PlayerEntity who) {
   }
}
