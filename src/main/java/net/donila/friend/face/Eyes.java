package net.donila.friend.face;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.donila.friend.debug.Откуда;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.task.Faint;
import net.donila.friend.task.Gaze;

public final class Eyes {
   private final MobEntity who;
   private final TrackedData<NbtCompound> FACE;
   private boolean головаМоя = true;
   private Кукла кукла;
   private Entity отДелаКто;
   private Vec3d отДелаГде;
   private boolean отДелаЖивая;
   private boolean отДелаГлазами;
   private String откудаВзгляда;
   private String откудаЛица;
   private Vec3d ноги;
   private boolean ногиРабота;
   private int ногиТик = Integer.MIN_VALUE;
   private Vec3d вздрогнулКуда;
   private int вздрогнулТиков = 0;
   private boolean вздрогнулСейчас = false;
   private boolean вздрогнулСрочно = true;
   private boolean вздрогнулГоловой = false;
   private boolean вздрогнулРазгляд = false;
   private Entity стережёт;
   private static final float СНОВА_ДОСТАЁТ = 15.0F;
   private boolean слежкаМимо;
   private boolean делоМимо;
   private Vec3d итогЦель;
   private String итогЧей = "";
   private int цельКто = -1;
   private int отправленКто = -1;
   private int клиентКто = -1;
   private float последнийУгол = Float.MAX_VALUE;
   private Face face;
   private long blinkStarted;
   private Integer blinkKnown;
   private Entity обидчик;
   private Vec3d обидчикГде;
   private int смотретьНаОбидчика;
   private static final int ОГЛЯНУЛСЯ_НА_БЕГУ = 10;
   private static final int ОТПУСТИЛ_НА_БЕГУ = 4;
   private boolean срочно;
   private int отпускаем;
   private int отпускаемВсего;
   private float отправленСонные;
   private float сонныеКлиент;
   static final double СОННЫЕ_С = (double)5.0F;
   static final float СОННЫЕ_ВЕКИ = 40.0F;
   private static final float УСТАЛ_ГОЛОВА = 12.0F;
   private static final float УСТАЛ_ПРЕДЕЛ = 18.0F;
   private static final float НАКЛОН_ВНИЗ = 35.0F;
   static final float ВВЕРХ_НА_ТЕБЯ = 65.0F;
   static final float ВНИЗ_НА_ТЕБЯ = 65.0F;
   static final float ВВЕРХ_НА_НЕБО = 25.0F;
   static final double НЕБО_ДАЛЬШЕ = (double)64.0F;
   private final float[] хвост;
   private double хвостС;
   private float хвостЗа;
   private int выходкаКакаяЗнал;
   private long часыТик;
   private long часыНано;
   private double часыБыло;
   private static final double WATCH_RANGE = (double)32.0F;
   private static final int WATCH_LOG = 100;
   private static final boolean ПИСАТЬ_ВЗГЛЯД = false;
   private Vec3d записаннаяЦель;
   private int пишемТиков;
   private static final float STRAIGHT = 3.0F;
   private static final int ГОЛОВОЙ_ПОСЛЕ_ГЛАЗ = 3;
   private boolean ведёмГолову;
   private int косоТиков;
   private boolean отШеи;
   private Vec3d прошлоеНаправление;
   private int морганийОтВзгляда;
   private static final int ОТ_ВЗГЛЯДА_НЕ_ЧАЩЕ = 20;
   private int отВзглядаЖдать;
   private static final int BLINK_REST = 5;
   private static final int IDLE_FLOOR = 20;
   private int отдыхает;
   private int доСледующего;
   private int двойноеЧерез;
   private int неМоргатьТиков;
   private static final double HOLD_AHEAD = (double)16.0F;
   private static final float ГЛАЗАМ_ЗАПАС = 5.0F;
   private static final int RAMP = 5;
   private static final float TAIL = 20.0F;
   private static final float ХВОСТ_ШАГОВ = 2.5F;
   private int тиковВедём;
   private float скоростьВбок;
   private float скоростьНаклона;
   private float былПоворот;
   private float былНаклон;
   private int былТик;
   private static final double НА_ХОДУ = 0.05;
   private float торможениеСейчас;
   private boolean ставитГолову;
   private boolean наклонЗаведён;
   private float наклонСейчас;
   private boolean зрачкиЗаведены;
   private float зЛХ;
   private float зЛУ;
   private float зПХ;
   private float зПУ;
   private long зрачкиКогда;
   private boolean зрачкиДоехали;
   private long приехалиКогда;
   private boolean размерЗаведён;
   private float ширинаСейчас;
   private float высотаСейчас;
   private long размерКогда;
   private float[] векиСейчас;
   private long векиКогда;
   private boolean векиЕдут;
   private float плавВбок;
   private float плавВвысь;
   private float плавЦельВбок;
   private float плавЦельВвысь;
   private long ждётДо;
   private long плаваниеКогда;
   private int выходкаКакая;
   private int выходкаНомер;
   private int доВыходки;
   private int выходкаИдётТиков;
   private Float выходкаДержит;
   private boolean выходкаОтДела;
   private Integer выходкаЗнал;
   private double выходкаНачалась;
   private final float[] выходкаСейчас;
   private boolean выходкаРеплики;
   private int ждётКакая;
   private float ждётДержит;
   private boolean ждётРеплики;
   private long ждётС;
   private boolean состояние;
   private boolean злится;
   private int бойЛицо;
   private long бойДо;
   private static final float БОЙ_ДЕРЖИТ = 1.0F;
   private long обязательноеДо;

   public Eyes(MobEntity who, TrackedData<NbtCompound> ключ) {
      this.face = Face.CALM;
      this.blinkStarted = 0L;
      this.blinkKnown = null;
      this.смотретьНаОбидчика = 0;
      this.срочно = false;
      this.отпускаем = 0;
      this.отпускаемВсего = 1;
      this.отправленСонные = -1.0F;
      this.хвост = new float[12];
      this.хвостС = (double)-1.0F;
      this.хвостЗа = 0.2F;
      this.выходкаКакаяЗнал = 0;
      this.часыТик = Long.MIN_VALUE;
      this.ведёмГолову = false;
      this.косоТиков = 0;
      this.отШеи = false;
      this.прошлоеНаправление = null;
      this.морганийОтВзгляда = 0;
      this.отВзглядаЖдать = 0;
      this.отдыхает = 0;
      this.доСледующего = -1;
      this.двойноеЧерез = 0;
      this.неМоргатьТиков = 0;
      this.тиковВедём = 0;
      this.скоростьВбок = 1.0F;
      this.скоростьНаклона = 1.0F;
      this.былТик = Integer.MIN_VALUE;
      this.торможениеСейчас = 1.0F;
      this.ставитГолову = false;
      this.наклонЗаведён = false;
      this.зрачкиЗаведены = false;
      this.зрачкиДоехали = true;
      this.приехалиКогда = 0L;
      this.размерЗаведён = false;
      this.векиСейчас = null;
      this.векиЕдут = false;
      this.ждётДо = 0L;
      this.плаваниеКогда = 0L;
      this.выходкаКакая = 0;
      this.выходкаНомер = 0;
      this.доВыходки = -1;
      this.выходкаИдётТиков = 0;
      this.выходкаДержит = null;
      this.выходкаОтДела = false;
      this.выходкаЗнал = null;
      this.выходкаНачалась = (double)-1.0F;
      this.выходкаСейчас = new float[12];
      this.ждётКакая = 0;
      this.ждётДержит = -1.0F;
      this.бойЛицо = 0;
      this.бойДо = -4611686018427387904L;
      this.обязательноеДо = -4611686018427387904L;
      this.who = who;
      this.FACE = ключ;
   }

   public Eyes головаСвоя(boolean своя) {
      this.головаМоя = своя;
      return this;
   }

