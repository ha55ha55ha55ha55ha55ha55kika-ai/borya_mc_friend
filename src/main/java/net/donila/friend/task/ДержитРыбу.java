package net.donila.friend.task;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

public final class ДержитРыбу implements Task {
   static final int RANK = 11;
   static final int СМОТРЕТЬ = 60;
   static final int ГЛЯДЕТЬ = 40;
   static final int ДОВЕРНУТЬСЯ = 12;
   static final int ДОЛЬШЕ = 200;
   static final int ТЫ_КАЖДЫЕ = 10;
   static final int НЕ_ВОЗВРАЩАТЬСЯ = 40;
   static final float ПРИЩУР_СЕКУНД = 12.0F;
   private static final float ВЫПАДЕТ = 0.085F;
   private Шаг шаг;
   private ItemEntity рыба;
   private PlayerEntity ты;
   private Vec3d рука;
   private Vec3d тыБыл;
   private int с;
   private final Посылка посылка;
   private int взялВ;
   private int смотритС;
   private int глядитС;
   private int неИдтиДо;
   private boolean кончил;

   public ДержитРыбу() {
      this.шаг = ДержитРыбу.Шаг.СМОТРИТ;
      this.посылка = new Посылка();
   }

   public String name() {
      return "рыба";
   }

   public int rank() {
      return 11;
   }

   public String doing() {
      String var10000;
      switch (this.шаг.ordinal()) {
         case 0 -> var10000 = "идёт к рыбе";
         case 1 -> var10000 = "смотрит на рыбу";
         case 2 -> var10000 = "держит рыбу, глядит на тебя";
         case 3 -> var10000 = "«я в деле»";
         default -> throw new MatchException((String)null, (Throwable)null);
      }

      return var10000;
   }

   public boolean claims(BoryaEntity who) {
      long сейчас = who.getWorld().getTime();
      if (who.рыба().естьПодарок(сейчас)) {
         return Цветы.свободен(who) && !who.bubble().говорит();
      } else {
         return who.age >= this.неИдтиДо && who.рыба().ждёт(сейчас) && Follow.стоитСТобой(who) && лежит(who) != null;
      }
   }

   private static ItemEntity лежит(BoryaEntity who) {
      ItemEntity e = who.брошеноМне(Рыба::рыба);
      return e != null && Рыба.рыба(e.getStack()) && !who.цветокМусор(e) && Pickup.лежит(e) && !Pickup.достаёт(who, e) && (double)e.distanceTo(who) <= (double)8.0F ? e : null;
   }

   public void begin(BoryaEntity who) {
      this.с = who.age;
      this.кончил = false;
      this.ты = null;
      this.рука = null;
      this.тыБыл = null;
      if (who.рыба().естьПодарок(who.getWorld().getTime())) {
         this.смотреть(who);
      } else {
         this.шаг = ДержитРыбу.Шаг.ИДЁТ;
         this.рыба = лежит(who);
         this.посылка.сброс();
      }
   }

   public void tick(BoryaEntity who) {
      switch (this.шаг.ordinal()) {
         case 0:
            this.идёт(who);
            break;
         case 1:
            this.смотрит(who);
            break;
         case 2:
            this.глядит(who);
            break;
         case 3:
            if (this.ты != null) {
               Gaze.глазами(who, (Entity)this.ты);
            }
      }

   }

   private void идёт(BoryaEntity who) {
      if (who.рыба().естьПодарок(who.getWorld().getTime())) {
         this.смотреть(who);
      } else if (this.рыба != null && this.рыба.isAlive()) {
         if (this.тыПошёл(who)) {
            this.неИдтиДо = who.age + 40;
            this.кончил = true;
         } else {
            Gaze.глазами(who, (Entity)this.рыба);
            if (Pickup.достаёт(who, this.рыба)) {
               who.stop();
            } else {
               this.посылка.к(who, this.рыба.getBlockPos(), this.рыба.getPos(), (double)1.5F);
            }
         }
      }
   }

   private boolean тыПошёл(BoryaEntity who) {
      Entity var3 = this.рыба.getOwner();
      if (var3 instanceof PlayerEntity бросил) {
         if ((who.age - this.с) % 10 == 0) {
            Vec3d где = бросил.getPos();
            boolean пошёл = this.тыБыл != null && где.distanceTo(this.тыБыл) > (double)0.5F;
            this.тыБыл = где;
            return пошёл;
         }
      }

      return false;
   }

