package net.donila.friend.task;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;

public final class Gaze {
   public static final float HEAD_SLACK = 10.0F;
   static final float BODY_STEP = 9.0F;
   public static boolean ТЕЛО_У_НОГ = true;
   static final double ТА_ЖЕ_ТОЧКА = 1.0E-4;

   private Gaze() {
   }

   public static double вбокДо(MobEntity who, Vec3d point) {
      double dx = point.x - who.getX();
      double dz = point.z - who.getZ();
      if (dx * dx + dz * dz < 1.0E-6) {
         return (double)0.0F;
      } else {
         float надо = (float)(MathHelper.atan2(dz, dx) * (180D / Math.PI)) - 90.0F;
         return (double)Math.abs(MathHelper.wrapDegrees(надо - who.getHeadYaw()));
      }
   }

   public static void глазами(BoryaEntity who, Vec3d point) {
      Vec3d было = who.eyes().точка();
      if (было == null || было.squaredDistanceTo(point) > 1.0E-4) {
         who.eyes().смотреть(point, false);
      }

   }

   public static Vec3d вПределахЗрачков(BoryaEntity who, Vec3d point) {
      Vec3d глаза = who.getEyePos();
      double dx = point.x - глаза.x;
      double dz = point.z - глаза.z;
      double даль = Math.hypot(dx, dz);
      if (даль < 0.001) {
         return point;
      } else {
         float надо = (float)(MathHelper.atan2(dz, dx) * (180D / Math.PI)) - 90.0F;
         float мимо = MathHelper.wrapDegrees(надо - who.getHeadYaw());
         float ход = who.eyes().ходЗрачков() * 0.9F;
         if (Math.abs(мимо) <= ход) {
            return point;
         } else {
            double поворот = Math.toRadians((double)(who.getHeadYaw() + Math.copySign(ход, мимо)));
            return new Vec3d(глаза.x - Math.sin(поворот) * даль, point.y, глаза.z + Math.cos(поворот) * даль);
         }
      }
   }

   public static void глазами(BoryaEntity who, Entity кто) {
      if (who.eyes().кто() != кто) {
         who.eyes().смотреть(кто);
      }

   }

   public static void отпустить(BoryaEntity who, Object куда) {
      if (куда != null) {
         Vec3d глаза = who.eyes().точка();
         boolean var10000;
         if (куда instanceof Entity) {
            Entity кто = (Entity)куда;
            var10000 = who.eyes().кто() == кто;
         } else {
            label26: {
               if (куда instanceof Vec3d) {
                  Vec3d точка = (Vec3d)куда;
                  if (глаза != null && глаза.squaredDistanceTo(точка) <= 1.0E-4) {
                     var10000 = true;
                     break label26;
                  }
               }

               var10000 = false;
            }
         }

         boolean наш = var10000;
         if (наш) {
            who.eyes().отпустить();
         }

      }
   }

   public static void at(MobEntity who, Vec3d point) {
      if (!who.isInPose(EntityPose.field_18078)) {
         who.getLookControl().lookAt(point.x, point.y, point.z);
         double dx = point.x - who.getX();
         double dz = point.z - who.getZ();
         if (!(dx * dx + dz * dz < 1.0E-4)) {
            float want = (float)(MathHelper.atan2(dz, dx) * (180D / Math.PI)) - 90.0F;
            float off = MathHelper.wrapDegrees(want - who.bodyYaw);
            float reach = (float)who.getMaxHeadRotation() - 10.0F;
            if (!(Math.abs(off) <= reach)) {
               if (ТЕЛО_У_НОГ && who instanceof WalkerEntity) {
                  WalkerEntity ходок = (WalkerEntity)who;
                  if (ходок.ногиВедутТело()) {
                     return;
                  }
               }

               if (who instanceof BoryaEntity) {
                  BoryaEntity боря = (BoryaEntity)who;
                  if (боря.бежитОтЗлого()) {
                     return;
                  }
               }

               float turn = MathHelper.clamp(off - Math.copySign(reach, off), -9.0F, 9.0F);
               float yaw = who.bodyYaw + turn;
               who.setBodyYaw(yaw);
               who.setYaw(yaw);
            }
         }
      }
   }
}
