package net.donila.friend.task;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

final class ИграетСКристаллами implements Task {
   static final int RANK = 11;
   static final int БЕГАЕТ_ТИКОВ = 160;
   static final int ИГРАЕТ_ТИКОВ = 900;
   static final int ФРАЗА_РАЗ_В = 400;
   private Как как;
   private PlayerEntity ты;
   private int с;
   private boolean кончил;
   private int trip = -1;
   private List<BlockPos> куда = List.of();
   private int шаг;
   private BlockPos кристалл;
   static final int ТРОГАЕТ_РАЗ = 3;
   private int касаний;
   private final Map<BlockPos, Integer> трогал = new HashMap();
   static final int ПОМНИТ_ТИКОВ = 1200;
   private int тронетВ;
   static final double ДОСТАЁТ = (double)2.5F;
   static final double ДОШЁЛ_ДОСТАЁТ = (double)3.0F;
   static final double С_ЗАПАСОМ = 2.2;
   private boolean дошёл;
   private final Set<BlockPos> недостал = new HashSet();
   private int фразаВ;

   public String name() {
      return "играет с кристаллами";
   }

   public String doing() {
      return this.как == ИграетСКристаллами.Как.БЕГАЕТ ? "бегает по кристаллам" : "играет с кристаллами";
   }

   public int rank() {
      return 11;
   }

   public boolean claims(BoryaEntity who) {
      if (who.tasks().current() == this) {
         return !this.кончил;
      } else if (ПодЗемлёй.свободен(who) && !who.bubble().говорит()) {
         PlayerEntity ты = ПодЗемлёй.ты(who);
         return ты != null && (double)who.distanceTo(ты) <= (double)8.0F && (who.постройки().звенеть(who) || who.постройки().играть(who));
      } else {
         return false;
      }
   }

   public void begin(BoryaEntity who) {
      this.ты = ПодЗемлёй.ты(who);
      this.с = who.age;
      this.кончил = this.ты == null;
      this.trip = -1;
      this.шаг = 0;
      this.кристалл = null;
      this.фразаВ = -400;
      if (!this.кончил) {
         if (who.постройки().звенеть(who)) {
            this.как = ИграетСКристаллами.Как.БЕГАЕТ;
            this.звон(who, who.getBlockPos().method_10074(), 1.0F);
            boolean сказал = Remark.сказать(who, Lines.ШАХТА_ЖЕОДА, this, Set.of("зазвенел"), Set.of("зазвенел"));
            who.met().встретил(Lines.ШАХТА_ЖЕОДА);
            List<BlockPos> пол = new ArrayList();

            for(BlockPos р : who.постройки().аметист()) {
               BlockPos ноги = р.up();
               if (р.getSquaredDistance(who.getBlockPos()) <= (double)49.0F && Terrain.standable(who.getWorld(), ноги, (double)who.getHeight())) {
                  пол.add(ноги);
               }
            }

            Collections.shuffle(пол, new Random(who.getRandom().nextLong()));
            this.куда = пол.subList(0, Math.min(5, пол.size()));
            McFriend.LOGGER.info("Боря: жеода — зазвенело под лапой{}, бегаю: {} мест", сказал ? ", сказал" : "", this.куда.size());
            this.дальше(who);
         } else {
            this.как = ИграетСКристаллами.Как.ИГРАЕТ;
            this.трогал.values().removeIf((т) -> who.age - т > 1200 || т > who.age);
            this.касаний = 0;
            this.недостал.clear();
            this.кристалл = this.следующий(who, (BlockPos)null);
            this.кончил = this.кристалл == null;
            if (!this.кончил) {
               this.подойти(who);
               McFriend.LOGGER.info("Боря: жеода — ты стоишь, играю с кристаллом {}", this.кристалл.toShortString());
            }

         }
      }
   }

   private void дальше(BoryaEntity who) {
      if (this.шаг >= this.куда.size()) {
         this.кончил = true;
      } else {
         who.hurry(true);
         who.sendTo((BlockPos)this.куда.get(this.шаг++));
         this.trip = who.trip();
      }
   }

   private BlockPos следующий(BoryaEntity who, BlockPos кроме) {
      BlockPos лучший = null;
      int когда = Integer.MAX_VALUE;

      for(BlockPos к : who.постройки().кристаллы(who)) {
         int т = (Integer)this.трогал.getOrDefault(к, Integer.MIN_VALUE);
         if (!к.equals(кроме) && !this.недостал.contains(к) && т < когда && this.достать(who, к)) {
            когда = т;
            лучший = к;
         }
      }

      return лучший;
   }

   private boolean достать(BoryaEntity who, BlockPos к) {
      return Vec3d.ofCenter(к).distanceTo(who.getPos()) <= (double)2.5F || место(who, к) != null;
   }

   private static BlockPos место(BoryaEntity who, BlockPos к) {
      Vec3d середина = Vec3d.ofCenter(к);
      return Spots.near(who.getWorld(), Spots.of(who.getWorld()), к, 1, 2, 2, 2, who.getBlockPos(), (double)who.getHeight(), (где) -> Vec3d.ofBottomCenter(где).distanceTo(середина) <= 2.2);
   }

   private void перейти(BoryaEntity who) {
      this.касаний = 0;
      BlockPos другой = this.следующий(who, this.кристалл);
      if (другой != null) {
         Gaze.отпустить(who, Vec3d.ofCenter(this.кристалл));
         McFriend.LOGGER.info("Боря: жеода — потрогал {} {} раза, к другому кристаллу {}", new Object[]{this.кристалл.toShortString(), 3, другой.toShortString()});
         this.кристалл = другой;
         who.присесть(false);
         this.подойти(who);
      }
   }