   private void смотреть(BoryaEntity who) {
      who.stop();
      Рыба.Подарок подарок = who.рыба().подарок();
      this.шаг = ДержитРыбу.Шаг.СМОТРИТ;
      this.ты = подарок.от();
      this.взялВ = who.age;
      this.смотритС = -1;
      who.equipStack(EquipmentSlot.field_6171, подарок.что().copyWithCount(1));
      who.setEquipmentDropChance(EquipmentSlot.field_6171, 0.0F);
      who.рыба().забыть();
      this.рука = гдеРука(who);
      who.eyes().смотреть(this.рука, false);
      who.eyes().выходка(3, 12.0F);
      McFriend.LOGGER.info("Боря: держу рыбу, смотрю на неё");
   }

   private static Vec3d гдеРука(BoryaEntity who) {
      float угол = who.bodyYaw * ((float)Math.PI / 180F);
      double вперёд = 0.55;
      double влево = 0.3;
      return new Vec3d(who.getX() - (double)MathHelper.sin(угол) * вперёд + (double)MathHelper.cos(угол) * влево, who.getY() + (double)who.getHeight() * 0.58, who.getZ() + (double)MathHelper.cos(угол) * вперёд + (double)MathHelper.sin(угол) * влево);
   }

   private void смотрит(BoryaEntity who) {
      if (this.смотритС < 0) {
         if (!who.eyes().наЦели() && who.age - this.взялВ < 12) {
            return;
         }

         this.смотритС = who.age;
      }

      if (who.age - this.смотритС >= 60) {
         Gaze.отпустить(who, this.рука);
         if (this.ты != null && this.ты.isAlive() && this.ты.getWorld() == who.getWorld()) {
            this.шаг = ДержитРыбу.Шаг.ГЛЯДИТ;
            this.глядитС = who.age;
            who.eyes().смотреть(this.ты);
         } else {
            this.сказать(who);
         }
      }
   }

   private void глядит(BoryaEntity who) {
      Gaze.глазами(who, (Entity)this.ты);
      if (who.age - this.глядитС >= 40) {
         this.сказать(who);
      }

   }

   private void сказать(BoryaEntity who) {
      if (!Remark.сказать(who, Lines.РЫБА_В_ДЕЛЕ, this)) {
         McFriend.LOGGER.info("Боря: рыба, «я в деле» сказать не вышло");
         this.кончил = true;
      } else {
         McFriend.LOGGER.info("Боря: рыба — «я в деле»");
         this.шаг = ДержитРыбу.Шаг.ГОВОРИТ;
      }
   }

   public boolean done(BoryaEntity who) {
      if (this.кончил) {
         return true;
      } else {
         boolean var10000;
         switch (this.шаг.ordinal()) {
            case 0:
               var10000 = !who.рыба().естьПодарок(who.getWorld().getTime()) && (this.рыба == null || !this.рыба.isAlive() || who.age - this.с > 200 || (double)this.рыба.distanceTo(who) > (double)12.0F);
               break;
            case 1:
            case 2:
               var10000 = false;
               break;
            case 3:
               var10000 = !who.bubble().моя(this);
               break;
            default:
               throw new MatchException((String)null, (Throwable)null);
         }

         return var10000;
      }
   }

   public void end(BoryaEntity who) {
      if (this.шаг == ДержитРыбу.Шаг.ИДЁТ) {
         who.stop();
         Gaze.отпустить(who, this.рыба);
      }

      who.рыба().забыть();
      if (this.шаг != ДержитРыбу.Шаг.ИДЁТ) {
         who.eyes().погасить(3);
      }

      убратьИзРуки(who);
      Gaze.отпустить(who, this.рука);
      Gaze.отпустить(who, this.ты);
      this.рыба = null;
      this.ты = null;
      this.рука = null;
   }

   public static void убратьИзРуки(BoryaEntity who) {
      ItemStack в = who.getOffHandStack();
      if (!в.isEmpty() && Рыба.рыба(в)) {
         who.equipStack(EquipmentSlot.field_6171, ItemStack.EMPTY);
         who.setEquipmentDropChance(EquipmentSlot.field_6171, 0.085F);
      }

   }

   private static enum Шаг {
      ИДЁТ,
      СМОТРИТ,
      ГЛЯДИТ,
      ГОВОРИТ;

      // $FF: synthetic method
      private static Шаг[] $values() {
         return new Шаг[]{ИДЁТ, СМОТРИТ, ГЛЯДИТ, ГОВОРИТ};
      }
   }
}
