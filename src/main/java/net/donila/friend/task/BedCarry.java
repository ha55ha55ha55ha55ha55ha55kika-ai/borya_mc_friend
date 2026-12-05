package net.donila.friend.task;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;

public final class BedCarry implements Task {
   static final int RANK = 15;
   static final int ИДТИ = 1800;
   static final int ПОПЫТОК = 3;
   static final double ДОШЁЛ = (double)1.0F;
   static final double ДАЛЕКО = (double)100.0F;
   private final BedShelter навес = new BedShelter();
   private final Set<BlockPos> плохие = new HashSet();
   private BedShelter.Место место;
   private int ставит = -1;
   private Vec3d взгляд;
   static final int ПРИЦЕЛ = 6;
   static final double ГЛЯДЯ = (double)15.0F;
   private boolean ищет;
   private boolean кончил;
   private int trip = -1;
   private int шёл;
   private int попыток;

   public String name() {
      return "нести кровать";
   }

   public int rank() {
      return 15;
   }

   public String doing() {
      return this.место == null ? "ищет навес" : "к " + this.место.голова().toShortString();
   }

   public boolean claims(BoryaEntity who) {
      return who.getWorld() instanceof ServerWorld && who.кровать().несёт();
   }

   public void begin(BoryaEntity who) {
      this.кончил = false;
      this.ищет = false;
      this.место = null;
      this.ставит = -1;
      this.trip = -1;
      this.шёл = 0;
      this.попыток = 0;
      this.плохие.clear();
      World var3 = who.getWorld();
      if (var3 instanceof ServerWorld мир) {
         who.безЛопаты(true);
         who.вплавь(true);
         BoryaBed к = who.кровать();
         if (к.несуВ() != null && к.несуСмотрит() != null) {
            BlockPos встать = BedShelter.годится(мир, к.несуВ(), к.несуСмотрит(), (double)who.getHeight());
            if (встать != null) {
               double даль = к.взялОтсюда() == null ? (double)0.0F : Math.sqrt(к.несуВ().getSquaredDistance(к.взялОтсюда()));
               this.идти(who, мир, new BedShelter.Место(к.несуВ(), к.несуСмотрит(), встать, false, даль));
               return;
            }
         }

         this.искать(who, мир);
      } else {
         this.кончил = true;
      }
   }

   private void искать(BoryaEntity who, ServerWorld мир) {
      BlockPos откуда = who.кровать().взялОтсюда();
      if (откуда == null) {
         откуда = who.getBlockPos();
      }

      if (who.getPos().distanceTo(Vec3d.ofCenter(откуда)) > (double)100.0F) {
         this.положитьРядом(who, мир, "унесло далеко от старого места");
      } else {
         this.место = null;
         this.ищет = true;
         this.навес.искать(who, откуда, this.плохие);
      }
   }

   private void идти(BoryaEntity who, ServerWorld мир, BedShelter.Место куда) {
      this.место = куда;
      this.шёл = 0;
      this.ставит = -1;
      who.кровать().несуВ(куда.голова(), куда.смотрит());
      if (!who.sendTo(куда.встать())) {
         this.неДошёл(who, мир, "ноги не взяли цель");
      } else {
         this.trip = who.trip();
         McFriend.LOGGER.info("Боря: несу кровать — {}", куда.словами());
      }
   }