   private void подойти(BoryaEntity who) {
      this.дошёл = false;
      if (Vec3d.ofCenter(this.кристалл).distanceTo(who.getPos()) <= 2.2) {
         who.stop();
         this.дошёл = true;
      } else {
         BlockPos к = место(who, this.кристалл);
         if (к != null && !к.equals(who.getBlockPos())) {
            who.hurry(false);
            who.sendTo(к);
            this.trip = who.trip();
         } else {
            who.stop();
            this.дошёл = true;
         }
      }
   }

   private void недостать(BoryaEntity who, double даль) {
      this.недостал.add(this.кристалл);
      BlockPos другой = this.следующий(who, this.кристалл);
      McFriend.LOGGER.info("Боря: жеода — до кристалла {} не достать, {} бл; {}", new Object[]{this.кристалл.toShortString(), String.format(Locale.ROOT, "%.2f", даль), другой == null ? "других нет, кончил" : "к другому " + другой.toShortString()});
      if (другой == null) {
         this.кончил = true;
      } else {
         Gaze.отпустить(who, Vec3d.ofCenter(this.кристалл));
         this.кристалл = другой;
         this.касаний = 0;
         who.присесть(false);
         this.подойти(who);
      }
   }

   private void звон(BoryaEntity who, BlockPos где, float высота) {
      float какПриХодьбе = 0.5F + who.getRandom().nextFloat() * 1.2F;
      who.getWorld().playSound((PlayerEntity)null, где, SoundEvents.field_26941, SoundCategory.field_15245, 1.0F, 1.0F);
      who.getWorld().playSound((PlayerEntity)null, где, SoundEvents.field_26980, SoundCategory.field_15245, 1.3F, какПриХодьбе);
      McFriend.LOGGER.info("Боря: жеода — шаг по аметисту и звон в {} ({}), высота {}", new Object[]{где.toShortString(), this.как == ИграетСКристаллами.Как.БЕГАЕТ ? "бегает" : "трогает лапой", String.format(Locale.ROOT, "%.2f", какПриХодьбе)});
   }

   public void tick(BoryaEntity who) {
      if (!this.кончил && this.ты != null) {
         if (this.ты.isAlive() && !((double)who.distanceTo(this.ты) > (double)8.0F)) {
            if (this.как == ИграетСКристаллами.Как.БЕГАЕТ) {
               BlockState под = who.getWorld().getBlockState(who.getBlockPos().method_10074());
               if (who.age % 6 == 0 && (под.isOf(Blocks.field_27159) || под.isOf(Blocks.field_27160))) {
                  this.звон(who, who.getBlockPos().method_10074(), 0.6F + who.getRandom().nextFloat() * 1.2F);
               }

               if (who.trip() != this.trip || who.цельХода() == null) {
                  this.дальше(who);
               }

               if (who.age - this.с > 160) {
                  this.кончил = true;
               }

            } else if (who.постройки().тыУЖеоды(who) && who.age - this.с <= 900 && Постройки.кристалл(who.getWorld().getBlockState(this.кристалл))) {
               Vec3d точка = Vec3d.ofCenter(this.кристалл);
               Gaze.at(who, точка);
               Vec3d глядит = who.eyes().точка();
               if (глядит == null || глядит.squaredDistanceTo(точка) > 1.0E-4) {
                  who.eyes().смотреть(точка, false);
               }

               double даль = точка.distanceTo(who.getPos());
               if (даль > (double)2.5F) {
                  if (!this.дошёл && who.trip() == this.trip && who.цельХода() != null) {
                     return;
                  }

                  this.дошёл = true;
                  if (даль > (double)3.0F) {
                     this.недостать(who, даль);
                     return;
                  }
               }

               who.присесть(true);
               if (who.age >= this.тронетВ) {
                  this.тронетВ = who.age + 25 + who.getRandom().nextInt(25);
                  who.swingHand(Hand.field_5808);
                  this.звон(who, this.кристалл, 0.5F + who.getRandom().nextFloat() * 1.5F);
                  if (who.age - this.фразаВ >= 400 && !who.bubble().говорит()) {
                     who.смотретьПокаГоворит(точка, this);
                     if (Remark.сказать(who, Lines.ШАХТА_ЖЕОДА_ИГРАЕТ, this)) {
                        this.фразаВ = who.age;
                     }
                  }

                  this.трогал.put(this.кристалл, who.age);
                  if (++this.касаний >= 3) {
                     this.перейти(who);
                  }
               }

            } else {
               this.кончил = true;
            }
         } else {
            this.кончил = true;
         }
      }
   }

   public void end(BoryaEntity who) {
      if (this.trip >= 0 && who.trip() == this.trip) {
         who.stop();
      }

      who.присесть(false);
      if (this.кристалл != null) {
         Gaze.отпустить(who, Vec3d.ofCenter(this.кристалл));
      }

      this.trip = -1;
      this.ты = null;
   }

   public boolean done(BoryaEntity who) {
      return this.кончил || this.ты == null;
   }

   private static enum Как {
      БЕГАЕТ,
      ИГРАЕТ;

      // $FF: synthetic method
      private static Как[] $values() {
         return new Как[]{БЕГАЕТ, ИГРАЕТ};
      }
   }
}