   public void кукла(Кукла кукла) {
      this.кукла = кукла;
   }

   public String откудаВзгляда() {
      return this.откудаВзгляда;
   }

   public String откудаЛица() {
      return this.откудаЛица;
   }

   public void откудаЛица(String где) {
      this.откудаЛица = где;
   }

   public void смотреть(Entity кто) {
      if (!this.дуется(кто)) {
         this.откудаВзгляда = Откуда.где();
         this.отДелаКто = кто;
         this.отДелаГде = null;
         this.отДелаЖивая = кто instanceof LivingEntity;
         this.отДелаГлазами = false;
      }
   }

   public void смотреть(Vec3d куда, boolean живая) {
      if (!this.наТого(куда)) {
         this.откудаВзгляда = Откуда.где();
         this.отДелаКто = null;
         this.отДелаГде = куда;
         this.отДелаЖивая = живая;
         this.отДелаГлазами = false;
      }
   }

   private boolean дуется(Entity кто) {
      MobEntity var3 = this.who;
      boolean var10000;
      if (var3 instanceof BoryaEntity боря) {
         if (боря.дуетсяНа(кто) && !боря.фразаТебе()) {
            var10000 = true;
            return var10000;
         }
      }

      var10000 = false;
      return var10000;
   }

   private boolean наТого(Vec3d куда) {
      if (куда != null) {
         MobEntity var3 = this.who;
         if (var3 instanceof BoryaEntity) {
            BoryaEntity боря = (BoryaEntity)var3;
            if (!боря.фразаТебе()) {
               PlayerEntity на = боря.дуетсяНаКого();
               return на != null && на.getEyePos().squaredDistanceTo(куда) < (double)2.25F;
            }
         }
      }

      return false;
   }

   public void глянуть(Vec3d куда) {
      if (!this.наТого(куда)) {
         this.смотреть(куда, false);
         this.отДелаГлазами = true;
         if (this.вздрогнулТиков <= 0 || !this.вздрогнулГоловой) {
            this.ведёмГолову = false;
            this.косоТиков = 0;
         }

      }
   }

   public void ноги(Vec3d куда, boolean работа) {
      this.ноги = куда;
      this.ногиРабота = работа;
      this.ногиТик = this.who.age;
   }

   private Vec3d ногиСейчас(boolean работа) {
      return this.ноги != null && this.ногиРабота == работа && this.who.age - this.ногиТик <= 1 ? this.ноги : null;
   }

   public void вздрогнуть(Vec3d куда, int тиков) {
      this.вздрогнулКуда = куда;
      this.вздрогнулТиков = Math.max(0, тиков);
      this.вздрогнулСрочно = true;
      this.вздрогнулГоловой = false;
      this.вздрогнулРазгляд = false;
   }

   public void оглянуться(Vec3d куда, int тиков) {
      if (!this.наТого(куда)) {
         this.вздрогнулКуда = куда;
         this.вздрогнулТиков = Math.max(0, тиков);
         this.вздрогнулСрочно = false;
         this.вздрогнулГоловой = false;
         this.вздрогнулРазгляд = false;
      }
   }

   public void глядетьГоловой(Vec3d куда, int тиков) {
      if (!this.наТого(куда)) {
         this.оглянуться(куда, тиков);
         this.вздрогнулГоловой = true;
      }
   }

   public void разглядывать(Vec3d куда, int тиков) {
      if (!this.наТого(куда)) {
         this.глядетьГоловой(куда, тиков);
         this.вздрогнулРазгляд = true;
      }
   }

   public boolean оглядывается() {
      return this.вздрогнулТиков > 0;
   }

   public Vec3d кудаОглядывается() {
      return this.вздрогнулТиков > 0 ? this.вздрогнулКуда : null;
   }

   public void стеречь(Entity кого) {
      this.стережёт = кого;
   }

   public Entity стережёт() {
      return this.стережёт;
   }

   private boolean наХодуНеДовернуть(Vec3d точка, boolean былоМимо) {
      if (!Gaze.ТЕЛО_У_НОГ) {
         return false;
      } else {
         MobEntity var4 = this.who;
         if (var4 instanceof WalkerEntity) {
            WalkerEntity ходок = (WalkerEntity)var4;
            if (ходок.ногиВедутТело()) {
               double dx = точка.x - this.who.getX();
               double dz = точка.z - this.who.getZ();
               if (dx * dx + dz * dz < 1.0E-4) {
                  return false;
               }

               float кЦели = (float)(MathHelper.atan2(dz, dx) * (180D / Math.PI)) - 90.0F;
               float предел = (float)this.who.getMaxHeadRotation() - (былоМимо ? 15.0F : 0.0F);
               return Math.abs(MathHelper.wrapDegrees(кЦели - this.who.bodyYaw)) > предел;
            }
         }

         return false;
      }
   }

   private boolean наХодуНеДовернутьКакБыло(Entity злой) {
      double dx = this.who.getX() - this.who.prevX;
      double dz = this.who.getZ() - this.who.prevZ;
      if (Math.hypot(dx, dz) <= 0.05) {
         return false;
      } else {
         float курс = (float)(MathHelper.atan2(dz, dx) * (180D / Math.PI)) - 90.0F;
         float кЗлому = (float)(MathHelper.atan2(злой.getZ() - this.who.getZ(), злой.getX() - this.who.getX()) * (180D / Math.PI)) - 90.0F;
         return Math.abs(MathHelper.wrapDegrees(кЗлому - курс)) > (float)this.who.getMaxHeadRotation();
      }
   }

   public String итогМимо() {
      return this.делоМимо ? "цель дела головой не достать" : (this.слежкаМимо ? "злого головой не достать" : "");
   }

   public Vec3d итогЦель() {
      return this.итогЦель;
   }

   public String итогЧей() {
      return this.итогЧей;
   }

   public Vec3d точка() {
      return this.отДелаКто == null ? this.отДелаГде : null;
   }

   public Entity кто() {
      return this.отДелаКто;
   }

   public boolean глазами() {
      return this.отДелаГлазами;
   }

   public boolean ведётГолову() {
      return this.ведёмГолову;
   }

   public int цельКто() {
      return this.клиентКто;
   }

   public void отпустить() {
      this.откудаВзгляда = Откуда.где();
      this.отДелаКто = null;
      this.отДелаГде = null;
      this.отДелаГлазами = false;
      this.последнийУгол = Float.MAX_VALUE;
   }

   public boolean наЦели() {
      if (this.куданибудь() != null && !this.ведёмГолову) {
         return this.последнийУгол <= this.ходЗрачков();
      } else {
         return false;
      }
   }

   public float ходЗрачков() {
      return Math.min(FacePanel.squint(), this.face.pupilReach());
   }

   private static Vec3d голова(Entity кто) {
      Vec3d глаза = кто.getEyePos();
      if (!(кто instanceof AnimalEntity)) {
         return глаза;
      } else {
         double поворот = Math.toRadians((double)кто.getHeadYaw());
         double вперёд = (double)кто.getWidth() * 0.6;
         return глаза.add(-Math.sin(поворот) * вперёд, (double)0.0F, Math.cos(поворот) * вперёд);
      }
   }

   private Vec3d куданибудь() {
      if (this.отДелаКто != null) {
         if (!this.отДелаКто.isRemoved() && this.отДелаКто.getWorld() == this.who.getWorld()) {
            return голова(this.отДелаКто);
         }

         this.отДелаКто = null;
      }

      return this.отДелаГде;
   }

   public static NbtCompound начало() {
      return Face.CALM.save();
   }

