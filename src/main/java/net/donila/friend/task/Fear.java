package net.donila.friend.task;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Sounds;

public final class Fear implements Task {
   static final int RANK = 3;
   static final double БЛИЗКО = (double)3.0F;
   static final long ИСПУГ_НЕ_ЧАЩЕ = 600L;
   static final double ОТЛЕТЕЛА = (double)6.0F;
   private Entity испугалсяКого;
   private long испугалсяВ = -1000L;
   static final double БЕЖАТЬ_ОТ = (double)6.0F;
   static final double БЕЖАТЬ_ДО = (double)9.0F;
   static final double ПОДАЛЬШЕ = (double)6.0F;
   static final int ПОПЫТОК = 24;
   static final int БЕЖАТЬ_ТИКОВ = 200;
   static final int СМОТРЕТЬ_ОТ = 100;
   static final int СМОТРЕТЬ_ДО = 200;
   static final double ПЯТИТЬСЯ_ДО = (double)5.0F;
   static final int ПЯТИТЬСЯ_ТИКОВ = 100;
   static final double ДАЛЕКО = (double)24.0F;
   private Phase phase;
   private Entity страшный;
   private int left;
   private int trip;
   private int прошло;
   static final double ЛИЦОМ_ХОД = 0.35;
   static final float ПЯТИТЬСЯ_ХОД = 0.3F;
   private static final double НАЗАД_В_ПРЫЖКЕ = 0.1;

   public Fear() {
      this.phase = Fear.Phase.DONE;
      this.trip = -1;
   }

   public String name() {
      return "страх";
   }

   public int rank() {
      return 3;
   }

   public String doing() {
      return this.phase.label;
   }

   public boolean claims(BoryaEntity who) {
      if (this.испугалсяКого != null && (!this.испугалсяКого.isAlive() || (double)this.испугалсяКого.distanceTo(who) > (double)6.0F)) {
         this.испугалсяКого = null;
      }

      Task сейчас = who.tasks().current();
      if (сейчас != null && !(сейчас instanceof NothingToDo) && !(сейчас instanceof Afar) && !(сейчас instanceof Tell) && !(сейчас instanceof Wood) && !(сейчас instanceof HomeIdle)) {
         return false;
      } else {
         return страшный(who, (double)3.0F) != null;
      }
   }

   public void begin(BoryaEntity who) {
      this.страшный = страшный(who, (double)3.0F);
      this.trip = -1;
      if (this.страшный == null) {
         this.phase = Fear.Phase.DONE;
      } else {
         this.испугаться(who);
      }
   }

   public void tick(BoryaEntity who) {
      if (this.phase != Fear.Phase.DONE) {
         Entity он = this.страшный;
         if (он != null && он.isAlive() && !он.isRemoved() && !((double)он.distanceTo(who) > (double)24.0F) && !Threat.угроза(он)) {
            ++this.прошло;
            switch (this.phase.ordinal()) {
               case 0:
                  boolean дошёл = !this.идёт(who);
                  if (дошёл || this.прошло > 200) {
                     if (!дошёл) {
                        who.stop();
                     }

                     who.удирает(false);
                     this.смотреть(who);
                  }
                  break;
               case 1:
                  if ((double)он.distanceTo(who) >= (double)5.0F || this.прошло > 100 || !шагНазад(who, он)) {
                     who.крадётся(false);
                     this.смотреть(who);
                  }
                  break;
               case 2:
                  who.eyes().смотреть(он);
                  Entity рядом = страшный(who, (double)3.0F);
                  if (рядом != null) {
                     this.страшный = рядом;
                     this.испугаться(who);
                     return;
                  }

                  if (--this.left <= 0) {
                     this.кончить(who);
                  }
            }

         } else {
            this.кончить(who);
         }
      }
   }

   public void end(BoryaEntity who) {
      if (this.идёт(who)) {
         who.stop();
      }

      who.hurry(false);
      who.удирает(false);
      who.безЛопаты(false);
      who.крадётся(false);
      who.eyes().отпустить();
      this.phase = Fear.Phase.DONE;
      this.страшный = null;
      this.trip = -1;
   }

   public boolean done(BoryaEntity who) {
      return this.phase == Fear.Phase.DONE;
   }

