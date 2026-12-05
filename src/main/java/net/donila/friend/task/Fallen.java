package net.donila.friend.task;

import net.minecraft.entity.EntityPose;
import net.minecraft.util.math.Vec3d;

import net.donila.friend.entity.BoryaEntity;

public final class Fallen implements Task {
   static final int RANK = 100;

   public String name() {
      return "без сознания";
   }

   public int rank() {
      return 100;
   }

   public String doing() {
      return "лежит, здоровье кончилось";
   }

   public boolean claims(BoryaEntity who) {
      return who.погиб();
   }

   public void begin(BoryaEntity who) {
      who.stop();
      who.bubble().спит(true);
      who.eyes().отпустить();
      who.setPose(EntityPose.field_18078);
   }

   public void tick(BoryaEntity who) {
      if (!who.isInPose(EntityPose.field_18078)) {
         who.setPose(EntityPose.field_18078);
      }

      Vec3d v = who.getVelocity();
      who.setVelocity((double)0.0F, v.y, (double)0.0F);
      who.extinguish();
      who.setAir(who.getMaxAir());
   }

   public void end(BoryaEntity who) {
      if (!who.погиб()) {
         who.setPose(EntityPose.field_18076);
         who.bubble().спит(false);
      }
   }

   public boolean done(BoryaEntity who) {
      return !who.погиб();
   }
}