   public void tick() {
      if (this.who.getWorld().isClient) {
         if (this.выходкаЗнал == null) {
            this.разобратьЛицо();
         }

      } else {
         Vec3d цель = null;
         boolean живая = false;
         this.цельКто = -1;
         this.срочно = false;
         if (this.смотретьНаОбидчика > 0) {
            --this.смотретьНаОбидчика;
            Vec3d куда = this.кудаОбидчик();
            if (куда != null) {
               цель = куда;
               живая = this.обидчик != null;
               this.цельКто = this.обидчик != null ? this.обидчик.getId() : -1;
               this.срочно = true;
               if (this.смотретьНаОбидчика == 0) {
                  this.отпускаемВсего = Math.max(1, Math.round(FacePanel.face().hurtBack() * 20.0F));
                  MobEntity var6 = this.who;
                  if (var6 instanceof BoryaEntity) {
                     BoryaEntity боря = (BoryaEntity)var6;
                     if (боря.бежитОтЗлого()) {
                        this.отпускаемВсего = Math.min(this.отпускаемВсего, 4);
                     }
                  }

                  this.отпускаем = this.отпускаемВсего;
               }
            } else {
               this.смотретьНаОбидчика = 0;
               this.отпускаем = 0;
            }
         } else {
            label286: {
               label285: {
                  if (this.отпускаем > 0 && this.вздрогнулТиков > 0) {
                     if (this.вздрогнулГоловой) {
                        break label285;
                     }

                     MobEntity откуда = this.who;
                     if (откуда instanceof BoryaEntity) {
                        BoryaEntity боря = (BoryaEntity)откуда;
                        if (боря.фразаТебе()) {
                           break label285;
                        }
                     }
                  }

                  if (this.отпускаем > 0) {
                     --this.отпускаем;
                     Vec3d откуда = this.кудаОбидчик();
                     if (откуда != null) {
                        float доля = сглад(1.0F - (float)this.отпускаем / (float)this.отпускаемВсего);
                        цель = откуда.lerp(this.прямоПередСобой(), (double)доля);
                        живая = false;
                     } else {
                        this.отпускаем = 0;
                     }
                  }
                  break label286;
               }

               this.отпускаем = 0;
            }
         }

         this.вздрогнулСейчас = false;
         if (this.вздрогнулТиков > 0) {
            --this.вздрогнулТиков;
            if (цель == null && this.вздрогнулКуда != null) {
               цель = this.вздрогнулКуда;
               живая = false;
               this.срочно = this.вздрогнулСрочно;
               this.вздрогнулСейчас = true;
            }
         }

         boolean отНог = false;
         Vec3d работа = this.ногиСейчас(true);
         if (цель == null && работа != null) {
            цель = работа;
            живая = false;
            отНог = true;
         }

         boolean отСлежки = false;
         boolean злойМимо = false;
         if (цель == null && this.стережёт != null) {
            if (!this.стережёт.isRemoved() && this.стережёт.getWorld() == this.who.getWorld()) {
               if (!(злойМимо = Gaze.ТЕЛО_У_НОГ ? this.наХодуНеДовернуть(голова(this.стережёт), this.слежкаМимо) : this.наХодуНеДовернутьКакБыло(this.стережёт))) {
                  цель = голова(this.стережёт);
                  this.цельКто = this.стережёт.getId();
                  живая = true;
                  отСлежки = true;
               }
            } else {
               this.стережёт = null;
            }
         }

         this.слежкаМимо = злойМимо;
         boolean отДелаЦель = false;
         boolean цельДелаМимо = false;
         Vec3d отДелаКуда = цель == null ? this.куданибудь() : null;
         if (отДелаКуда != null && !(цельДелаМимо = this.наХодуНеДовернуть(отДелаКуда, this.делоМимо))) {
            цель = отДелаКуда;
            this.цельКто = this.отДелаКто != null ? this.отДелаКто.getId() : -1;
            живая = this.отДелаЖивая;
            отДелаЦель = true;
         }

         this.делоМимо = цельДелаМимо;
         Vec3d дорога = this.ногиСейчас(false);
         if (дорога != null && this.устал()) {
            дорога = new Vec3d(дорога.x, this.who.getY(), дорога.z);
         }

         if (цель == null && дорога != null) {
            цель = дорога;
            живая = false;
            отНог = true;
         }

         this.отШеи = отНог;
         Vec3d отУказки = EyeWand.target(this.who.getWorld());
         if (цель == null && отУказки != null) {
            цель = отУказки;
            живая = EyeWand.alive();
         }

         if (цель == null && FacePanel.watchPlayer()) {
            PlayerEntity рядом = this.who.getWorld().getClosestPlayer(this.who, (double)32.0F);
            if (рядом != null) {
               цель = рядом.getEyePos();
               this.цельКто = рядом.getId();
               живая = true;
            }
         }

         if (отУказки == null) {
            this.записаннаяЦель = null;
         }

         boolean передСобой = false;
         if (цель == null && !this.головаМоя && this.who.isAlive() && !this.who.isSleeping()) {
            цель = this.устал() ? this.подНоги() : this.прямоПередСобой();
            живая = false;
            передСобой = true;
         }

         this.итогЦель = цель;
         this.итогЧей = цель == null ? "" : (передСобой ? (this.устал() ? "под ноги, устал" : "перед собой") : (this.вздрогнулСейчас ? "вздрогнул" : (работа != null && цель == работа ? "руки" : (отСлежки ? "слежка за злым" : (отДелаЦель ? "дело" : (дорога != null && цель == дорога ? "дорога" : (отУказки != null && цель == отУказки ? "указка" : (this.смотретьНаОбидчика <= 0 && this.отпускаем <= 0 ? "игрок рядом" : "обидчик"))))))));
         this.вестиМоргание(передСобой ? null : цель);
         this.вестиВыходки();
         Face wanted = FacePanel.face().withBlink((int)(FacePanel.blinkStamp() + (long)this.морганийОтВзгляда));
         wanted = this.выходкаДержит != null ? wanted.withTrick(this.выходкаКакая, this.выходкаНомер, this.выходкаДержит) : wanted.withTrick(this.выходкаКакая, this.выходкаНомер);
         boolean изЗаУдара = this.смотретьНаОбидчика > 0 || this.отпускаем > 0;
         boolean отДела = this.куданибудь() != null;
         boolean голову = цель != null && (изЗаУдара || this.вздрогнулСейчас || отДела || отНог || отСлежки || передСобой || this.головаМоя && FacePanel.turnHead());
         if (голову) {
            this.вестиГолову(цель, wanted);
         } else if (цель != null) {
            float[] углы = this.углыОтГлаз(цель, this.who.getPitch(), wanted);
            this.последнийУгол = Math.max(Math.abs(углы[0]), Math.abs(углы[1]));
            this.ведёмГолову = false;
         }

         if (!голову && this.головаМоя) {
            this.ведёмГолову = false;
            this.косоТиков = 0;
            this.наклонЗаведён = false;
            this.who.setPitch(0.0F);
            this.who.prevPitch = 0.0F;
            this.who.setHeadYaw(this.who.bodyYaw);
            this.who.prevHeadYaw = this.who.bodyYaw;
         }

         if (цель != null) {
            wanted = wanted.looking(цель, живая);
            this.записать(цель, wanted);
         }

         float сонные = this.сонныеВеки();
         wanted = wanted.withUpperLidsPlus(сонные);
         if (this.глазаЗакрыты()) {
            wanted = wanted.withTrick(0, this.выходкаНомер).withUpperLids(100.0F);
         }

         if (!wanted.equals(this.face) || this.цельКто != this.отправленКто || сонные != this.отправленСонные) {
            NbtCompound свёрток = wanted.save();
            свёрток.putInt("кто", this.цельКто);
            свёрток.putFloat("сонные", сонные);
            this.отправленСонные = сонные;
            this.who.getDataTracker().set(this.FACE, свёрток);
            this.отправленКто = this.цельКто;
            this.face = wanted;
         }

      }
   }

