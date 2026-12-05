package net.donila.friend.client.skills;

import net.minecraft.sound.SoundEvents;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class SkillOpening {
   static final long БОРЯ_МС = 270L;
   static final long КРУЖКИ_ПОСЛЕ = 180L;
   static final long МЕЖДУ = 85L;
   static final long ПОЛЁТ = 940L;
   private static final double УПРУГОСТЬ = (double)1.25F;
   private static final double ПЕРИОД = 0.8;
   private static final double ВИГЛ = 1.2;
   private static final double СКОРОСТЬ_ВИГЛА = (double)0.25F;
   private static final double ГРОМКОСТЬ_БОРИ = (double)0.25F;
   private static final double ГРОМКОСТЬ_КРУЖКОВ = 0.1;
   static final long ДЛИНА_МС = 1545L;
   private final List<String> поЧасовой = new ArrayList();
   private long t0 = Long.MIN_VALUE;
   private boolean звукБори;
   private final boolean[] вылетел;

   private static double[] опора(String id) {
      double[] var10000;
      switch (id) {
         case "borya" -> var10000 = new double[]{(double)0.0F, (double)30.0F};
         case "mine" -> var10000 = new double[]{(double)-5.5F, (double)22.0F};
         case "herd" -> var10000 = new double[]{(double)5.5F, (double)22.0F};
         case "garden" -> var10000 = new double[]{(double)-2.0F, (double)5.0F};
         case "fight" -> var10000 = new double[]{(double)2.0F, (double)5.0F};
         default -> var10000 = new double[]{(double)0.0F, (double)1.0F};
      }

      return var10000;
   }

   SkillOpening(List<SkillBranches.Ветка> ветки) {
      List<SkillBranches.Ветка> в = new ArrayList(ветки);
      в.sort(Comparator.comparingInt((xx) -> Math.floorMod(xx.угол(), 360)));

      for(SkillBranches.Ветка x : в) {
         this.поЧасовой.add(x.id());
      }

      this.вылетел = new boolean[в.size()];
   }

   void кадр(long now) {
      if (this.t0 == Long.MIN_VALUE) {
         this.t0 = now;
      }

      if (!this.звукБори) {
         this.звукБори = true;
         SkillSounds.звук(SoundEvents.field_15197, 0.15, 0.8);
      }

      long t = now - this.t0;

      for(int i = 0; i < this.вылетел.length; ++i) {
         if (!this.вылетел[i] && t >= 180L + (long)i * 85L) {
            this.вылетел[i] = true;
            SkillSounds.звук(SoundEvents.field_15197, 0.05, (double)1.0F + 0.1 * (double)i);
         }
      }

   }

   boolean встали(long now) {
      return this.t0 != Long.MIN_VALUE && now - this.t0 >= 1845L;
   }

   double боря(long now) {
      double p = this.t0 == Long.MIN_VALUE ? (double)0.0F : Math.max((double)0.0F, Math.min((double)1.0F, (double)(now - this.t0) / (double)270.0F));
      return p < (double)1.0F ? Math.max((double)0.0F, SkillHover.сПерелётом(p)) : (double)1.0F;
   }

   double[] кружок(String id, long now, double x, double y, double cx, double footY, double KБори, double тело) {
      int i = Math.max(0, this.поЧасовой.indexOf(id));
      long t = this.t0 == Long.MIN_VALUE ? 0L : now - this.t0;
      double q = (double)(t - 180L - (long)i * 85L) / (double)940.0F;
      if (q < (double)0.0F) {
         return new double[]{(double)0.0F, (double)0.0F, (double)1.0F};
      } else {
         double dx = (double)0.0F;
         double dy = (double)0.0F;
         if (q < (double)1.0F) {
            double e = упруго(q, (double)1.25F, 0.8);
            double[] o = опора(id);
            dx = (cx + KБори * o[0] * Math.cos(Math.toRadians(тело)) - x) * ((double)1.0F - e);
            dy = (footY - KБори * o[1] - y) * ((double)1.0F - e);
         }

         double сек = (double)now / (double)1000.0F * (double)0.25F;
         double зерно = (double)11.0F + 7.3 * (double)i;
         return new double[]{dx + 1.2 * SkillHover.шум(сек, зерно), dy + 1.2 * SkillHover.шум(сек, зерно + 3.7), (double)0.0F};
      }
   }

   static double упруго(double t, double a, double п) {
      if (t <= (double)0.0F) {
         return (double)0.0F;
      } else if (t >= (double)1.0F) {
         return (double)1.0F;
      } else {
         a = Math.max((double)1.0F, a);
         double s = п / (Math.PI * 2D) * Math.asin((double)1.0F / a);
         return a * Math.pow((double)2.0F, (double)-10.0F * t) * Math.sin((t - s) * (double)2.0F * Math.PI / п) + (double)1.0F;
      }
   }
}
