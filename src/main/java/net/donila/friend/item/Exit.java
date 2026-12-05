package net.donila.friend.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Surface;

public class Exit extends Item {
   private static final double SEARCH = (double)256.0F;

   public Exit(Item.Settings properties) {
      super(properties);
   }

   public TypedActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
      ItemStack held = player.getStackInHand(hand);
      if (level.isClient) {
         return TypedActionResult.success(held);
      } else {
         List<WalkerEntity> walkers = level.getNonSpectatingEntities(WalkerEntity.class, player.getBoundingBox().expand((double)256.0F));
         if (walkers.isEmpty()) {
            say(player, "Ходока рядом нет");
            return TypedActionResult.fail(held);
         } else {
            Objects.requireNonNull(player);
            walkers.sort(Comparator.comparingDouble(player::squaredDistanceTo));
            WalkerEntity walker = (WalkerEntity)walkers.get(0);
            BlockPos where = walker.getBlockPos();
            if (Surface.outside((ServerWorld)level, where)) {
               say(player, "Он и так под открытым небом");
               return TypedActionResult.fail(held);
            } else {
               Surface.Exit exit = Surface.near((ServerWorld)level, where);
               if (exit != null) {
                  go(walker, player, where, exit);
                  return TypedActionResult.success(held);
               } else {
                  say(player, "Рядом выхода нет — ищу сушу по карте мира…");
                  Surface.farLater((ServerWorld)level, where).thenAcceptAsync((far) -> {
                     if (walker.isAlive() && !player.isRemoved()) {
                        if (far == null) {
                           say(player, "Выхода наверх не нашёл даже по карте мира — вокруг вода");
                        } else {
                           go(walker, player, where, far);
                        }
                     }
                  }, ((ServerWorld)level).getServer());
                  return TypedActionResult.success(held);
               }
            }
         }
      }
   }

   private static void go(WalkerEntity walker, PlayerEntity player, BlockPos where, Surface.Exit exit) {
      BlockPos top = exit.feet();
      walker.sendTo(top, player);
      String var10001 = top.toShortString();
      say(player, "Наверх, до " + var10001 + " (" + (top.getY() - where.getY()) + " блоков вверх, " + exit.how() + ")");
   }

   private static void say(PlayerEntity player, String text) {
      player.sendMessage(Text.literal("[выход] " + text), true);
   }
}