   public void наБегу() {
      this.смотретьНаОбидчика = Math.min(this.смотретьНаОбидчика, 10);
      if (this.смотретьНаОбидчика == 0 && this.отпускаем > 4) {
         float прошло = 1.0F - (float)this.отпускаем / (float)this.отпускаемВсего;
         this.отпускаем = 4;
         this.отпускаемВсего = Math.max(this.отпускаем, Math.round((float)this.отпускаем / Math.max(0.01F, 1.0F - прошло)));
      }

   }

   private Vec3d подНоги() {
      double поворот = Math.toRadians((double)this.who.bodyYaw);
      return new Vec3d(this.who.getX() - Math.sin(поворот) * (double)2.0F, this.who.getY(), this.who.getZ() + Math.cos(поворот) * (double)2.0F);
   }

   private float сонныеВеки() {
      MobEntity var2 = this.who;
      if (var2 instanceof BoryaEntity боря) {
         double сил = боря.meters().value("энергия");
         if (сил >= (double)5.0F) {
            return 0.0F;
         } else {
            double доля = ((double)5.0F - Math.max(сил, (double)1.0F)) / (double)4.0F;
            return (float)Math.round(доля * (double)40.0F);
         }
      } else {
         return 0.0F;
      }
   }

   public float сонные() {
      return this.отправленСонные < 0.0F ? 0.0F : this.отправленСонные;
   }

   public boolean глазаЗакрыты() {
      boolean var10000;
      if (!this.who.isSleeping()) {
         label29: {
            MobEntity var2 = this.who;
            if (var2 instanceof BoryaEntity) {
               BoryaEntity боря = (BoryaEntity)var2;
               if (Faint.лежит(боря) || боря.погиб()) {
                  break label29;
               }
            }

            var10000 = false;
            return var10000;
         }
      }

      var10000 = true;
      return var10000;
   }

   private boolean устал() {
      MobEntity var2 = this.who;
      boolean var10000;
      if (var2 instanceof BoryaEntity боря) {
         if (Tiredness.устал(боря)) {
            var10000 = true;
            return var10000;
         }
      }

      var10000 = false;
      return var10000;
   }

   private float пределНаклона() {
      float предел = FacePanel.pitchLimit();
      if (this.ногиСейчас(true) != null) {
         return Math.max(предел, 35.0F);
      } else if (this.вздрогнулСейчас && this.вздрогнулРазгляд) {
         return Math.max(предел, 35.0F);
      } else {
         return this.устал() ? Math.max(предел, 18.0F) : предел;
      }
   }

   private float пределВверх(Vec3d цель, float предел) {
      if (this.отДелаКто instanceof PlayerEntity) {
         return Math.max(предел, 65.0F);
      } else if (this.вздрогнулСейчас && this.вздрогнулРазгляд) {
         return Math.max(предел, 65.0F);
      } else if (цель.y > this.who.getEyeY() && цель.squaredDistanceTo(this.who.getEyePos()) > (double)4096.0F) {
         return Math.max(предел, 25.0F);
      } else {
         for(PlayerEntity ты : this.who.getWorld().getPlayers()) {
            if (ты.getEyePos().squaredDistanceTo(цель) < (double)1.0F) {
               return Math.max(предел, 65.0F);
            }
         }

         return предел;
      }
   }

   private float пределВниз(Vec3d цель, float предел) {
      for(PlayerEntity ты : this.who.getWorld().getPlayers()) {
         if (ты.getEyePos().squaredDistanceTo(цель) < (double)1.0F) {
            return Math.max(предел, 65.0F);
         }
      }

      return предел;
   }

   private Vec3d прямоПередСобой() {
      double поворот = Math.toRadians((double)this.who.bodyYaw);
      return new Vec3d(this.who.getX() - Math.sin(поворот) * (double)16.0F, this.who.getY() + 1.501, this.who.getZ() + Math.cos(поворот) * (double)16.0F);
   }

   private static float сглад(float x) {
      x = Math.max(0.0F, Math.min(1.0F, x));
      return x * x * (3.0F - 2.0F * x);
   }

   private Vec3d кудаОбидчик() {
      if (this.обидчик != null) {
         if (!this.обидчик.isRemoved() && this.обидчик.getWorld() == this.who.getWorld()) {
            return this.обидчик.getEyePos();
         }

         this.обидчик = null;
      }

      return this.обидчикГде;
   }

   public void ударили(DamageSource откуда) {
      this.выходкаКакая = 5;
      ++this.выходкаНомер;
      this.выходкаИдётТиков = 0;
      this.выходкаДержит = null;
      this.выходкаОтДела = false;
      this.выходкаРеплики = false;
      this.завестиВыходки(FacePanel.trickEvery());
      this.обидчик = откуда.getAttacker();
      this.обидчикГде = this.обидчик == null ? откуда.getPosition() : null;
      this.смотретьНаОбидчика = Math.max(1, Math.round(FacePanel.hurtLook() * 20.0F));
      MobEntity var3 = this.who;
      if (var3 instanceof BoryaEntity боря) {
         if (боря.бежитОтЗлого()) {
            this.смотретьНаОбидчика = Math.min(this.смотретьНаОбидчика, 10);
         }
      }

      this.отпускаем = 0;
   }

   public void число(TrackedData<?> ключ) {
      if (this.FACE.equals(ключ)) {
         this.разобратьЛицо();
      }

   }

   public void числа(List<DataTracker.SerializedEntry<?>> список) {
      for(DataTracker.SerializedEntry<?> ч : список) {
         if (ч.comp_1115() == this.FACE.comp_2327()) {
            this.разобратьЛицо();
            return;
         }
      }

   }

   private void разобратьЛицо() {
      NbtCompound свёрток = (NbtCompound)this.who.getDataTracker().get(this.FACE);
      this.face = Face.load(свёрток);
      this.клиентКто = свёрток.contains("кто") ? свёрток.getInt("кто") : -1;
      this.сонныеКлиент = свёрток.getFloat("сонные");
      if (this.blinkKnown == null) {
         this.blinkKnown = this.face.blink();
      } else if (this.blinkKnown != this.face.blink()) {
         this.blinkKnown = this.face.blink();
         this.blinkStarted = System.nanoTime();
      }

      if (this.выходкаЗнал == null) {
         this.выходкаЗнал = this.face.trickId();
         if (this.face.trick() != 0) {
            this.выходкаНачалась = this.часы();
         }
      } else if (this.выходкаЗнал != this.face.trickId()) {
         this.выходкаЗнал = this.face.trickId();
         this.выходкаНачалась = this.часы();
         this.хвостом(this.face.trick());
      } else if (this.face.trick() == 0 && this.выходкаКакаяЗнал != 0) {
         this.хвостом(0);
      }

      this.выходкаКакаяЗнал = this.face.trick();
   }

   private void хвостом(int новая) {
      boolean есть = false;

      for(int i = 0; i < 12; ++i) {
         this.хвост[i] = this.выходкаСейчас[i];
         есть |= this.хвост[i] != 0.0F;
      }

      this.хвостС = есть ? this.часы() : (double)-1.0F;
      this.хвостЗа = Trick.сменаЗа(новая);
   }

   private double часы() {
      long тик = this.who.getWorld().getTime();
      long нано = System.nanoTime();
      if (тик != this.часыТик) {
         this.часыТик = тик;
         this.часыНано = нано;
      }

      double доля = Math.min((double)1.0F, (double)(нано - this.часыНано) / (double)5.0E7F);
      double сейчас = Math.max(this.часыБыло, ((double)тик + доля) / (double)20.0F);
      this.часыБыло = сейчас;
      return сейчас;
   }

