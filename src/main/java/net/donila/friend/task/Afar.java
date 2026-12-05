package net.donila.friend.task;

import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;

public final class Afar implements Task {
   static final int RANK = 1;
   static final double ДАЛЬ = (double)32.0F;
   static final int ПРОВЕРЯТЬ = 4;
   static final int ВСЛЕД = 20;
   private Entity кто;
   private boolean сказал;
   private int вслед;
   private boolean кончилось = true;

   public String name() {
      return "издали";
   }

   public int rank() {
      return 1;
   }

   public String doing() {
      return this.кто == null ? "" : "смотрит на " + this.кто.getType().getName().getString();
   }

   public boolean claims(BoryaEntity who) {
      if (who.age % 4 != 0) {
         return false;
      } else if (who.неДоРазговоров()) {
         return false;
      } else if (who.вода().занят(who)) {
         return false;
      } else if (who.погода().вСухомУДождя()) {
         return false;
      } else {
         Task сейчас = who.tasks().current();
         if (сейчас != null && !(сейчас instanceof NothingToDo)) {
            return false;
         } else {
            return кого(who) != null;
         }
      }
   }

   public void begin(BoryaEntity who) {
      this.кто = кого(who);
      this.сказал = false;
      this.вслед = 20;
      this.кончилось = this.кто == null;
      if (!this.кончилось) {
         Identifier вид = Lines.имя(this.кто);
         long сейчас = who.getWorld().getTime();
         Lines.Фраза фраза = Lines.про(this.кто, who.met(), who.getRandom());
         if (фраза.пусто()) {
            this.кончилось = true;
         } else {
            who.said().сказал(вид, сейчас);
            who.met().встретил(вид);
            who.bubble().сказать((Lines.Фраза)фраза, (Object)this);
            who.eyes().смотреть(this.кто);
            who.eyes().выходка(фраза.взглядНачала(), фраза.прогон(0));
            this.сказал = true;
            McFriend.LOGGER.info("Боря: заметил издалека {} — «{}»", вид, фраза.текст());
         }
      }
   }

   public void tick(BoryaEntity who) {
      if (!this.кончилось) {
         if (this.кто != null && this.кто.isAlive() && !this.кто.isRemoved()) {
            who.eyes().смотреть(this.кто);
            if (!who.bubble().говорит()) {
               if (--this.вслед <= 0) {
                  this.кончилось = true;
               }

            }
         } else {
            this.кончилось = true;
         }
      }
   }

   public void end(BoryaEntity who) {
      who.eyes().отпустить();
      this.кто = null;
      this.кончилось = true;
   }

   public boolean done(BoryaEntity who) {
      return this.кончилось;
   }

   static Entity кого(BoryaEntity who) {
      long сейчас = who.getWorld().getTime();
      List<MobEntity> рядом = who.getWorld().getEntitiesByClass(MobEntity.class, who.getBoundingBox().expand((double)32.0F), (ктоx) -> ктоx.isAlive() && Lines.издалека(ктоx) && !Threat.угроза(ктоx) && (double)ктоx.distanceTo(who) <= Lines.издалекаДаль(ктоx) && who.said().можно(Lines.имя(ктоx), сейчас));
      Entity ближний = null;
      double ближе = (double)1024.0F;

      for(MobEntity кто : рядом) {
         double даль = кто.squaredDistanceTo(who);
         if (даль <= ближе && Sights.видно(who, кто)) {
            ближе = даль;
            ближний = кто;
         }
      }

      return ближний;
   }
}
