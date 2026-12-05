package net.donila.friend.drop;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

public final class Drops {
   public static final Predicate<ItemEntity> ЛЮБОЕ = (dropped) -> true;
   public static final Predicate<ItemEntity> ОТЛЕЖАВШЕЕСЯ = (dropped) -> !dropped.cannotPickup();

   private Drops() {
   }

   public static List<Taken> gather(LivingEntity who, Box where, UnaryOperator<ItemStack> into, Predicate<ItemEntity> wanted) {
      List<Taken> took = new ArrayList();

      for(ItemEntity dropped : who.getWorld().getNonSpectatingEntities(ItemEntity.class, where)) {
         if (dropped.isAlive() && wanted.test(dropped)) {
            ItemStack lying = dropped.getStack();
            int had = lying.getCount();
            ItemStack left = (ItemStack)into.apply(lying);
            int taken = had - left.getCount();
            if (taken > 0) {
               who.sendPickup(dropped, taken);
               if (left.isEmpty()) {
                  dropped.discard();
               } else {
                  dropped.setStack(left);
               }

               pop(who);
               Taken var10001 = new Taken;
               ItemStack var10003 = lying.copyWithCount(taken);
               Entity var12 = dropped.getOwner();
               PlayerEntity var10004;
               if (var12 instanceof PlayerEntity) {
                  PlayerEntity thrower = (PlayerEntity)var12;
                  var10004 = thrower;
               } else {
                  var10004 = null;
               }

               var10001.<init>(var10003, var10004, dropped.getItemAge());
               took.add(var10001);
            }
         }
      }

      return took;
   }

   private static void pop(LivingEntity who) {
      float pitch = ((who.getRandom().nextFloat() - who.getRandom().nextFloat()) * 0.7F + 1.0F) * 2.0F;
      who.getWorld().playSound((PlayerEntity)null, who.getX(), who.getY(), who.getZ(), SoundEvents.field_15197, SoundCategory.field_15254, 0.2F, pitch);
   }

   public static Predicate<ItemEntity> notFrom(Entity who) {
      return (dropped) -> dropped.getOwner() != who;
   }

   public static record Taken(ItemStack what, PlayerEntity from, int возраст) {
   }
}