   private void вестиГолову(Vec3d цель, Face лицо) {
      if (!this.наклонЗаведён) {
         this.наклонСейчас = this.who.getPitch();
         this.наклонЗаведён = true;
      }

      float[] углы = this.углыОтГлаз(цель, this.наклонСейчас, лицо);
      float предел = this.пределНаклона();
      float вверх = this.пределВверх(цель, предел);
      float вниз = this.пределВниз(цель, предел);
      float цельНаклона = MathHelper.clamp(this.наклонСейчас - углы[1], -вверх, вниз);
      float остатокНаклона = this.наклонСейчас - цельНаклона;
      float угол = Math.max(Math.abs(углы[0]), Math.abs(остатокНаклона));
      this.последнийУгол = угол;
      boolean головой = this.вздрогнулСейчас && this.вздрогнулГоловой;
      boolean чутьЧуть = this.отДелаГлазами && !this.делоМимо && !this.срочно && !головой;
      float лишнееВбок = 0.0F;
      float лишнееВвысь = 0.0F;
      if (чутьЧуть) {
         float хватает = Math.max(0.0F, Math.min(FacePanel.squint(), лицо.pupilReach()) - 5.0F);
         лишнееВбок = Math.max(0.0F, Math.abs(углы[0]) - хватает) * Math.signum(углы[0]);
         float надоВвысь = Math.max(0.0F, Math.abs(углы[1]) - хватает) * Math.signum(углы[1]);
         float можноНаклон = MathHelper.clamp(this.наклонСейчас - надоВвысь, -вверх, вниз);
         лишнееВвысь = this.наклонСейчас - можноНаклон;
         цельНаклона = можноНаклон;
         if (Math.max(Math.abs(лишнееВбок), Math.abs(лишнееВвысь)) > 3.0F) {
            ++this.косоТиков;
            if (this.косоТиков >= тиковГлазам(угол, лицо)) {
               this.ведёмГолову = true;
            }
         } else {
            this.косоТиков = 0;
            this.ведёмГолову = false;
         }
      }

      if (!чутьЧуть) {
         if (угол > Math.min(FacePanel.squint(), лицо.pupilReach())) {
            ++this.косоТиков;
            if (this.срочно || this.косоТиков >= тиковГлазам(угол, лицо)) {
               this.ведёмГолову = true;
            }
         } else if (угол > 3.0F) {
            ++this.косоТиков;
            if (this.срочно || this.косоТиков >= (головой ? 3 : Math.round(FacePanel.patience() * 20.0F))) {
               this.ведёмГолову = true;
            }
         } else {
            this.косоТиков = 0;
         }
      }

      if (!чутьЧуть && this.ведёмГолову && угол <= 3.0F) {
         this.ведёмГолову = false;
         this.косоТиков = 0;
      }

      Vec3d куда = !this.ведёмГолову ? this.кудаСмотрит() : (чутьЧуть ? this.вбокНа(лишнееВбок) : цель);
      this.считатьСкорость(чутьЧуть ? лишнееВбок : углы[0], чутьЧуть ? лишнееВвысь : остатокНаклона);
      this.неРезчеРазгона(куда, this.ведёмГолову ? цельНаклона : this.наклонСейчас);
      this.ставитГолову = true;

      try {
         Gaze.at(this.who, куда);
      } finally {
         this.ставитГолову = false;
      }

      if (this.устал() && !this.who.isSleeping()) {
         this.наклонСейчас = кЦелиУгол(this.наклонСейчас, Math.max(this.ведёмГолову ? цельНаклона : this.наклонСейчас, 12.0F), Math.max(this.скоростьНаклона, 2.0F));
      } else {
         this.наклонСейчас = кЦелиУгол(this.наклонСейчас, this.ведёмГолову ? цельНаклона : this.наклонСейчас, this.скоростьНаклона);
      }

      this.who.setPitch(this.наклонСейчас);
   }

   private float[] углыОтГлаз(Vec3d цель, float наклон, Face лицо) {
      Vec3d стержень = new Vec3d(this.who.getX(), this.who.getY() + 1.501, this.who.getZ());
      float[] углы = Aim.pupil(стержень.x, стержень.y, стержень.z, цель.x, цель.y, цель.z, this.who.getHeadYaw(), наклон, 1.0F);
      if (!this.отШеи) {
         углы[1] -= Aim.ниже(цель.distanceTo(стержень), лицо.eyeSideY(true));
      }

      return углы;
   }

   public void неМоргать(int тиков) {
      this.неМоргатьТиков = Math.max(0, тиков);
      this.двойноеЧерез = 0;
   }

   public void моргнутьСейчас() {
      this.неМоргатьТиков = 0;
      this.моргнуть(false, "по реплике");
   }

   private void вестиМоргание(Vec3d цель) {
      if (this.отдыхает > 0) {
         --this.отдыхает;
      }

      if (this.отВзглядаЖдать > 0) {
         --this.отВзглядаЖдать;
      }

      boolean резко = this.резкийПеревод(цель);
      if (this.неМоргатьТиков > 0) {
         --this.неМоргатьТиков;
      } else if (this.двойноеЧерез > 0) {
         --this.двойноеЧерез;
         if (this.двойноеЧерез == 0) {
            this.моргнуть(false, "сдвоенное");
         }

      } else if (резко && this.отВзглядаЖдать <= 0) {
         this.моргнуть(false, "перевод взгляда");
      } else {
         float среднее = FacePanel.blinkEvery();
         if (среднее <= 0.0F) {
            this.доСледующего = -1;
         } else if (this.доСледующего < 0) {
            this.завестиЧасы();
         } else if (this.доСледующего > 0) {
            --this.доСледующего;
         } else {
            this.моргнуть(true, "по времени");
         }
      }
   }

   private void моргнуть(boolean сдвоенное, String отчего) {
      ++this.морганийОтВзгляда;
      this.отдыхает = 5;
      this.отВзглядаЖдать = 20;
      this.завестиЧасы();
      if (сдвоенное && this.who.getRandom().nextFloat() * 100.0F < FacePanel.doubleBlink()) {
         this.двойноеЧерез = 5;
      }

   }

   private void завестиЧасы() {
      this.доСледующего = Blink.gap(this.who.getRandom().nextDouble(), FacePanel.blinkEvery(), 20);
   }

   private boolean резкийПеревод(Vec3d цель) {
      if (цель == null) {
         this.прошлоеНаправление = null;
         return false;
      } else {
         Vec3d теперь = цель.subtract(this.who.getX(), this.who.getY() + 1.501, this.who.getZ());
         Vec3d было = this.прошлоеНаправление;
         this.прошлоеНаправление = теперь;
         if (было != null && this.отдыхает <= 0 && !(FacePanel.blinkOnTurn() <= 0.0F)) {
            float поворот = Aim.between(было.x, было.y, было.z, теперь.x, теперь.y, теперь.z);
            return поворот >= FacePanel.blinkOnTurn();
         } else {
            return false;
         }
      }
   }

   private Vec3d кудаСмотрит() {
      double поворот = Math.toRadians((double)this.who.getHeadYaw());
      double наклон = Math.toRadians((double)this.наклонСейчас);
      double вдаль = Math.cos(наклон);
      return new Vec3d(this.who.getX() - Math.sin(поворот) * вдаль * (double)16.0F, this.who.getY() + 1.501 - Math.sin(наклон) * (double)16.0F, this.who.getZ() + Math.cos(поворот) * вдаль * (double)16.0F);
   }

   private Vec3d вбокНа(float лишнее) {
      double поворот = Math.toRadians((double)(this.who.getHeadYaw() - лишнее));
      return new Vec3d(this.who.getX() - Math.sin(поворот) * (double)16.0F, this.who.getY() + 1.501, this.who.getZ() + Math.cos(поворот) * (double)16.0F);
   }

   private void записать(Vec3d цель, Face лицо) {
   }

   private static String округлить(double з) {
      return String.format(Locale.ROOT, "%.1f", з);
   }