   private void испугаться(BoryaEntity who) {
      Entity он = this.страшный;
      Identifier вид = Lines.имя(он);
      long сейчас = who.getWorld().getTime();
      boolean тотЖеИспуг = он == this.испугалсяКого && сейчас - this.испугалсяВ < 600L;
      if (!тотЖеИспуг) {
         this.испугалсяКого = он;
         this.испугалсяВ = сейчас;
      }

      Lines.Фраза фраза = null;
      if (!тотЖеИспуг && !who.молчитБезТебя() && who.said().можно(вид, сейчас)) {
         фраза = Lines.про(он, who.met(), who.getRandom());
      }

      if (фраза != null && !фраза.пусто()) {
         who.said().сказал(вид, сейчас);
         who.met().встретил(вид);
         who.bubble().сказать((Lines.Фраза)фраза, (Object)this);
         who.eyes().выходка(фраза.взглядНачала(), фраза.прогон(0));
         McFriend.LOGGER.info("Боря: испугался {} — «{}»", вид, фраза.текст());
      } else if (!тотЖеИспуг) {
         Sounds.ай(who);
         who.eyes().выходка(5, 1.5F);
         McFriend.LOGGER.info("Боря: испугался {} — молча, кричал меньше минуты назад", вид);
      }

      this.прошло = 0;
      if (фраза != null && фраза.пятится()) {
         this.phase = Fear.Phase.BACK;
         who.stop();
         who.крадётся(true);
         who.eyes().смотреть(он);
      } else {
         BlockPos куда = this.куда(who, он);
         if (куда == null) {
            McFriend.LOGGER.info("Боря: бежать от {} некуда — смотрю отсюда", вид);
            this.смотреть(who);
         } else {
            this.phase = Fear.Phase.RUN;
            who.безЛопаты(true);
            who.удирает(true);
            who.eyes().отпустить();
            who.sendTo(куда);
            this.trip = who.trip();
         }
      }
   }

   private void смотреть(BoryaEntity who) {
      this.phase = Fear.Phase.WATCH;
      this.left = 100 + who.getRandom().nextInt(101);
      this.trip = -1;
      who.безЛопаты(false);
      who.удирает(false);
      if (this.страшный != null) {
         who.eyes().смотреть(this.страшный);
      }

   }

   private void кончить(BoryaEntity who) {
      if (this.идёт(who)) {
         who.stop();
      }

      who.hurry(false);
      who.удирает(false);
      who.безЛопаты(false);
      who.крадётся(false);
      who.eyes().отпустить();
      this.phase = Fear.Phase.DONE;
      this.страшный = null;
   }

   private boolean идёт(BoryaEntity who) {
      return this.trip >= 0 && who.trip() == this.trip;
   }

   private BlockPos куда(BoryaEntity who, Entity он) {
      BlockPos рядомСТобой = this.куда(who, он, true);
      return рядомСТобой != null ? рядомСТобой : this.куда(who, он, false);
   }

   private BlockPos куда(BoryaEntity who, Entity он, boolean поводок) {
      Random жребий = who.getRandom();
      Spots.Columns колонны = Spots.of(who.getWorld());
      PlayerEntity игрок = игрок(who);
      double прочьX = who.getX() - он.getX();
      double прочьZ = who.getZ() - он.getZ();
      double прочь = Math.hypot(прочьX, прочьZ) < 0.01 ? жребий.nextDouble() * Math.PI * (double)2.0F : Math.atan2(прочьZ, прочьX);

      for(int попытка = 0; попытка < 24; ++попытка) {
         double угол = прочь + (жребий.nextDouble() - (double)0.5F) * Math.PI;
         double даль = (double)6.0F + жребий.nextDouble() * (double)3.0F;
         int x = MathHelper.floor(who.getX() + Math.cos(угол) * даль);
         int z = MathHelper.floor(who.getZ() + Math.sin(угол) * даль);
         if (колонны.loaded(x, z) && (!поводок || игрок == null || !(Math.hypot((double)x + (double)0.5F - игрок.getX(), (double)z + (double)0.5F - игрок.getZ()) > (double)24.0F))) {
            BlockPos клетка = Spots.ground(who.getWorld(), x, z, who.getBlockY(), 3, 3, (double)who.getHeight());
            if (клетка != null && !(Vec3d.ofBottomCenter(клетка).distanceTo(он.getPos()) < (double)6.0F)) {
               return клетка;
            }
         }
      }

      return null;
   }

