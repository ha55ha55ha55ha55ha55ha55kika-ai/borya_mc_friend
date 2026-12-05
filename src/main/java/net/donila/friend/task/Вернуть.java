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

public final class Вернуть implements Task {
   static final int RANK = 11;
   static final int ЖДЁТ = 60;
   private Шаг шаг;
   private PlayerEntity ты;
   private Vec3d рука;
   private ItemStack былоВЛевой;
   private int взялВ;
   private int смотритС;
   private boolean кинул;
   private boolean кончил;

   public Вернуть() {
      this.шаг = Вернуть.Шаг.СМОТРИТ;
      this.былоВЛевой = ItemStack.EMPTY;
   }

   static boolean можно(BoryaEntity who) {
      return Получил.можно(who) || who.tasks().current() instanceof Вернуть;
   }

   public String name() {
      return "отдаёт обратно";
   }

   public int rank() {
      return 11;
   }

   public String doing() {
      return this.шаг == Вернуть.Шаг.СМОТРИТ ? "смотрит, что дали" : (this.кинул ? "отдал" : "говорит, что не умеет");
   }

   public boolean claims(BoryaEntity who) {
      Снаряжение.Обратно о = who.снаряжение().обратно();
      if (о == null) {
         return false;
      } else if (who.getWorld().getTime() - о.когда() > 60L) {
         who.снаряжение().вернутьПоСтарому(who);
         return false;
      } else {
         return можно(who) && !who.bubble().говорит();
      }
   }

   public void begin(BoryaEntity who) {
      Снаряжение.Обратно о = who.снаряжение().обратно();
      this.шаг = Вернуть.Шаг.СМОТРИТ;
      this.кончил = о == null;
      this.кинул = false;
      this.ты = null;
      this.рука = null;
      this.былоВЛевой = ItemStack.EMPTY;
      if (о != null) {
         who.stop();
         this.ты = о.от();
         this.взялВ = who.age;
         this.смотритС = -1;
         this.былоВЛевой = who.getOffHandStack();
         who.equipStack(EquipmentSlot.field_6171, о.что().copyWithCount(1));
         who.setEquipmentDropChance(EquipmentSlot.field_6171, 0.0F);
         who.показывать(true);
         this.рука = гдеРука(who);
         who.eyes().смотреть(this.рука, false);
      }
   }

   private static Vec3d гдеРука(BoryaEntity who) {
      float угол = who.bodyYaw * ((float)Math.PI / 180F);
      double вперёд = 0.55;
      double влево = 0.3;
      return new Vec3d(who.getX() - (double)MathHelper.sin(угол) * вперёд + (double)MathHelper.cos(угол) * влево, who.getY() + (double)who.getHeight() * 0.58, who.getZ() + (double)MathHelper.cos(угол) * вперёд + (double)MathHelper.sin(угол) * влево);
   }

   public void tick(BoryaEntity who) {
      if (this.шаг != Вернуть.Шаг.ГОВОРИТ) {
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
         if (!this.кинул && (who.bubble().чья() == this && кусокСДержи(who) || !who.bubble().моя(this))) {
            this.кинуть(who);
         }

         if (this.кинул && this.ты != null) {
            Gaze.глазами(who, (Entity)this.ты);
         }

      }
   }

   private static boolean кусокСДержи(BoryaEntity who) {
      String текст = who.bubble().текст();
      return текст != null && текст.toLowerCase(Locale.ROOT).contains("держи");
   }

   private void сказать(BoryaEntity who) {
      Снаряжение.Обратно о = who.снаряжение().обратно();
      if (о == null) {
         this.кончил = true;
      } else {
         who.смотретьПокаГоворит(this.рука, this);
         if (!Remark.сказать(who, Снаряжение.неУмею(о.что()), this, о.метки())) {
            this.кинуть(who);
            this.кончил = true;
         } else {
            this.шаг = Вернуть.Шаг.ГОВОРИТ;
         }
      }
   }

   private void кинуть(BoryaEntity who) {
      this.кинул = true;
      this.убратьИзРуки(who);
      who.swingHand(Hand.field_5810);
      who.снаряжение().вернутьСейчас(who);
   }

   private void убратьИзРуки(BoryaEntity who) {
      who.показывать(false);
      who.equipStack(EquipmentSlot.field_6171, this.былоВЛевой);
      who.setEquipmentDropChance(EquipmentSlot.field_6171, 0.085F);
      this.былоВЛевой = ItemStack.EMPTY;
   }

   public boolean done(BoryaEntity who) {
      return this.кончил || this.шаг == Вернуть.Шаг.ГОВОРИТ && this.кинул && !who.bubble().моя(this);
   }

   public void end(BoryaEntity who) {
      if (!this.кинул && who.снаряжение().обратно() != null) {
         this.кинуть(who);
      }

      Gaze.отпустить(who, this.рука);
      Gaze.отпустить(who, this.ты);
      this.ты = null;
      this.рука = null;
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
