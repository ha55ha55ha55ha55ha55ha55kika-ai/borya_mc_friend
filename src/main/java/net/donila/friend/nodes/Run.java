package net.donila.friend.nodes;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import net.donila.friend.entity.BoryaEntity;

public final class Run {
   BoryaEntity who;
   ServerWorld level;
   BlockPos chest;
   PlayerEntity player;
   Entity lookAt;
   ItemStack gift;
   PlayerEntity giver;

   public Run() {
      this.gift = ItemStack.EMPTY;
   }

   void bind(BoryaEntity who) {
      this.who = who;
      World var3 = who.getWorld();
      ServerWorld var10001;
      if (var3 instanceof ServerWorld server) {
         var10001 = server;
      } else {
         var10001 = null;
      }

      this.level = var10001;
   }

   void forget() {
      this.chest = null;
      this.player = null;
      this.lookAt = null;
      this.gift = ItemStack.EMPTY;
      this.giver = null;
   }

   public BoryaEntity who() {
      return this.who;
   }

   public ServerWorld level() {
      return this.level;
   }

   public BlockPos chest() {
      return this.chest;
   }

   public PlayerEntity player() {
      return this.player;
   }

   public ItemStack gift() {
      return this.gift;
   }

   public PlayerEntity giver() {
      return this.giver;
   }

   public void gift(ItemStack what) {
      this.gift(what, (PlayerEntity)null);
   }

   public void gift(ItemStack what, PlayerEntity from) {
      this.gift = what == null ? ItemStack.EMPTY : what;
      this.giver = from;
   }
}
