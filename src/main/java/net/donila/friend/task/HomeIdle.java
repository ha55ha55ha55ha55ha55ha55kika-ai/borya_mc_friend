package net.donila.friend.task;

import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;

public final class HomeIdle implements Task {
   static final int RANK = 0;
   public static final double ВОКРУГ = (double)32.0F;
   private static final int СТОЯТЬ_ОТ = 100;
   private static final int СТОЯТЬ_ДО = 400;
   private int trip = -1;
   private long стоитДо;
   private long идтиНеРаньше;
   private int неВышло;
   private String делает = "";
   private final NothingToDo жизнь = new NothingToDo(true);
   private boolean живёт;
   private boolean сперваДомой;
   private Set<UUID> обходил;
   private long обходилВ;
   private static final double НОВЫЙ_ЗЛОЙ = (double)24.0F;
   private static final long ПЕРЕСЧЁТ_В_КРУГЕ = 40L;
   private static final double ДОШЁЛ = (double)6.0F;

   public HomeIdle() {
      this.жизнь.хозяин(this);
      this.обходил = Set.of();
   }

   boolean живёт() {
      return this.живёт;
   }

   private void броситьЖизнь(BoryaEntity who) {
      if (this.живёт) {
         this.живёт = false;
         this.жизнь.end(who);
      }

   }

   private static Set<UUID> знаетЗлых(BoryaEntity who) {
      Set<UUID> кто = new HashSet();

      for(MobEntity м : who.враги().злые()) {
         if (м.isAlive() && !м.isRemoved() && (double)м.distanceTo(who) <= (double)24.0F && who.враги().знает(м)) {
            кто.add(м.getUuid());
         }
      }

      return кто;
   }

   private boolean обойтиЗаново(BoryaEntity who, long сейчас) {
      boolean вКруге = false;

      for(MobEntity м : who.враги().злые()) {
         if (м.isAlive() && !м.isRemoved() && !((double)м.distanceTo(who) > (double)24.0F) && who.враги().знает(м)) {
            if (!this.обходил.contains(м.getUuid())) {
               return true;
            }

            вКруге |= (double)м.distanceTo(who) < (double)16.0F;
         }
      }

      return вКруге && сейчас - this.обходилВ >= 40L;
   }

   public String name() {
      return "дома";
   }

   public int rank() {
      return 0;
   }

   public String doing() {
      return this.живёт ? this.жизнь.doing() : this.делает;
   }

   public boolean claims(BoryaEntity who) {
      return who.уДома() && who.дом().дом() != null && !who.isSleeping() && !who.вОбмороке();
   }

   public void begin(BoryaEntity who) {
      this.trip = -1;
      this.стоитДо = 0L;
      this.делает = "";
      this.сперваДомой = true;
      this.неВышло = 0;
      this.живёт = false;
      who.домДошёл(false);
      McFriend.LOGGER.info("Боря: дома — тебя рядом нет, я у дома");
   }

   public void tick(BoryaEntity who) {
      HomeMemory.Дом дом = who.дом().дом();
      if (дом != null) {
         World var4 = who.getWorld();
         if (var4 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var4;
            boolean идёт = this.trip >= 0 && who.trip() == this.trip;
            int способ = WalkerEntity.СПОСОБ_ЗЛЫЕ;
            if (способ >= 1 && who.ищетДорогу()) {
               this.обходилВ = мир.getTime();
            }

            if (способ <= 2 && идёт && who.age % 10 == 0 && who.вПутиДомой() && (способ < 1 || !who.ищетДорогу()) && this.обойтиЗаново(who, мир.getTime())) {
               this.trip = -1;
               this.идтиНеРаньше = 0L;
               идёт = false;
            }

            double отДома = Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z());
            if (отДома <= (double)6.0F || отДома <= (double)32.0F && this.неВышло > 1) {
               this.сперваДомой = false;
               who.домДошёл(true);
            }

            if (!(отДома > (double)32.0F) && !this.сперваДомой) {
               this.неВышло = 0;
               if (идёт && !this.живёт) {
                  return;
               }

               if (!this.живёт) {
                  this.живёт = true;
                  this.trip = -1;
                  who.hurry(false);
                  who.вплавь(false);
                  this.жизнь.begin(who);
               }

               this.жизнь.tick(who);
               return;
            }

            this.броситьЖизнь(who);
            if (мир.getTime() % 20L == 0L && (this.неВышло > 1 || who.шахта().нельзяЗаТобой() && who.шахта().онГлубоко()) && Teleport.выбраться(who, дом)) {
               this.trip = -1;
               this.неВышло = 0;
               this.идтиНеРаньше = 0L;
               return;
            }

            if (!идёт && мир.getTime() >= this.идтиНеРаньше) {
               BlockPos куда = BlockPos.ofFloored(дом.x(), (double)дом.низ(), дом.z());
               if (this.trip >= 0) {
                  ++this.неВышло;
               }

               who.hurry(true);
               who.вплавь(!Tiredness.устал(who));
               this.обходил = знаетЗлых(who);
               this.обходилВ = мир.getTime();
               this.trip = who.sendTo(куда) ? who.trip() : -1;
               if (this.trip < 0) {
                  ++this.неВышло;
               }

               this.идтиНеРаньше = мир.getTime() + (long)(this.неВышло > 1 ? 200 : 40);
               this.делает = this.неВышло > 1 ? "не может дойти домой" : "идёт домой";
            }

            return;
         }
      }

   }

   public void end(BoryaEntity who) {
      this.броситьЖизнь(who);
      if (this.trip >= 0 && who.trip() == this.trip) {
         who.stop();
      }

      who.hurry(false);
      who.вплавь(false);
      this.trip = -1;
   }

   public boolean done(BoryaEntity who) {
      return !this.claims(who);
   }
}