   public void tick(BoryaEntity who) {
      if (!this.кончил) {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            if (!who.кровать().несёт()) {
               this.кончил = true;
               return;
            }

            if (this.ищет) {
               this.навес.tick(who);
               if (this.навес.место() != null) {
                  this.ищет = false;
                  this.идти(who, мир, this.навес.место());
               } else if (this.навес.нет()) {
                  this.ищет = false;
                  this.положитьРядом(who, мир, "навеса нет: " + this.навес.итог());
               }

               return;
            }

            if (this.место == null) {
               return;
            }

            if (this.ставит < 0 && !this.дошёл(who)) {
               if (!this.идёт(who)) {
                  this.неДошёл(who, мир, String.format(Locale.ROOT, "ноги встали в %.1f бл от места", who.getPos().distanceTo(Vec3d.ofBottomCenter(this.место.встать()))));
                  return;
               }

               if (++this.шёл > 1800) {
                  who.stop();
                  this.неДошёл(who, мир, "за 90 с не дошёл");
               }

               return;
            }

            if (this.идёт(who)) {
               who.stop();
            }

            Vec3d цель = BoryaBed.середина(this.место.голова(), this.место.смотрит());
            Gaze.глазами(who, цель);
            this.взгляд = who.eyes().точка();
            if (++this.ставит >= 6 && (Gaze.вбокДо(who, цель) <= (double)15.0F || this.ставит >= 30)) {
               this.поставить(who, мир);
            }

            return;
         }
      }

   }

   private boolean дошёл(BoryaEntity who) {
      Vec3d к = Vec3d.ofBottomCenter(this.место.встать());
      double dx = who.getX() - к.x;
      double dz = who.getZ() - к.z;
      return Math.sqrt(dx * dx + dz * dz) <= (double)1.0F && Math.abs(who.getY() - к.y) <= (double)1.0F;
   }

   private void поставить(BoryaEntity who, ServerWorld мир) {
      BedShelter.Место м = this.место;
      if (BedShelter.годится(мир, м.голова(), м.смотрит(), (double)who.getHeight()) != null && BoryaBed.никого(мир, who, м.голова(), м.ноги())) {
         double мимо = Gaze.вбокДо(who, BoryaBed.середина(м.голова(), м.смотрит()));
         who.кровать().мимоПоставил(мимо);
         McFriend.LOGGER.info(String.format(Locale.ROOT, "Боря: ставлю кровать — взгляд мимо места на %.0f° (поворачивался %d тиков)", мимо, this.ставит));
         Gaze.отпустить(who, this.взгляд);
         this.взгляд = null;
         who.swingHand(Hand.field_5810);
         BoryaBed.поставить(мир, who, who.кровать().несу(), м.голова(), м.смотрит());
         who.кровать().поставил(who, м.голова(), "под навес");
         if (who.getBoundingBox().intersects((new Box(м.голова())).union(new Box(м.ноги())))) {
            who.setPosition((double)м.голова().getX() + (double)0.5F, (double)м.голова().getY() + (double)0.5625F, (double)м.голова().getZ() + (double)0.5F);
         }

         this.кончил = true;
      } else {
         this.неДошёл(who, мир, "место заняли");
      }
   }

   private void неДошёл(BoryaEntity who, ServerWorld мир, String почему) {
      McFriend.LOGGER.info("Боря: с кроватью до {} не дошёл — {}", this.место == null ? "места" : this.место.голова().toShortString(), почему);
      if (this.место != null) {
         this.плохие.add(this.место.голова());
      }

      this.место = null;
      this.ставит = -1;
      this.trip = -1;
      Gaze.отпустить(who, this.взгляд);
      this.взгляд = null;
      if (++this.попыток >= 3) {
         this.положитьРядом(who, мир, почему);
      } else {
         this.искать(who, мир);
      }
   }

   private void положитьРядом(BoryaEntity who, ServerWorld мир, String почему) {
      who.кровать().положитьРядом(who, мир, почему);
      this.кончил = true;
   }

   public void end(BoryaEntity who) {
      if (this.идёт(who)) {
         who.stop();
      }

      this.навес.бросить();
      who.безЛопаты(false);
      who.вплавь(false);
      this.ищет = false;
      this.место = null;
      this.ставит = -1;
      this.trip = -1;
      Gaze.отпустить(who, this.взгляд);
      this.взгляд = null;
   }

   public boolean done(BoryaEntity who) {
      return this.кончил;
   }

   private boolean идёт(BoryaEntity who) {
      return this.trip >= 0 && who.trip() == this.trip;
   }
}
