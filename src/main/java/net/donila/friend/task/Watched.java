package net.donila.friend.task;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.util.math.Vec3d;

import net.donila.friend.entity.BoryaEntity;

public final class Watched {
   public static final double ДАЛЬ = (double)16.0F;
   static final double ГОЛОВА_ШИРЕ = 0.6;
   public static final int ПОТОЛОК = 140;
   public static final int ПОСЛЕ_РЕЧИ = 40;
   private int копилка;
   private int молчит = 40;
   private boolean смотрит;
   private boolean началось;
   private PlayerEntity кто;

   public void tick(BoryaEntity who) {
      PlayerEntity игрок = who.getWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), (double)16.0F, (кто) -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
      int было = this.копилка;
      this.молчит = who.bubble().говорит() ? 0 : Math.min(40, this.молчит + 1);
      this.кто = игрок;
      this.смотрит = смотритНа(игрок, who);
      boolean копить = this.смотрит && this.молчит >= 40;
      this.копилка = копить ? Math.min(140, this.копилка + 1) : Math.max(0, this.копилка - 1);
      this.началось = было == 0 && this.копилка > 0;
   }

   public boolean смотрит() {
      return this.смотрит;
   }

   public int копилка() {
      return this.копилка;
   }

   public boolean началось() {
      return this.началось;
   }

   public PlayerEntity кто() {
      return this.кто;
   }

   static boolean смотритНа(PlayerEntity игрок, BoryaEntity who) {
      if (игрок != null && игрок.isAlive() && !игрок.isSpectator()) {
         Vec3d туда = who.getEyePos().subtract(игрок.getEyePos());
         double даль = туда.length();
         if (!(даль < (double)0.5F) && !(даль > (double)16.0F)) {
            double косинус = игрок.getRotationVec(1.0F).dotProduct(туда.multiply((double)1.0F / даль));
            double угол = Math.toDegrees(Math.acos(Math.max((double)-1.0F, Math.min((double)1.0F, косинус))));
            return угол > Math.toDegrees(Math.atan2(0.6, даль)) ? false : Sights.видно(игрок, who);
         } else {
            return false;
         }
      } else {
         return false;
      }
   }
}