   private static PlayerEntity игрок(BoryaEntity who) {
      return who.getWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), (double)64.0F, (entity) -> EntityPredicates.EXCEPT_SPECTATOR.test(entity) && entity.isAlive());
   }

   static boolean шагНазад(BoryaEntity who, Entity он) {
      if (!шагНазад(who, он.getX(), он.getZ())) {
         return false;
      } else {
         who.eyes().смотреть(он);
         return true;
      }
   }

   static boolean лицомК(BoryaEntity who, Entity он, BlockPos куда) {
      double кX = он.getX() - who.getX();
      double кZ = он.getZ() - who.getZ();
      double идтиX = (double)куда.getX() + (double)0.5F - who.getX();
      double идтиZ = (double)куда.getZ() + (double)0.5F - who.getZ();
      double идти = Math.hypot(идтиX, идтиZ);
      if (!(Math.hypot(кX, кZ) < 0.01) && !(идти < 0.01) && ровно(who, BlockPos.ofFloored(who.getX() + идтиX / идти * 0.8, who.getY(), who.getZ() + идтиZ / идти * 0.8))) {
         float лицом = (float)(MathHelper.atan2(кZ, кX) * (double)(180F / (float)Math.PI)) - 90.0F;
         who.setYaw(лицом);
         who.setBodyYaw(лицом);
         double sin = (double)MathHelper.sin(лицом * ((float)Math.PI / 180F));
         double cos = (double)MathHelper.cos(лицом * ((float)Math.PI / 180F));
         who.ходом((float)((идтиZ * cos - идтиX * sin) / идти), (float)((идтиX * cos + идтиZ * sin) / идти), 0.35);
         who.eyes().смотреть(он);
         return true;
      } else {
         return false;
      }
   }

   static void телом(BoryaEntity who, Entity он) {
      double кX = он.getX() - who.getX();
      double кZ = он.getZ() - who.getZ();
      if (!(Math.hypot(кX, кZ) < 0.01)) {
         float лицом = (float)(MathHelper.atan2(кZ, кX) * (double)(180F / (float)Math.PI)) - 90.0F;
         who.setYaw(лицом);
         who.setBodyYaw(лицом);
      }
   }

   static boolean шагНазад(BoryaEntity who, Vec3d точка) {
      if (!шагНазад(who, точка.x, точка.z)) {
         return false;
      } else {
         who.eyes().смотреть(точка, false);
         return true;
      }
   }

   private static boolean шагНазад(BoryaEntity who, double отX, double отZ) {
      double кX = отX - who.getX();
      double кZ = отZ - who.getZ();
      double длина = Math.hypot(кX, кZ);
      if (длина < 0.01) {
         return false;
      } else {
         BlockPos сзади = BlockPos.ofFloored(who.getX() - кX / длина * 0.8, who.getY(), who.getZ() - кZ / длина * 0.8);
         if (!ровно(who, сзади)) {
            return false;
         } else {
            float лицом = (float)(MathHelper.atan2(кZ, кX) * (double)(180F / (float)Math.PI)) - 90.0F;
            who.setYaw(лицом);
            who.setBodyYaw(лицом);
            who.getMoveControl().strafeTo(-0.3F, 0.0F);
            return true;
         }
      }
   }

   static void назадВПрыжке(BoryaEntity who, Entity он, BlockPos ноги) {
      double кX = он.getX() - who.getX();
      double кZ = он.getZ() - who.getZ();
      double длина = Math.hypot(кX, кZ);
      if (!(длина < 0.01)) {
         for(double шаг : new double[]{0.8, 1.4}) {
            if (!ровно(who, ноги, BlockPos.ofFloored(who.getX() - кX / длина * шаг, (double)ноги.getY(), who.getZ() - кZ / длина * шаг))) {
               return;
            }
         }

         who.setVelocity(-кX / длина * 0.1, who.getVelocity().y, -кZ / длина * 0.1);
      }
   }

   private static boolean ровно(BoryaEntity who, BlockPos клетка) {
      return ровно(who, who.getBlockPos(), клетка);
   }

   private static boolean ровно(BoryaEntity who, BlockPos ноги, BlockPos клетка) {
      BlockState здесь = who.getWorld().getBlockState(ноги);
      BlockState там = who.getWorld().getBlockState(клетка);
      if (!Terrain.wet(там) && !Terrain.climbable(там)) {
         if (!Terrain.standable(who.getWorld(), клетка, (double)who.getHeight(), там)) {
            return false;
         } else {
            return клетка.getY() == ноги.getY() && Math.abs(Terrain.footHeight(who.getWorld(), клетка, там) - Terrain.footHeight(who.getWorld(), ноги, здесь)) < 0.6;
         }
      } else {
         return false;
      }
   }

   static Entity страшный(BoryaEntity who, double радиус) {
      List<MobEntity> рядом = who.getWorld().getEntitiesByClass(MobEntity.class, who.getBoundingBox().expand(радиус), (ктоx) -> ктоx.isAlive() && Lines.боится((Entity)ктоx) && !Threat.угроза(ктоx));
      Entity ближний = null;
      double ближе = радиус * радиус;

      for(MobEntity кто : рядом) {
         double даль = кто.squaredDistanceTo(who);
         if (даль <= ближе) {
            ближе = даль;
            ближний = кто;
         }
      }

      return ближний;
   }

   private static enum Phase {
      RUN("убегает от пчелы"),
      BACK("пятится от пчелы"),
      WATCH("смотрит издалека"),
      DONE("отбоялся");

      final String label;

      private Phase(String label) {
         this.label = label;
      }

      // $FF: synthetic method
      private static Phase[] $values() {
         return new Phase[]{RUN, BACK, WATCH, DONE};
      }
   }
}
