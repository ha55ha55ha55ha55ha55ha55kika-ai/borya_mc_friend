package net.donila.friend.client.skills;

import java.util.Collection;
import net.donila.friend.face.Eyes;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class SkillGaze {
   private static final double КОСО = (double)25.0F;
   private static final double ТЕРПЕНИЕ = 0.6;
   private static final double СКОРОСТЬ_ГОЛОВЫ = (double)30.0F;
   private static final double ПРЕДЕЛ_ГОЛОВЫ = (double)75.0F;
   private static final double ПРЕДЕЛ_НАКЛОНА = (double)9.0F;
   static final double ХОД = (double)44.75F;
   static final double РАЗМАХ = (double)1.5F;
   private static final double СКОРОСТЬ_ГЛАЗ = (double)500.0F;
   private static final double ПРЯМО = (double)3.0F;
   private static final double РАЗГОН = (double)5.0F;
   private static final double ХВОСТ = (double)20.0F;
   private static final double ХВОСТ_ШАГОВ = (double)2.5F;
   private static final double ШАГ_ТЕЛА = (double)9.0F;
   private static final double ЗАПАС_ГОЛОВЫ = (double)10.0F;
   private static final double МОРГАТЬ_ОТ = (double)20.0F;
   private static final double ГЛАЗ_Ш = (double)320.5F;
   private static final double ЗРАЧОК_Ш = (double)231.0F;
   private static final double ЗРАЧОК_В = (double)248.0F;
   private static final double ВЕРХ = (double)6.0F;
   private static final double НИЗ = (double)4.0F;
   private static final double ГЛАЗА_ВБОК = 2.6266666666666665;
   private static final double ГЛАЗА_ВЫШЕ = 3.05;
   private static final double ГЛАЗА_ВПЕРЁД = (double)4.0F;
   private static final double БЛИК = (double)233.0F;
   private static final double ГЛУБИНА = (double)96.0F;
   private static final double ПЛАВ_РАЗМАХ = (double)5.0F;
   private static final double ПЛАВ_НА_ЖИВОМ = 0.35;
   private static final double ПЛАВ_ЖДЁТ = 1.2;
   private static final double ПЛАВ_ПАУЗА = (double)0.5F;
   private static final double ПЛАВ_СКОРОСТЬ = (double)40.0F;
   private static final long НЕТ = Long.MIN_VALUE;
   private double тело;
   private double голова;
   private double наклон;
   private double прошлТело;
   private double прошлГолова;
   private double прошлНаклон;
   private boolean ведём;
   private boolean былаЦель;
   private int косо;
   private int ведёмТиков;
   private int стоит;
   private double скВбок = (double)30.0F;
   private double скНакл = (double)30.0F;
   private double держит;
   private double былоYaw;
   private double былоPitch;
   private long тикКогда = Long.MIN_VALUE;
   private long было = Long.MIN_VALUE;
   private double телоСейчас;
   private double головаСейчас;
   private double наклонСейчас;
   private final double[][] зрачки = new double[2][2];
   private final double[] плав = new double[2];
   private final double[] плавЦель = new double[2];
   private long ждётДо;
   private long приехалиКогда;
   private boolean былиДоехавшими;
   private long моргнуть;
   private boolean двойное;
   double удив;
   double прищ;
   double рад;
   double щёлк;
   double медл;
   private final double[] прошлыеЧувства = new double[]{Double.NaN, (double)0.0F, (double)0.0F, (double)0.0F, (double)0.0F};
   private long былоЧувства = Long.MIN_VALUE;

   double тело() {
      return this.телоСейчас;
   }

   double голова() {
      return this.головаСейчас;
   }

   double наклон() {
      return this.наклонСейчас;
   }

   private static double wrap(double a) {
      return ((a + (double)180.0F) % (double)360.0F + (double)360.0F) % (double)360.0F - (double)180.0F;
   }

   private static double между(double x, double a, double b) {
      return Math.max(a, Math.min(b, x));
   }

   private static double кЦели(double от, double к, double шаг) {
      return Math.abs(к - от) <= шаг ? к : от + Math.signum(к - от) * шаг;
   }

   private static double неДальше(double a, double b, double h) {
      return b + между(wrap(a - b), -h, h);
   }

   private static int тиковГлазам(double угол) {
      return (int)Math.max(2L, Math.round(Math.min(Math.abs(угол), 29.833333333333332) / (double)500.0F * (double)20.0F) + 2L);
   }

   private void тик(double цYaw, double цPitch, long now) {
      double вбок = wrap(цYaw - this.голова);
      double цельНакл = между(цPitch, (double)-9.0F, (double)9.0F);
      double остНакл = цельНакл - this.наклон;
      double угол = Math.max(Math.abs(вбок), Math.abs(остНакл));
      double хватает = Math.min((double)25.0F, 29.833333333333332);
      if (угол > хватает) {
         ++this.косо;
         if (this.косо >= тиковГлазам(угол)) {
            this.ведём = true;
         }
      } else if (угол > (double)3.0F) {
         ++this.косо;
         if ((long)this.косо >= Math.round((double)12.0F)) {
            this.ведём = true;
         }
      } else {
         this.косо = 0;
      }

      if (this.ведём && угол <= (double)3.0F) {
         this.ведём = false;
         this.косо = 0;
      }

      if (!this.ведём) {
         this.ведёмТиков = 0;
         this.скВбок = this.скНакл = (double)30.0F;
      } else {
         ++this.ведёмТиков;
         double дальше = Math.max(Math.abs(вбок), Math.abs(остНакл));
         double общая = (double)30.0F * Math.min((double)1.0F, (double)this.ведёмТиков / (double)5.0F) * Math.min((double)1.0F, дальше / Math.max((double)20.0F, (double)75.0F));
         this.скВбок = дальше < 0.001 ? общая : Math.max((double)1.0F, общая * Math.abs(вбок) / дальше);
         this.скНакл = дальше < 0.001 ? общая : Math.max((double)1.0F, общая * Math.abs(остНакл) / дальше);
      }

      double хочу = this.ведём ? цYaw : this.голова;
      double off = wrap(хочу - this.тело);
      double дотянется = (double)65.0F;
      if (Math.abs(off) > дотянется) {
         this.тело += между(off - Math.signum(off) * дотянется, (double)-9.0F, (double)9.0F);
      }

      if (this.ведём) {
         this.голова = кЦели(this.голова, this.голова + вбок, (double)Math.max(1L, Math.round(this.скВбок)));
      }

      this.голова = неДальше(this.голова, this.тело, (double)75.0F);
      if (this.ведём) {
         this.наклон = кЦели(this.наклон, цельНакл, this.скНакл);
      }

      if (Math.abs(wrap(this.голова - this.держит)) > (double)15.0F) {
         this.стоит = 0;
         this.держит = this.голова;
         this.тело = неДальше(this.тело, this.голова, (double)75.0F);
      } else if (++this.стоит > 10) {
         this.тело = неДальше(this.тело, this.голова, (double)75.0F * ((double)1.0F - между((double)(this.стоит - 10) / (double)10.0F, (double)0.0F, (double)1.0F)));
      }

      if (this.былаЦель && Math.hypot(wrap(цYaw - this.былоYaw), цPitch - this.былоPitch) > (double)20.0F) {
         this.моргнутьСейчас(now);
      }

      this.былаЦель = true;
      this.былоYaw = цYaw;
      this.былоPitch = цPitch;
   }

   private static double[] навести(double[] T, double голова, double наклон, double вбокГлаза, double вышеГлаза) {
      double a = -Math.toRadians(голова);
      double b = -Math.toRadians(наклон);
      double x = T[0] * Math.cos(a) + T[2] * Math.sin(a);
      double z0 = -T[0] * Math.sin(a) + T[2] * Math.cos(a);
      double y = T[1] * Math.cos(b) + z0 * Math.sin(b);
      double z = -T[1] * Math.sin(b) + z0 * Math.cos(b);
      double ex = x - вбокГлаза;
      double ey = y - вышеГлаза;
      double ez = Math.max(0.3, z - (double)4.0F);
      return new double[]{Math.toDegrees(Math.atan2(ex, ez)) * (double)1.5F, Math.toDegrees(Math.atan2(ey, Math.hypot(ex, ez))) * (double)1.5F};
   }

   void кадр(long now, double мx, double мy, double cx, double footY, double K, Collection<SkillHover> ветки, Eyes.Кукла кукла) {
      if (this.было == Long.MIN_VALUE) {
         this.было = now;
         this.тикКогда = now;
         this.моргнуть = now + 1800L;
      }

      double dt = Math.min(0.1, (double)(now - this.было) / (double)1000.0F);
      this.было = now;
      double x = (мx - cx) / K;
      double y = (footY - мy) / K;
      double[] T = new double[]{x, y - (double)24.0F, (double)7.0F + 0.8 * Math.hypot(x, y - (double)24.0F - 3.05)};
      double О0 = T[0];
      double О1 = T[1] - 3.05;
      double О2 = Math.max(0.3, T[2] - (double)4.0F);
      double цYaw = Math.toDegrees(Math.atan2(О0, О2));
      double цPitch = Math.toDegrees(Math.atan2(О1, Math.hypot(О0, О2)));
      if (now - this.тикКогда > 1000L) {
         this.тикКогда = now;
      }

      while(now - this.тикКогда >= 50L) {
         this.прошлТело = this.тело;
         this.прошлГолова = this.голова;
         this.прошлНаклон = this.наклон;
         this.тик(цYaw, цPitch, now);
         this.тикКогда += 50L;
      }

      double доля = (double)(now - this.тикКогда) / (double)50.0F;
      this.телоСейчас = this.прошлТело + (this.тело - this.прошлТело) * доля;
      this.головаСейчас = this.прошлГолова + (this.голова - this.прошлГолова) * доля;
      this.наклонСейчас = this.прошлНаклон + (this.наклон - this.прошлНаклон) * доля;
      double шаг = (double)750.0F * dt;
      boolean доехали = true;

      for(int e = 0; e < 2; ++e) {
         double[] ц = навести(T, this.головаСейчас, this.наклонСейчас, (double)(e == 0 ? -1 : 1) * 2.6266666666666665, 3.05);
         ц[0] = между(ц[0], (double)-44.75F, (double)44.75F);

         for(int i = 0; i < 2; ++i) {
            this.зрачки[e][i] = кЦели(this.зрачки[e][i], ц[i], шаг);
            if (this.зрачки[e][i] != ц[i]) {
               доехали = false;
            }
         }
      }

      SkillHover наВетке = null;
      SkillHover чувство = null;

      for(SkillHover h : ветки) {
         if (h.былНад) {
            наВетке = h;
            if (!h.мордочка) {
               чувство = h;
            }
         }
      }

      this.плавание(now, dt, доехали, наВетке != null);
      this.чувства(now, чувство);
      double f1 = сглад(this.удив);
      double f2 = сглад(this.прищ);
      double f3 = сглад(this.рад);
      double убрать = (double)36.0F * f2;
      double верх = (double)6.0F + (double)-8.0F * f1 + убрать * 0.6 + (double)-2.0F * f3;
      double низ = (double)4.0F + (double)-6.0F * f1 + убрать * 0.4 + (double)25.0F * f3;
      double щель = Math.max((double)0.0F, (double)100.0F - верх - низ);
      double м = сглад(this.медл);
      верх += щель * 0.6 * м;
      низ += щель * 0.4 * м;
      double масштаб = (double)1.0F + 0.35 * f1 + 0.21212121212121215 * f3;
      double выше = (double)6.0F * f3;
      double ширина = (double)231.0F * масштаб * ((double)1.0F - 0.65 * сглад(this.щёлк));
      double высота = (double)248.0F * масштаб;
      double край = Math.max((double)0.0F, ((double)320.5F - ширина) / (double)2.0F);

      for(int e = 0; e < 2; ++e) {
         double вбок = между(this.зрачки[e][0] + this.плав[0] * (double)1.5F, (double)-44.75F, (double)44.75F);
         кукла.зрачок[e][0] = (float)между(вбок, -край, край);
         кукла.зрачок[e][1] = (float)(this.зрачки[e][1] + this.плав[1] * (double)1.5F + выше);
      }

      кукла.верх = (float)верх;
      кукла.низ = (float)низ;
      кукла.ширина = (float)ширина;
      кукла.высота = (float)высота;
      кукла.моргание = (float)this.моргание(now);
   }

   private static double сглад(double x) {
      x = между(x, (double)0.0F, (double)1.0F);
      return x * x * ((double)3.0F - (double)2.0F * x);
   }

   private static double промежуток(double среднее) {
      double пол = Math.max((double)1.0F, Math.floor(среднее * (double)20.0F * (double)0.25F + (double)0.5F));
      double тиков = Math.floor(Math.min(-Math.log((double)1.0F - SkillSounds.СЛУЧАЙ.nextDouble()) * среднее * (double)20.0F, среднее * (double)20.0F * (double)5.0F) + (double)0.5F);
      return Math.max(пол, тиков) / (double)20.0F;
   }

   private void плавание(long now, double dt, boolean доехали, boolean наВетке) {
      if (доехали && !this.былиДоехавшими) {
         this.приехалиКогда = now;
      }

      this.былиДоехавшими = доехали;
      double размах = (double)5.0F * (наВетке ? (double)1.0F : 0.35);
      double[] сейчас = new double[]{this.удив, this.прищ, this.рад, this.щёлк, this.медл};
      boolean векиЕдут = false;

      for(int i = 0; i < сейчас.length; ++i) {
         if (!Double.isNaN(this.прошлыеЧувства[0]) && Math.abs(сейчас[i] - this.прошлыеЧувства[i]) > 1.0E-5) {
            векиЕдут = true;
         }
      }

      System.arraycopy(сейчас, 0, this.прошлыеЧувства, 0, сейчас.length);
      boolean можно = размах > (double)0.0F && доехали && !векиЕдут && (double)(now - this.приехалиКогда) / (double)1000.0F >= (double)0.5F;
      if (!можно) {
         this.плавЦель[0] = this.плавЦель[1] = (double)0.0F;
         this.ждётДо = 0L;
      } else if (Math.abs(this.плав[0] - this.плавЦель[0]) < 0.01 && Math.abs(this.плав[1] - this.плавЦель[1]) < 0.01) {
         if (this.ждётДо == 0L) {
            this.ждётДо = now + (long)(промежуток(1.2) * (double)1000.0F);
         }

         if (now >= this.ждётДо) {
            double угол = SkillSounds.СЛУЧАЙ.nextDouble() * (double)2.0F * Math.PI;
            double даль = Math.sqrt(SkillSounds.СЛУЧАЙ.nextDouble()) * размах;
            this.плавЦель[0] = Math.cos(угол) * даль;
            this.плавЦель[1] = Math.sin(угол) * даль * 0.6;
            this.ждётДо = 0L;
         }
      }

      for(int i = 0; i < 2; ++i) {
         this.плав[i] = кЦели(this.плав[i], this.плавЦель[i], (double)40.0F * dt);
      }

   }

   private void моргнутьСейчас(long now) {
      long t = now - this.моргнуть;
      if (t < 0L || !((double)t <= (double)233.0F)) {
         this.моргнуть = now;
         this.двойное = SkillSounds.СЛУЧАЙ.nextDouble() < 0.2;
      }
   }

   private double моргание(long now) {
      long t = now - this.моргнуть;
      if (t < 0L) {
         return (double)0.0F;
      } else if ((double)t > (double)233.0F) {
         if (this.двойное) {
            this.двойное = false;
            this.моргнуть = now + 120L;
         } else {
            this.двойное = SkillSounds.СЛУЧАЙ.nextDouble() < 0.2;
            this.моргнуть = now + 2000L + (long)(SkillSounds.СЛУЧАЙ.nextDouble() * (double)4000.0F);
         }

         return (double)0.0F;
      } else {
         return (double)96.0F * Math.sin(Math.PI * (double)t / (double)233.0F);
      }
   }

   private void чувства(long now, SkillHover b) {
      double dt = this.былоЧувства == Long.MIN_VALUE ? (double)0.0F : (double)Math.min(100L, now - this.былоЧувства) / (double)1000.0F;
      this.былоЧувства = now;
      boolean летят = b != null && (b.конецВсплеска == 0L || now < b.конецВсплеска + 150L);
      double цУдив = (double)0.0F;
      double цПрищ = (double)0.0F;
      double цРад = (double)0.0F;
      double цЩёлк = (double)0.0F;
      if (b != null) {
         switch (b.ветка.id()) {
            case "garden":
               if (летят) {
                  цУдив = (double)1.0F;
               } else {
                  цПрищ = (double)1.0F;
               }
               break;
            case "mine":
               if (!летят && b.естьАлмаз) {
                  цРад = (double)1.0F;
               } else {
                  цУдив = (double)1.0F;
               }
               break;
            case "herd":
               if (b.кормБыл && now >= b.добычаС) {
                  if (b.естьКурица) {
                     цПрищ = (double)1.0F;
                  } else {
                     цРад = (double)1.0F;
                  }
               }
               break;
            case "fight":
               цЩёлк = (double)1.0F;
               цПрищ = (double)0.5F;
               break;
            case "friend":
               цПрищ = (double)0.25F;
         }
      }

      this.удив = к(this.удив, цУдив, dt, 0.12, 0.45);
      this.прищ = к(this.прищ, цПрищ, dt, 0.12, 0.18);
      this.рад = к(this.рад, цРад, dt, 0.2, 0.45);
      this.щёлк = к(this.щёлк, цЩёлк, dt, 0.15, 0.35);
      if (b != null && b.дружба && b.моргНачало != Long.MIN_VALUE && now >= b.моргНачало) {
         double ф = (double)(now - b.моргНачало) / (double)1000.0F % 3.2;
         this.медл = ф < 0.55 ? SkillHover.плавно(ф / 0.55) : (ф < 0.85 ? (double)1.0F : (ф < (double)1.5F ? (double)1.0F - SkillHover.плавно((ф - 0.85) / 0.65) : (double)0.0F));
      } else {
         this.медл = Math.max((double)0.0F, this.медл - dt / 0.3);
      }

   }

   private static double к(double сейчас, double цель, double dt, double выезд, double возврат) {
      return сейчас < цель ? Math.min(цель, сейчас + dt / выезд) : Math.max(цель, сейчас - dt / возврат);
   }
}
