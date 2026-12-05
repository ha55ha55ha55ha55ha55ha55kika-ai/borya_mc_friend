package net.donila.friend.task;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Remark;

public final class ДержитЦенное implements Task {
   static final int RANK = 11;
   private static final float ВЫПАДЕТ = 0.085F;
   private Шаг шаг;
   private Ценности.Подарок подарок;
   private PlayerEntity ты;
   private Vec3d рука;
   private ItemStack былоВЛевой;
   private boolean держит;
   private int взялВ;
   private int смотритС;
   private boolean кончил;

   public ДержитЦенное() {
      this.шаг = ДержитЦенное.Шаг.СМОТРИТ;
      this.былоВЛевой = ItemStack.EMPTY;
   }

   public String name() {
      return "ценное";
   }

   public int rank() {
      return 11;
   }

   public String doing() {
      return this.шаг == ДержитЦенное.Шаг.СМОТРИТ ? "смотрит, что дали" : "говорит про ценное";
   }

   public boolean claims(BoryaEntity who) {
      if (who.tasks().current() instanceof ДержитЦенное) {
         return true;
      } else {
         return (Цветы.свободен(who) || Follow.самСтоит(who)) && !who.bubble().говорит() && who.ценности().первый(who) != null;
      }
   }

   public void begin(BoryaEntity who) {
      this.шаг = ДержитЦенное.Шаг.СМОТРИТ;
      this.кончил = false;
      this.держит = false;
      this.былоВЛевой = ItemStack.EMPTY;
      this.подарок = who.ценности().первый(who);
      if (this.подарок == null) {
         this.кончил = true;
      } else {
         who.stop();
         this.ты = this.подарок.от();
         this.взялВ = who.age;
         this.смотритС = -1;
         this.былоВЛевой = who.getOffHandStack();
         who.equipStack(EquipmentSlot.field_6171, this.подарок.вещь().copyWithCount(1));
         who.setEquipmentDropChance(EquipmentSlot.field_6171, 0.0F);
         this.держит = true;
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
      if (!this.кончил) {
         if (this.шаг == ДержитЦенное.Шаг.ГОВОРИТ) {
            if (this.ты != null) {
               Gaze.глазами(who, (Entity)this.ты);
            }

         } else {
            if (this.смотритС < 0) {
               if (!who.eyes().наЦели() && who.age - this.взялВ < 12) {
                  return;
               }

               this.смотритС = who.age;
            }

            if (who.age - this.смотритС >= 10) {
               if (this.ты != null) {
                  who.eyes().смотреть(this.ты);
               }

               Ценности ц = who.ценности();
               if (!Remark.сказать(who, Ценности.вид(this.подарок), this, Ценности.метки(this.подарок), Ценности.метки(this.подарок))) {
                  ц.забыть(this.подарок);
                  this.кончил = true;
               } else {
                  ц.сказал(this.подарок, who.getWorld().getTime());
                  this.шаг = ДержитЦенное.Шаг.ГОВОРИТ;
               }
            }
         }
      }
   }

   public boolean done(BoryaEntity who) {
      return this.кончил || this.шаг == ДержитЦенное.Шаг.ГОВОРИТ && !who.bubble().моя(this);
   }

   public void end(BoryaEntity who) {
      if (this.держит) {
         this.держит = false;
         who.показывать(false);
         who.equipStack(EquipmentSlot.field_6171, this.былоВЛевой);
         who.setEquipmentDropChance(EquipmentSlot.field_6171, 0.085F);
         this.былоВЛевой = ItemStack.EMPTY;
      }

      Gaze.отпустить(who, this.рука);
      Gaze.отпустить(who, this.ты);
      this.ты = null;
      this.рука = null;
      this.подарок = null;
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
