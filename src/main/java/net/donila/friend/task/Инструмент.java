package net.donila.friend.task;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Locale;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Remark;

public final class Инструмент implements Task {
   static final int RANK = 11;
   private static final float ВЫПАДЕТ = 0.085F;
   private Шаг шаг;
   private PlayerEntity ты;
   private Vec3d рука;
   private ItemStack былоВЛевой;
   private boolean держит;
   private int взялВ;
   private int смотритС;
   private boolean кинул;
   private boolean кончил;
   private Инструменты.Выбор выбор;

   public Инструмент() {
      this.шаг = Инструмент.Шаг.СМОТРИТ;
      this.былоВЛевой = ItemStack.EMPTY;
   }

   public String name() {
      return "инструмент";
   }

   public int rank() {
      return 11;
   }

   public String doing() {
      if (this.шаг == Инструмент.Шаг.СМОТРИТ) {
         return "смотрит, что дали";
      } else {
         return this.выбор != null && this.выбор.держи() ? (this.кинул ? "отдал" : "говорит и отдаёт") : "говорит про инструмент";
      }
   }

   public boolean claims(BoryaEntity who) {
      Инструменты м = who.снаряжение().инструменты();
      return м.ждётРуку(who) && (м.свободен(who) || who.tasks().current() instanceof Инструмент) && !who.bubble().говорит();
   }

   public void begin(BoryaEntity who) {
      Инструменты м = who.снаряжение().инструменты();
      this.шаг = Инструмент.Шаг.СМОТРИТ;
      this.кончил = false;
      this.кинул = false;
      this.выбор = null;
      this.ты = null;
      this.рука = null;
      this.держит = false;
      this.былоВЛевой = ItemStack.EMPTY;
      Инструменты.Выбор пока = м.выбрать(who, Инструменты.Режим.РУКА);
      if (пока != null && пока.вид() != null && !пока.вРуке().isEmpty()) {
         who.stop();
         this.ты = пока.от();
         this.взялВ = who.age;
         this.смотритС = -1;
         this.былоВЛевой = who.getOffHandStack();
         this.вРуку(who, пока.вРуке());
         who.показывать(true);
         this.рука = гдеРука(who);
         who.eyes().смотреть(this.рука, false);
      } else {
         м.безРуки(who, Инструменты.Режим.БЕЗ_РУКИ);
         this.кончил = true;
      }
   }

   private void вРуку(BoryaEntity who, ItemStack что) {
      who.equipStack(EquipmentSlot.field_6171, что.copyWithCount(1));
      who.setEquipmentDropChance(EquipmentSlot.field_6171, 0.0F);
      this.держит = true;
   }

   private static Vec3d гдеРука(BoryaEntity who) {
      float угол = who.bodyYaw * ((float)Math.PI / 180F);
      double вперёд = 0.55;
      double влево = 0.3;
      return new Vec3d(who.getX() - (double)MathHelper.sin(угол) * вперёд + (double)MathHelper.cos(угол) * влево, who.getY() + (double)who.getHeight() * 0.58, who.getZ() + (double)MathHelper.cos(угол) * вперёд + (double)MathHelper.sin(угол) * влево);
   }

   public void tick(BoryaEntity who) {
      if (this.шаг != Инструмент.Шаг.ГОВОРИТ) {
         if (this.смотритС < 0) {
            if (!who.eyes().наЦели() && who.age - this.взялВ < 12) {
               return;
            }

            this.смотритС = who.age;
         }

         if (who.age - this.смотритС >= 10) {
            this.сказать(who);
         }

      } else {
         if (this.выбор.держи() && !this.кинул && (who.bubble().чья() == this && кусокСДержи(who) || !who.bubble().моя(this))) {
            this.кинуть(who);
         }

         if (this.ты != null && (!this.выбор.смотретьНаВещь() || this.кинул)) {
            Gaze.глазами(who, (Entity)this.ты);
         }

      }
   }

   private static boolean кусокСДержи(BoryaEntity who) {
      String текст = who.bubble().текст();
      return текст != null && текст.toLowerCase(Locale.ROOT).contains("держи");
   }

   private void сказать(BoryaEntity who) {
      Инструменты м = who.снаряжение().инструменты();
      this.выбор = м.выбрать(who, Инструменты.Режим.РУКА);
      if (this.выбор == null) {
         this.кончил = true;
      } else {
         м.принять(who, this.выбор, Инструменты.Режим.РУКА);
         if (this.выбор.вид() == null) {
            this.кинуть(who);
            this.кончил = true;
         } else {
            if (!this.выбор.вРуке().isEmpty() && !ItemStack.areItemsAndComponentsEqual(who.getOffHandStack(), this.выбор.вРуке())) {
               this.вРуку(who, this.выбор.вРуке());
            }

            who.показывать(true);
            if (this.выбор.смотретьНаВещь()) {
               who.смотретьПокаГоворит(this.рука, this);
            } else if (this.ты != null) {
               who.eyes().смотреть(this.ты);
            }

            if (!Remark.сказать(who, this.выбор.вид(), this, this.выбор.метки())) {
               this.кинуть(who);
               this.кончил = true;
            } else {
               this.шаг = Инструмент.Шаг.ГОВОРИТ;
            }
         }
      }
   }

   private void кинуть(BoryaEntity who) {
      this.кинул = true;
      this.убратьИзРуки(who);
      if (this.выбор != null && !this.выбор.обратно().isEmpty()) {
         who.swingHand(Hand.field_5810);
         who.снаряжение().инструменты().кинуть(who, this.выбор);
      }

   }

   private void убратьИзРуки(BoryaEntity who) {
      if (this.держит) {
         this.держит = false;
         who.показывать(false);
         who.equipStack(EquipmentSlot.field_6171, this.былоВЛевой);
         who.setEquipmentDropChance(EquipmentSlot.field_6171, 0.085F);
         this.былоВЛевой = ItemStack.EMPTY;
      }
   }

   public boolean done(BoryaEntity who) {
      return this.кончил || this.шаг == Инструмент.Шаг.ГОВОРИТ && !who.bubble().моя(this);
   }

   public void end(BoryaEntity who) {
      if (!this.кинул && this.выбор != null) {
         this.кинуть(who);
      }

      this.убратьИзРуки(who);
      Gaze.отпустить(who, this.рука);
      Gaze.отпустить(who, this.ты);
      this.ты = null;
      this.рука = null;
      this.выбор = null;
   }

   private static enum Шаг {
      СМОТРИТ,
      ГОВОРИТ;

      // $FF: synthetic method
      private static Шаг[] $values() {
         return new Шаг[]{СМОТРИТ, ГОВОРИТ};
      }
   }
}