   private void считатьСкорость(float вбок, float наклон) {
      if (!this.ведёмГолову) {
         this.тиковВедём = 0;
         this.торможениеСейчас = 1.0F;
         this.скоростьВбок = FacePanel.headSpeed();
         this.скоростьНаклона = FacePanel.headSpeed();
      } else {
         ++this.тиковВедём;
         float дальше = Math.max(Math.abs(вбок), Math.abs(наклон));
         float разгон = this.срочно ? 1.0F : Math.min(1.0F, (float)this.тиковВедём / 5.0F);
         float хвост = Math.max(20.0F, FacePanel.headSpeed() * 2.5F);
         float торможение = Math.min(1.0F, дальше / хвост);
         this.торможениеСейчас = торможение;
         float общая = FacePanel.headSpeed() * разгон * торможение;
         if (дальше < 0.001F) {
            this.скоростьВбок = общая;
            this.скоростьНаклона = общая;
         } else {
            this.скоростьВбок = Math.max(1.0F, общая * Math.abs(вбок) / дальше);
            this.скоростьНаклона = Math.max(1.0F, общая * Math.abs(наклон) / дальше);
         }
      }
   }

   private void неРезчеРазгона(Vec3d куда, float наклонЦель) {
      float поворот = this.who.getHeadYaw();
      boolean подряд = this.былТик == this.who.age - 1;
      float шёлВбок = подряд ? MathHelper.wrapDegrees(поворот - this.былПоворот) : 0.0F;
      float шёлНаклоном = подряд ? this.наклонСейчас - this.былНаклон : 0.0F;
      this.былПоворот = поворот;
      this.былНаклон = this.наклонСейчас;
      this.былТик = this.who.age;
      if (!this.срочно && !(Math.hypot(this.who.getX() - this.who.prevX, this.who.getZ() - this.who.prevZ) > 0.05)) {
         float прибавка = FacePanel.headSpeed() / 5.0F * Math.max(0.2F, this.торможениеСейчас);
         double dx = куда.x - this.who.getX();
         double dz = куда.z - this.who.getZ();
         float надоВбок = dx * dx + dz * dz < 1.0E-6 ? 0.0F : MathHelper.wrapDegrees((float)(MathHelper.atan2(dz, dx) * (180D / Math.PI)) - 90.0F - поворот);
         float надоНаклоном = наклонЦель - this.наклонСейчас;
         this.скоростьВбок = Math.min(this.скоростьВбок, Math.max(1.0F, Math.signum(надоВбок) * шёлВбок + прибавка));
         this.скоростьНаклона = Math.min(this.скоростьНаклона, Math.max(1.0F, Math.signum(надоНаклоном) * шёлНаклоном + прибавка));
      }
   }

   public int getHeadRotSpeed() {
      return Math.max(1, Math.round(this.скоростьВбок));
   }

   public boolean ставитГолову() {
      return this.ставитГолову;
   }

   private static float кЦелиУгол(float откуда, float куда, float шаг) {
      float разница = MathHelper.wrapDegrees(куда - откуда);
      return Math.abs(разница) <= шаг ? куда : откуда + Math.copySign(шаг, разница);
   }

   private static int тиковГлазам(float угол, Face лицо) {
      float ехать = Math.min(Math.abs(угол), лицо.pupilReach());
      float секунд = ехать / Math.max(лицо.eyeSpeed(), 1.0F);
      return Math.max(2, Math.round(секунд * 20.0F) + 2);
   }

   public int getMaxHeadYRot() {
      return Math.max(1, Math.round(FacePanel.headLimit()));
   }

   public void вестиЗрачки(float лх, float лу, float пх, float пу, float скорость, float размах) {
      if (this.кукла == null) {
         long сейчас = System.nanoTime();
         if (this.зрачкиЗаведены && !(скорость <= 0.0F)) {
            float прошло = (float)(сейчас - this.зрачкиКогда) / 1.0E9F;
            this.зрачкиКогда = сейчас;
            if (!(прошло <= 0.0F) && !(прошло > 0.5F)) {
               float шаг = скорость * Math.max(размах, 1.0E-4F) * прошло;
               this.зЛХ = кЦели(this.зЛХ, лх, шаг);
               this.зЛУ = кЦели(this.зЛУ, лу, шаг);
               this.зПХ = кЦели(this.зПХ, пх, шаг);
               this.зПУ = кЦели(this.зПУ, пу, шаг);
               this.отметитьПриезд(this.зЛХ == лх && this.зЛУ == лу && this.зПХ == пх && this.зПУ == пу, сейчас);
            } else {
               this.зЛХ = лх;
               this.зЛУ = лу;
               this.зПХ = пх;
               this.зПУ = пу;
            }
         } else {
            this.зрачкиЗаведены = true;
            this.зрачкиКогда = сейчас;
            this.зЛХ = лх;
            this.зЛУ = лу;
            this.зПХ = пх;
            this.зПУ = пу;
         }
      }
   }

   private void отметитьПриезд(boolean доехали, long сейчас) {
      if (доехали && !this.зрачкиДоехали) {
         this.приехалиКогда = сейчас;
      }

      this.зрачкиДоехали = доехали;
   }

   private static float кЦели(float откуда, float куда, float шаг) {
      float разница = куда - откуда;
      return Math.abs(разница) <= шаг ? куда : откуда + Math.copySign(шаг, разница);
   }

   public void вестиРазмер(float ширина, float высота, float за) {
      if (this.кукла == null) {
         long сейчас = System.nanoTime();
         if (this.размерЗаведён && !(за <= 0.0F)) {
            float прошло = (float)(сейчас - this.размерКогда) / 1.0E9F;
            this.размерКогда = сейчас;
            if (!(прошло <= 0.0F) && !(прошло > 0.5F)) {
               float доля = Math.min(1.0F, прошло / за);
               this.ширинаСейчас += (ширина - this.ширинаСейчас) * доля;
               this.высотаСейчас += (высота - this.высотаСейчас) * доля;
            } else {
               this.ширинаСейчас = ширина;
               this.высотаСейчас = высота;
            }
         } else {
            this.размерЗаведён = true;
            this.размерКогда = сейчас;
            this.ширинаСейчас = ширина;
            this.высотаСейчас = высота;
         }
      }
   }

   public void вестиВеки(Face лицо, float за) {
      if (this.кукла == null) {
         float[] надо = new float[]{лицо.leftUp(), лицо.leftUpTilt(), лицо.leftDown(), лицо.leftDownTilt(), лицо.rightUp(), лицо.rightUpTilt(), лицо.rightDown(), лицо.rightDownTilt()};
         long сейчас = System.nanoTime();
         if (this.векиСейчас != null && !(за <= 0.0F)) {
            float прошло = (float)(сейчас - this.векиКогда) / 1.0E9F;
            this.векиКогда = сейчас;
            if (!(прошло <= 0.0F) && !(прошло > 0.5F)) {
               float доля = Math.min(1.0F, прошло / за);
               this.векиЕдут = false;

               for(int i = 0; i < надо.length; ++i) {
                  if (Math.abs(надо[i] - this.векиСейчас[i]) > 0.01F) {
                     this.векиЕдут = true;
                  }

                  float[] var10000 = this.векиСейчас;
                  var10000[i] += (надо[i] - this.векиСейчас[i]) * доля;
               }

            } else {
               this.векиСейчас = надо;
            }
         } else {
            this.векиСейчас = надо;
            this.векиКогда = сейчас;
         }
      }
   }

   public float векоВерх(boolean левый) {
      return this.кукла != null ? this.кукла.верх : this.векиСейчас[левый ? 0 : 4];
   }

   public float наклонВерх(boolean левый) {
      return this.кукла != null ? 0.0F : this.векиСейчас[левый ? 1 : 5];
   }

