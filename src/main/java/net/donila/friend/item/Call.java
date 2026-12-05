package net.donila.friend.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import net.donila.friend.entity.WalkerEntity;

public class Call extends Item {
   private static final double SEARCH = (double)1024.0F;
   private static final double ASIDE = (double)1.0F;

   public Call(Item.Settings properties) {
      super(properties);
   }

   public TypedActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
      ItemStack held = player.getStackInHand(hand);
      if (level.isClient) {
         return TypedActionResult.success(held);
      } else {
         List<WalkerEntity> walkers = level.getNonSpectatingEntities(WalkerEntity.class, player.getBoundingBox().expand((double)1024.0F));
         if (walkers.isEmpty()) {
            say(player, "Ходока поблизости нет — может, кусок мира не загружен");
            return TypedActionResult.fail(held);
         } else {
            Objects.requireNonNull(player);
            walkers.sort(Comparator.comparingDouble(player::squaredDistanceTo));
            WalkerEntity walker = (WalkerEntity)walkers.get(0);
            int away = (int)Math.round(Math.sqrt(player.squaredDistanceTo(walker)));
            if (player.isSneaking()) {
               this.bring(level, player, walker, away);
            } else {
               this.go(level, player, walker, away);
            }

            return TypedActionResult.success(held);
         }
      }
   }

   private void go(World level, PlayerEntity player, WalkerEntity walker, int away) {
      if (player instanceof ServerPlayerEntity server) {
         if (level instanceof ServerWorld world) {
            double x = walker.getX() + (double)1.0F;
            double z = walker.getZ();
            server.teleport(world, x, walker.getY(), z, server.getYaw(), server.getPitch());
            this.puff(level, walker.getBlockPos());
            this.puff(level, BlockPos.ofFloored(x, walker.getY(), z));
            say(player, "Ты у Ходока (было " + away + " бл)");
            return;
         }
      }

   }

   private void bring(World level, PlayerEntity player, WalkerEntity walker, int away) {
      BlockPos where = player.getBlockPos();
      walker.stop();
      walker.requestTeleport((double)where.getX() + (double)0.5F, (double)where.getY(), (double)where.getZ() + (double)0.5F);
      this.puff(level, where);
      say(player, "Ходок здесь (был в " + away + " бл), приказ снят");
   }

   private void puff(World level, BlockPos where) {
      level.playSound((PlayerEntity)null, where, SoundEvents.field_14879, SoundCategory.field_15248, 0.6F, 1.4F);
   }

   private static void say(PlayerEntity player, String text) {
      player.sendMessage(Text.literal("[зов] " + text), true);
   }
}
