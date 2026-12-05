package net.donila.friend.task;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Remark;

public final class Цветок implements Task {
   static final int RANK = 11;
   static final int СМОТРЕТЬ = 10;
   static final int ДОВЕРНУТЬСЯ = 12;
   static final int ДОЛЬШЕ = 200;
   static final int ТЫ_КАЖДЫЕ = 10;
   static final int НЕ_ВОЗВРАЩАТЬСЯ = 40;
   private static final float ВЫПАДЕТ = 0.085F;
   private Шаг шаг;
   private ItemEntity цветок;
   private PlayerEntity ты;
   private Vec3d рука;
   private Vec3d тыБыл;
   private int с;
   private final Посылка посылка;
   private int взялВ;
   private int смотритС;
   private int неИдтиДо;
   private boolean кончил;

   public Цветок() {
      this.шаг = Цветок.Шаг.СМОТРИТ;
      this.посылка = new Посылка();
   }

   public String name() {
      return "цветок";
   }

   public int rank() {
      return 11;
   }

   public String doing() {
      String var10000;
      switch (this.шаг.ordinal()) {
         case 0 -> var10000 = "идёт к цветку";
         case 1 -> var10000 = "смотрит на цветок";
         case 2 -> var10000 = "говорит про цветок";
         default -> throw new MatchException((String)null, (Throwable)null);
      }

      return var10000;
   }

   public boolean claims(BoryaEntity who) {
      if (who.цветы().ждёт(who.getWorld().getTime())) {
         return Цветы.свободен(who) && !who.bubble().говорит();
      } else {
         return who.age >= this.неИдтиДо && Follow.стоитСТобой(who) && лежит(who) != null;
      }
   }

   private static ItemEntity лежит(BoryaEntity who) {
      ItemEntity e = who.брошеноМне((s) -> Цветы.вид(s) != null);
      return e != null && Цветы.вид(e.getStack()) != null && !who.цветокМусор(e) && Pickup.лежит(e) && !Pickup.достаёт(who, e) && (double)e.distanceTo(who) <= (double)8.0F ? e : null;
   }

   public void begin(BoryaEntity who) {
      this.с = who.age;
      this.кончил = false;
      this.ты = null;
      this.рука = null;
      this.тыБыл = null;
      if (who.цветы().ждёт(who.getWorld().getTime())) {
         this.смотреть(who);
      } else {
         this.шаг = Цветок.Шаг.ИДЁТ;
         this.цветок = лежит(who);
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
            if (this.ты != null) {
               Gaze.глазами(who, (Entity)this.ты);
            }
      }

   }

   private void идёт(BoryaEntity who) {
      if (who.цветы().ждёт(who.getWorld().getTime())) {
         this.смотреть(who);
      } else if (this.цветок != null && this.цветок.isAlive()) {
         if (this.тыПошёл(who)) {
            this.неИдтиДо = who.age + 40;
            this.кончил = true;
         } else {
            Gaze.глазами(who, (Entity)this.цветок);
            if (Pickup.достаёт(who, this.цветок)) {
               who.stop();
            } else {
               this.посылка.к(who, this.цветок.getBlockPos(), this.цветок.getPos(), (double)1.5F);
            }
         }
      }
   }

   private boolean тыПошёл(BoryaEntity who) {
      Entity var3 = this.цветок.getOwner();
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
      Цветы.Подарок первый = who.цветы().первый();
      this.шаг = Цветок.Шаг.СМОТРИТ;
      this.ты = первый.от();
      this.взялВ = who.age;
      this.смотритС = -1;
      this.вРуку(who, первый.что());
      this.рука = гдеРука(who);
      who.eyes().смотреть(this.рука, false);
   }

   private void вРуку(BoryaEntity who, ItemStack что) {
      who.equipStack(EquipmentSlot.field_6171, что.copyWithCount(1));
      who.setEquipmentDropChance(EquipmentSlot.field_6171, 0.0F);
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

      if (who.age - this.смотритС >= 10) {
         this.сказать(who);
      }

   }

   private void сказать(BoryaEntity who) {
      Цветы цветы = who.цветы();
      if (!цветы.ждёт(who.getWorld().getTime())) {
         this.кончил = true;
      } else {
         Identifier запасное = цветы.первый().вид();
         Цветы.Выбор выбор = цветы.выбрать(who);
         if (выбор == null) {
            this.лицо(who, запасное);
         } else {
            this.вРуку(who, выбор.вРуке());
            if (this.ты != null) {
               who.eyes().смотреть(this.ты);
            }

            if (!Remark.сказать(who, выбор.вид(), this, выбор.есть())) {
               McFriend.LOGGER.info("Боря: цветок, сказать не вышло: {}", выбор.вид().getPath());
               this.лицо(who, запасное);
            } else {
               цветы.сказал(who, выбор);
               this.шаг = Цветок.Шаг.ГОВОРИТ;
            }
         }
      }
   }

   private void лицо(BoryaEntity who, Identifier вид) {
      who.цветы().забыть();
      who.eyes().выходка(Цветы.лицо(вид), 1.5F);
      this.кончил = true;
   }

   public boolean done(BoryaEntity who) {
      if (this.кончил) {
         return true;
      } else {
         boolean var10000;
         switch (this.шаг.ordinal()) {
            case 0 -> var10000 = !who.цветы().ждёт(who.getWorld().getTime()) && (this.цветок == null || !this.цветок.isAlive() || who.age - this.с > 200 || (double)this.цветок.distanceTo(who) > (double)12.0F);
            case 1 -> var10000 = false;
            case 2 -> var10000 = !who.bubble().моя(this);
            default -> throw new MatchException((String)null, (Throwable)null);
         }

         return var10000;
      }
   }

   public void end(BoryaEntity who) {
      if (this.шаг == Цветок.Шаг.ИДЁТ) {
         who.stop();
         Gaze.отпустить(who, this.цветок);
      }

      who.цветы().забыть();
      убратьИзРуки(who);
      Gaze.отпустить(who, this.рука);
      Gaze.отпустить(who, this.ты);
      this.цветок = null;
      this.ты = null;
      this.рука = null;
   }

   public static void убратьИзРуки(BoryaEntity who) {
      if (who.getOffHandStack().isIn(ItemTags.field_20344)) {
         who.equipStack(EquipmentSlot.field_6171, ItemStack.EMPTY);
         who.setEquipmentDropChance(EquipmentSlot.field_6171, 0.085F);
      }

   }

   private static enum Шаг {
      ИДЁТ,
      СМОТРИТ,
      ГОВОРИТ;

      // $FF: synthetic method
      private static Шаг[] $values() {
         return new Шаг[]{ИДЁТ, СМОТРИТ, ГОВОРИТ};
      }
   }
}