   public float векоНиз(boolean левый) {
      return this.кукла != null ? this.кукла.низ : this.векиСейчас[левый ? 2 : 6];
   }

   public float наклонНиз(boolean левый) {
      return this.кукла != null ? 0.0F : this.векиСейчас[левый ? 3 : 7];
   }

   public float ширинаЗрачка() {
      return this.кукла != null ? this.кукла.ширина : this.ширинаСейчас;
   }

   public float высотаЗрачка() {
      return this.кукла != null ? this.кукла.высота : this.высотаСейчас;
   }

   public void вестиПлавание(Face лицо) {
      if (this.кукла != null) {
         this.плавВбок = 0.0F;
         this.плавВвысь = 0.0F;
      } else {
         long сейчас = System.nanoTime();
         if (this.плаваниеКогда == 0L) {
            this.плаваниеКогда = сейчас;
         } else {
            float прошло = (float)(сейчас - this.плаваниеКогда) / 1.0E9F;
            this.плаваниеКогда = сейчас;
            if (прошло <= 0.0F || прошло > 0.5F) {
               прошло = 0.0F;
            }

            float размах = лицо.sway() * (лицо.alive() ? лицо.swayAlive() / 100.0F : 1.0F);
            boolean можно = лицо.aiming() && размах > 0.0F && !this.векиЕдут && this.зрачкиДоехали && !this.выходкаИдёт() && (float)(сейчас - this.приехалиКогда) / 1.0E9F >= лицо.swayPause();
            if (!можно) {
               this.плавЦельВбок = 0.0F;
               this.плавЦельВвысь = 0.0F;
               this.ждётДо = 0L;
            } else if (лицо.swaySmooth()) {
               double т = (double)сейчас / (double)1.0E9F / Math.max((double)лицо.swayWait(), 0.01);
               this.плавЦельВбок = (float)(Math.cos(т * (double)2.0F * Math.PI) * (double)размах);
               this.плавЦельВвысь = (float)(Math.sin(т * (double)2.0F * Math.PI) * (double)размах * (double)0.5F);
            } else {
               boolean доехал = Math.abs(this.плавВбок - this.плавЦельВбок) < 0.01F && Math.abs(this.плавВвысь - this.плавЦельВвысь) < 0.01F;
               if (доехал) {
                  if (this.ждётДо == 0L) {
                     int пол = Math.max(1, Math.round(лицо.swayWait() * 20.0F * 0.25F));
                     int тиков = Blink.gap(this.who.getRandom().nextDouble(), лицо.swayWait(), пол);
                     this.ждётДо = сейчас + (long)((double)тиков / (double)20.0F * (double)1.0E9F);
                  }

                  if (сейчас >= this.ждётДо) {
                     double угол = this.who.getRandom().nextDouble() * (double)2.0F * Math.PI;
                     double даль = Math.sqrt(this.who.getRandom().nextDouble()) * (double)размах;
                     this.плавЦельВбок = (float)(Math.cos(угол) * даль);
                     this.плавЦельВвысь = (float)(Math.sin(угол) * даль * 0.6);
                     this.ждётДо = 0L;
                  }
               }
            }

            float шаг = лицо.swaySpeed() * прошло;
            this.плавВбок = кЦели(this.плавВбок, this.плавЦельВбок, шаг);
            this.плавВвысь = кЦели(this.плавВвысь, this.плавЦельВвысь, шаг);
         }
      }
   }

   private void вестиВыходки() {
      this.отложенное();
      if (this.выходкаКакая != 0) {
         ++this.выходкаИдётТиков;
         Face лицо = FacePanel.face();
         float прошло = (float)this.выходкаИдётТиков / 20.0F;
         float держит = this.выходкаДержит != null ? this.выходкаДержит : лицо.trickHold();
         if (прошло >= Trick.длится(this.выходкаКакая, держит, лицо.hurtBack())) {
            this.выходкаКакая = 0;
            this.выходкаДержит = null;
            this.выходкаРеплики = false;
         }
      }

      float среднее = FacePanel.trickEvery();
      if (среднее <= 0.0F) {
         this.доВыходки = -1;
      } else if (this.доВыходки < 0) {
         this.завестиВыходки(среднее);
      } else if (this.доВыходки > 0) {
         --this.доВыходки;
      } else if (this.выходкаОтДела && this.выходкаКакая != 0) {
         this.завестиВыходки(среднее);
      } else if (!this.состояние && !this.злится && !this.испугИграет()) {
         int какая = Trick.выбрать(this.who.getRandom().nextDouble(), FacePanel.trickWeights());
         if (какая != 0) {
            this.выходкаКакая = this.who.getRandom().nextBoolean() ? какая : -какая;
            ++this.выходкаНомер;
            this.выходкаИдётТиков = 0;
            this.выходкаДержит = null;
            this.выходкаОтДела = false;
         }

         this.завестиВыходки(среднее);
      } else {
         this.завестиВыходки(среднее);
      }
   }

   private void завестиВыходки(float среднее) {
      this.доВыходки = Blink.gap(this.who.getRandom().nextDouble(), среднее, Math.max(1, Math.round(среднее * 20.0F * 0.25F)));
   }

   public void вестиВыходку(Face лицо) {
      Arrays.fill(this.выходкаСейчас, 0.0F);
      if (this.кукла == null) {
         this.выходкаНовая(лицо);
         if (this.хвостС >= (double)0.0F) {
            float доля = (float)((this.часы() - this.хвостС) / (double)Math.max(0.01F, this.хвостЗа));
            if (доля >= 1.0F) {
               this.хвостС = (double)-1.0F;
            } else {
               float остаток = 1.0F - сглад(доля);

               for(int i = 0; i < 12; ++i) {
                  float[] var10000 = this.выходкаСейчас;
                  var10000[i] += this.хвост[i] * остаток;
               }
            }
         }

      }
   }

   private void выходкаНовая(Face лицо) {
      if (!(this.выходкаНачалась < (double)0.0F) && лицо.trick() != 0 && this.векиСейчас != null) {
         float прошло = (float)(this.часы() - this.выходкаНачалась);
         MobEntity var5 = this.who;
         float var10000;
         if (var5 instanceof BoryaEntity) {
            BoryaEntity боря = (BoryaEntity)var5;
            var10000 = боря.охотаСила();
         } else {
            var10000 = 0.0F;
         }

         float сила = var10000;
         float[] шаг = Trick.шаг(лицо.trick(), прошло, лицо.trickHold(), this.векиСейчас, лицо.hurtBack(), this.сонныеКлиент, сила);
         if (шаг != null) {
            System.arraycopy(шаг, 0, this.выходкаСейчас, 0, Math.min(шаг.length, this.выходкаСейчас.length));
         }
      }
   }

   public boolean выходкаИдёт() {
      for(float ч : this.выходкаСейчас) {
         if (ч != 0.0F) {
            return true;
         }
      }

      return false;
   }

   public float выходкаВбок() {
      return this.выходкаСейчас[0];
   }

   public float выходкаВвысь() {
      return this.выходкаСейчас[1];
   }

   public float выходкаВерх(boolean левый) {
      return this.выходкаСейчас[левый ? 2 : 6];
   }

   public float выходкаНиз(boolean левый) {
      return this.выходкаСейчас[левый ? 3 : 7];
   }

   public float выходкаНаклонВерх(boolean левый) {
      return this.выходкаСейчас[левый ? 8 : 10];
   }

   public float выходкаНаклонНиз(boolean левый) {
      return this.выходкаСейчас[левый ? 9 : 11];
   }

   public float выходкаЩель() {
      return this.выходкаСейчас[4];
   }

   public float выходкаШире() {
      return this.выходкаСейчас[5];
   }

   public void выходка(int какая) {
      this.выходка(какая, -1.0F);
   }

   public void выходка(int какая, float держит) {
      if (!this.who.getWorld().isClient) {
         this.откудаЛица = Откуда.где();
         if (Math.abs(какая) == 5 || !this.испугИграет() && (!this.выходкаРеплики || this.выходкаКакая == 0)) {
            this.начать(какая, держит);
         } else {
            this.отложить(какая, держит, false);
         }
      }
   }

   private void начать(int какая, float держит) {
      this.выходкаРеплики = false;
      this.выходкаДержит = держит < 0.0F ? null : держит;
      this.выходкаКакая = какая;
      ++this.выходкаНомер;
      this.выходкаИдётТиков = 0;
      this.выходкаОтДела = true;
      this.завестиВыходки(Math.max(1.0F, FacePanel.trickEvery()));
   }

   public void лицоРеплики(int какая, float держит) {
      if (!this.who.getWorld().isClient) {
         if (Math.abs(какая) != 5 && this.испугИграет()) {
            this.отложить(какая, держит, true);
         } else {
            this.начать(какая, держит);
            this.выходкаРеплики = true;
         }
      }
   }

   private void отложить(int какая, float держит, boolean реплики) {
      this.ждётКакая = какая;
      this.ждётДержит = держит;
      this.ждётРеплики = реплики;
      this.ждётС = this.who.getWorld().getTime();
   }

   private void отложенное() {
      if (this.ждётКакая != 0 && !this.испугИграет() && (this.ждётРеплики || !this.выходкаРеплики || this.выходкаКакая == 0)) {
         int какая = this.ждётКакая;
         float держит = this.ждётДержит;
         boolean реплики = this.ждётРеплики;
         float прошло = (float)(this.who.getWorld().getTime() - this.ждётС) / 20.0F;
         this.ждётКакая = 0;
         if (держит < 0.0F) {
            this.начать(какая, держит);
         } else {
            if (!(держит - прошло > 0.25F)) {
               return;
            }

            this.начать(какая, держит - прошло);
         }

         this.выходкаРеплики = реплики;
      }
   }

   public void состояние(boolean держится) {
      this.состояние = держится;
   }

   public boolean состояние() {
      return this.состояние;
   }

   public void злиться(float осталось, boolean важное) {
      if (!this.who.getWorld().isClient) {
         this.злится = осталось > 0.0F;
         if (this.злится && !this.испугИграет() && this.ждётКакая == 0) {
            float держит = this.выходкаДержит != null ? this.выходкаДержит : FacePanel.face().trickHold();
            boolean возвращается = this.выходкаКакая != 0 && Trick.возвращается(this.выходкаКакая, (float)this.выходкаИдётТиков / 20.0F, держит);
            if (this.выходкаКакая == 11 && !возвращается) {
               this.продлить(11, осталось);
               if (!важное) {
                  this.выходкаРеплики = false;
               }

            } else if (!важное || this.выходкаКакая == 0 || возвращается) {
               this.начать(11, осталось);
            }
         }
      }
   }

   public boolean злится() {
      return this.злится;
   }

   public void бой(int какая) {
      if (!this.who.getWorld().isClient) {
         long сейчас = this.who.getWorld().getTime();
         this.бойЛицо = какая;
         this.бойДо = сейчас + 2L;
         if (!this.испугИграет() && this.ждётКакая == 0) {
            float держит = this.выходкаДержит != null ? this.выходкаДержит : FacePanel.face().trickHold();
            boolean возвращается = this.выходкаКакая != 0 && Trick.возвращается(this.выходкаКакая, (float)this.выходкаИдётТиков / 20.0F, держит);
            if (this.выходкаКакая == какая && !возвращается) {
               if (сейчас % 10L == 0L) {
                  this.продлить(какая, 1.0F);
               }

               this.выходкаРеплики = false;
            } else if (сейчас >= this.обязательноеДо || this.выходкаКакая == 0 || возвращается) {
               if (какая != 16 || !this.выходкаРеплики || this.выходкаКакая == 0 || возвращается) {
                  this.начать(какая, 1.0F);
               }
            }
         }
      }
   }

   public boolean охотится() {
      return this.бойЛицо == 17 && this.who.getWorld().getTime() <= this.бойДо;
   }

   public boolean бойЛицо() {
      return this.бойЛицо != 0 && this.who.getWorld().getTime() <= this.бойДо;
   }

   public void обязательное(float секунд) {
      this.обязательноеДо = this.who.getWorld().getTime() + (long)Math.round(секунд * 20.0F);
   }

   public void мимоходом(int какая, float держит) {
      if (!this.состояние && !this.злится && !this.бойЛицо() && (!this.выходкаРеплики || this.выходкаКакая == 0) && !this.испугИграет()) {
         this.выходка(какая, держит);
      }
   }

   public void погасить(int какая) {
      if (!this.who.getWorld().isClient && this.ждётКакая == какая) {
         this.ждётКакая = 0;
      }

      if (!this.who.getWorld().isClient && this.выходкаКакая == какая) {
         float было = this.выходкаДержит != null ? this.выходкаДержит : FacePanel.face().trickHold();
         this.выходкаДержит = Math.min(было, Trick.держатьДо(какая, (float)this.выходкаИдётТиков / 20.0F));
      }
   }

   public void продлить(int какая, float ещё) {
      if (!this.who.getWorld().isClient && this.выходкаКакая == какая) {
         float было = this.выходкаДержит != null ? this.выходкаДержит : FacePanel.face().trickHold();
         this.выходкаДержит = Math.max(было, Trick.держатьЕщё(какая, (float)this.выходкаИдётТиков / 20.0F, ещё));
      }
   }

   public void продлитьРеплики(int какая, float ещё) {
      if (!this.who.getWorld().isClient && this.выходкаКакая == какая) {
         this.продлить(какая, ещё);
         this.выходкаРеплики = true;
      }
   }

   public boolean испугИграет() {
      if (Math.abs(this.выходкаКакая) != 5) {
         return false;
      } else {
         float держит = this.выходкаДержит != null ? this.выходкаДержит : FacePanel.face().trickHold();
         return (float)this.выходкаИдётТиков / 20.0F < Trick.испугИграет(держит);
      }
   }

   public int выходкаСейчас() {
      return this.выходкаКакая;
   }

   public float плаваниеВбок() {
      return this.плавВбок;
   }

   public float плаваниеВвысь() {
      return this.плавВвысь;
   }

   public float зрачокХ(boolean левый) {
      if (this.кукла != null) {
         return this.кукла.зрачок[левый ? 0 : 1][0];
      } else {
         return левый ? this.зЛХ : this.зПХ;
      }
   }

   public float зрачокУ(boolean левый) {
      if (this.кукла != null) {
         return this.кукла.зрачок[левый ? 0 : 1][1];
      } else {
         return левый ? this.зЛУ : this.зПУ;
      }
   }

   public Face face() {
      return this.кукла != null ? Face.CALM : this.face;
   }

   public float blinkAmount() {
      if (this.кукла != null) {
         return this.кукла.моргание;
      } else if (this.blinkStarted == 0L) {
         return 0.0F;
      } else {
         long passed = (System.nanoTime() - this.blinkStarted) / 1000000L;
         if (passed >= 0L && passed < 233L) {
            double done = (double)passed / (double)233.0F;
            return (float)Math.sin(done * Math.PI) * 96.0F;
         } else {
            return 0.0F;
         }
      }
   }

   public static final class Кукла {
      public final float[][] зрачок = new float[2][2];
      public float верх;
      public float низ;
      public float ширина;
      public float высота;
      public float моргание;

      public Кукла() {
         this.верх = Face.CALM.leftUp();
         this.низ = Face.CALM.leftDown();
         this.ширина = Face.CALM.pupilW();
         this.высота = Face.CALM.pupilH();
      }
   }
}
