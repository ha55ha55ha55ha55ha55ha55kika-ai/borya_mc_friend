package net.donila.friend.task;

import net.minecraft.block.ChestBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;

public final class Блоки implements Task {
   static final int RANK = 1;
   static final int СМОТРЕТЬ_КАЖДЫЕ = 20;
   static final int ИДТИ_ДОЛЬШЕ = 400;
   static final int ДОЙТИ_ДОЛЬШЕ = 1200;
   static final int МЕСТ = 3;
   static final double РУКА = (double)4.5F;
   static final double ТЫ_УШЁЛ = (double)8.0F;
   static final double ТЫ_ПРОПАЛ = (double)24.0F;
   static final int У_СУНДУКА = 10;
   private Шаг шаг;
   private Шаг решено;
   private long смотрелВ = -20L;
   private boolean кончил;
   private PlayerEntity ты;
   private ЗапасБлоков.Яма яма;
   private BlockPos цель;
   private BlockPos стать;
   private int мест;
   private final Set<BlockPos> неСтать = new HashSet();
   private int trip = -1;
   private BlockPos послан;
   private long идтиДо;
   private long шагС;
   private boolean пришёл;
   private BlockPos сундук;
   private BlockPos открыт;
   private boolean уСундука;
   private boolean переложил;
   private long паузаДо;
   private int выкопал;
   private long выкопалВ;
   static final int БЕЗ_ТОЛКУ = 600;
   private int дойти = 1200;
   private int неВышло;
   private double дальПослал = Double.MAX_VALUE;
   private long идтиНеРаньше;

   public String name() {
      if (this.шаг == Блоки.Шаг.ВЗЯТЬ) {
         return "берёт блоки из сундука";
      } else {
         return this.шаг == Блоки.Шаг.ПОЛОЖИТЬ ? "кладёт лишние блоки в сундук" : "копает себе землю";
      }
   }

   public int rank() {
      return 1;
   }

   public String doing() {
      if (this.шаг == Блоки.Шаг.КОПАТЬ && !this.пришёл) {
         return "идёт на своё место";
      } else if (this.шаг == Блоки.Шаг.ВХОД && !this.пришёл) {
         return "идёт к месту у входа";
      } else {
         return this.цель == null ? "" : "копает " + this.цель.toShortString() + ", выкопал " + this.выкопал;
      }
   }

   static boolean копаетРядомСТобой(BoryaEntity who) {
      Task var2 = who.tasks().current();
      boolean var10000;
      if (var2 instanceof Блоки б) {
         if (б.шаг == Блоки.Шаг.РЯДОМ && б.ты != null) {
            var10000 = true;
            return var10000;
         }
      }

      var10000 = false;
      return var10000;
   }

   static boolean копаетТут(BoryaEntity who) {
      Task var2 = who.tasks().current();
      boolean var10000;
      if (var2 instanceof Блоки б) {
         if (б.шаг == Блоки.Шаг.РЯДОМ && б.ты == null) {
            var10000 = true;
            return var10000;
         }
      }

      var10000 = false;
      return var10000;
   }

   static boolean тыУшёл(BoryaEntity who) {
      Task var2 = who.tasks().current();
      boolean var10000;
      if (var2 instanceof Блоки б) {
         if (б.ты != null && !who.запасБлоков().отпущен() && (double)who.distanceTo(б.ты) > (double)8.0F) {
            var10000 = true;
            return var10000;
         }
      }

      var10000 = false;
      return var10000;
   }

   public boolean claims(BoryaEntity who) {
      if (!ЗапасБлоков.выключен() && !who.ordered() && !who.isSleeping() && !who.isTouchingWater() && !who.вОбмороке()) {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            Task сейчас = who.tasks().current();
            if (сейчас != null && !(сейчас instanceof NothingToDo) && !(сейчас instanceof HomeIdle) && !(сейчас instanceof УВхода)) {
               return false;
            }

            ЗапасБлоков запас = who.запасБлоков();
            if (сейчас instanceof УВхода) {
               this.решено = запас.можноУВхода() ? Блоки.Шаг.ВХОД : null;
               this.ты = null;
               return this.решено != null;
            }

            if (запас.можноРядом()) {
               this.решено = Блоки.Шаг.РЯДОМ;
               this.ты = запас.тыБлизко();
               return this.ты != null;
            }

            if (запас.можноТут()) {
               this.решено = Блоки.Шаг.РЯДОМ;
               this.ты = null;
               return true;
            }

            long t = мир.getTime();
            if (t - this.смотрелВ >= 20L) {
               this.смотрелВ = t;
               this.решено = this.чтоДома(who, мир, запас);
               this.ты = null;
               return this.решено != null;
            }

            return this.решено != null && this.решено != Блоки.Шаг.РЯДОМ;
         }
      }

      return false;
   }

   private Шаг чтоДома(BoryaEntity who, ServerWorld мир, ЗапасБлоков запас) {
      HomeMemory.Дом дом = who.дом().дом();
      if (дом != null && запас.уСвоегоДома(who)) {
         Inventory var6 = who.bag();
         if (var6 instanceof МешокБори) {
            МешокБори мешок = (МешокБори)var6;
            int var8 = ЗапасБлоков.всего(who);
            if (мешок.блоковВМешке() >= 64 && сундукДома(who, мир, дом, true) != null) {
               return Блоки.Шаг.ПОЛОЖИТЬ;
            }

            if (var8 < 128 && мешок.canInsert(new ItemStack(Items.DIRT)) && сундукДома(who, мир, дом, false) != null) {
               return Блоки.Шаг.ВЗЯТЬ;
            }

            if (запас.нужда() && ЗапасБлоков.днём(мир) && !Sleep.тыЛёг(мир, who) && !(who.meters().value("энергия") < (double)5.0F)) {
               ЗапасБлоков.Яма место = запас.место(who, мир, дом);
               if (место != null && (!мир.isRaining() || !мир.hasRain(место.центр.up(2)))) {
                  return Блоки.Шаг.КОПАТЬ;
               }

               return null;
            }

            return null;
         }
      }

      return null;
   }

   public void begin(BoryaEntity who) {
      this.шаг = this.решено == null ? Блоки.Шаг.КОПАТЬ : this.решено;
      this.решено = null;
      this.смотрелВ = -20L;
      this.кончил = false;
      this.новая();
      this.trip = -1;
      this.послан = null;
      this.пришёл = false;
      this.сундук = null;
      this.открыт = null;
      this.уСундука = false;
      this.переложил = false;
      this.выкопал = 0;
      this.выкопалВ = who.getWorld().getTime();
      this.яма = null;
      this.неВышло = 0;
      this.идтиНеРаньше = 0L;
      this.дойти = 1200;
      this.дальПослал = Double.MAX_VALUE;
      World var3 = who.getWorld();
      if (var3 instanceof ServerWorld) {
         ServerWorld мир = (ServerWorld)var3;
         who.строить(who.естьЧемСтроить());
         who.копатьЗаБлоками(true);
         this.шагС = мир.getTime();
         ЗапасБлоков var6 = who.запасБлоков();
         HomeMemory.Дом дом = who.дом().дом();
         switch (this.шаг.ordinal()) {
            case 0:
            case 1:
               this.сундук = дом == null ? null : сундукДома(who, мир, дом, this.шаг == Блоки.Шаг.ПОЛОЖИТЬ);
               this.кончил = this.сундук == null;
               McFriend.LOGGER.info("Боря: блоки — {} {}", this.шаг == Блоки.Шаг.ВЗЯТЬ ? "иду взять из сундука" : "несу лишнее в сундук", this.сундук == null ? "—" : this.сундук.toShortString());
               break;
            case 2:
               this.яма = дом == null ? null : var6.место(who, мир, дом);
               this.кончил = this.яма == null;
               if (this.яма != null && !var6.сказалУход()) {
                  PlayerEntity ты = мир.getClosestPlayer(who, (double)16.0F);
                  if (ты != null && !ты.isSpectator() && who.canSee(ты)) {
                     who.ответить(var6.переехало() ? Lines.БЛОКИ_ПЕРЕЕХАЛ : Lines.БЛОКИ_ИДУ, ты);
                  }

                  var6.сказалУход(true);
               }

               McFriend.LOGGER.info("Боря: блоки — иду копать землю на своё место {}, блоков {}", this.яма == null ? "—" : this.яма.центр.toShortString(), ЗапасБлоков.всего(who));
               break;
            case 3:
               BlockPos где = this.ты != null ? this.ты.getBlockPos() : (var6.тутГде() != null ? var6.тутГде() : who.getBlockPos());
               this.яма = ЗапасБлоков.Яма.рядом(мир, где);
               if (this.ты != null && var6.рядомСказать(мир.getTime())) {
                  who.ответить(Lines.БЛОКИ_РЯДОМ, this.ты);
               }

               McFriend.LOGGER.info("Боря: блоки — копаю рядом {}, блоков {}", this.ты != null ? "с тобой" : "с собой: ты отпустил", ЗапасБлоков.всего(who));
               break;
            case 4:
               this.яма = var6.ямаУВхода(мир, who);
               this.кончил = this.яма == null;
               McFriend.LOGGER.info("Боря: блоки — иду копать у входа в шахту {}, блоков {}", this.яма == null ? "—" : this.яма.центр.toShortString(), ЗапасБлоков.всего(who));
         }

         BlockPos куда = this.сундук != null ? this.сундук : (this.яма != null ? this.яма.центр : null);
         if (куда != null) {
            this.дойти = Math.max(1200, (int)(Math.sqrt(who.squaredDistanceTo(Vec3d.ofCenter(куда))) * (double)10.0F));
         }

      } else {
         this.кончил = true;
      }
   }

   public void tick(BoryaEntity who) {
      World var3 = who.getWorld();
      if (var3 instanceof ServerWorld мир) {
         if (!this.кончил) {
            long сейчас = мир.getTime();
            switch (this.шаг.ordinal()) {
               case 0:
               case 1:
                  this.уСундука(who, мир, сейчас);
                  break;
               case 2:
               case 4:
                  this.копатьНаМесте(who, мир, сейчас);
                  break;
               case 3:
                  this.копать(who, мир, сейчас, who.дом().дом());
                  if (this.кончил && this.ты != null) {
                     who.запасБлоков().рядомПусто();
                  } else if (this.кончил) {
                     who.запасБлоков().тутПусто(who);
                  }
            }

            return;
         }
      }

   }

   public boolean done(BoryaEntity who) {
      if (!this.кончил) {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            if (this.шаг != Блоки.Шаг.ВЗЯТЬ && this.шаг != Блоки.Шаг.ПОЛОЖИТЬ) {
               if (ЗапасБлоков.всего(who) < 128 && !ЗапасБлоков.закат(мир) && !Sleep.тыЛёг(мир, who) && !(who.meters().value("энергия") < (double)3.0F)) {
                  if (this.шаг == Блоки.Шаг.КОПАТЬ) {
                     return this.яма != null && мир.isRaining() && мир.hasRain(this.яма.центр.up(2));
                  }

                  if (this.шаг == Блоки.Шаг.ВХОД) {
                     return !who.шахта().ждётУВхода(who) || this.яма != null && мир.isRaining() && мир.hasRain(this.яма.центр.up(2));
                  }

                  if (this.ты != null && who.запасБлоков().отпущен()) {
                     if (who.запасБлоков().уСвоегоДома(who)) {
                        return true;
                     }

                     this.ты = null;
                     McFriend.LOGGER.info("Боря: блоки — ты отпустил, пока копал рядом с тобой: копаю тут же, молча");
                  }

                  if (this.ты == null) {
                     return !who.запасБлоков().отпущен() || мир.isRaining() && мир.hasRain(who.getBlockPos().up());
                  }

                  return !this.ты.isAlive() || this.ты.isSpectator() || (double)who.distanceTo(this.ты) > (double)24.0F || мир.isRaining() && мир.hasRain(this.ты.getBlockPos().up());
               }

               return true;
            }

            return false;
         }
      }

      return true;
   }

   public void end(BoryaEntity who) {
      if (this.trip >= 0 && who.trip() == this.trip) {
         who.stop();
      }

      if (this.цель != null) {
         who.getWorld().setBlockBreakingInfo(who.getId(), this.цель, -1);
      }

      if (this.открыт != null) {
         Box.close(who.getWorld(), this.открыт);
         this.открыт = null;
      }

      if (this.шаг == Блоки.Шаг.РЯДОМ && this.ты != null && who.tasks().вытесняет() instanceof Follow) {
         who.ответить(Lines.БЛОКИ_УБЕЖАЛ, this.ты);
      }

      if (this.выкопал > 0) {
         McFriend.LOGGER.info("Боря: блоки — выкопал {}, блоков {}", this.выкопал, ЗапасБлоков.всего(who));
      }

      who.hurry(false);
      who.строить(false);
      who.копатьЗаБлоками(false);
      this.новая();
      this.trip = -1;
      this.ты = null;
      this.яма = null;
   }

   static BlockPos сундукДома(BoryaEntity who, ServerWorld мир, HomeMemory.Дом дом, boolean положить) {
      int cx = MathHelper.floor(дом.x());
      int cz = MathHelper.floor(дом.z());
      BlockPos лучший = null;
      double ближе = Double.MAX_VALUE;

      for(BlockPos p : BlockPos.iterate(cx - 24, дом.низ() - 1, cz - 24, cx + 24, дом.верх() + 1, cz + 24)) {
         if (мир.canSetBlock(p) && мир.getBlockState(p).getBlock() instanceof ChestBlock && !Box.trapped(мир, p) && BoryaBed.вДоме(дом, p)) {
            double d = who.squaredDistanceTo(Vec3d.ofCenter(p));
            if (!(d >= ближе)) {
               Inventory ящик = Box.at(мир, p);
               if (ящик != null) {
                  if (положить) {
                     if (!местоЕсть(ящик)) {
                        continue;
                     }
                  } else if (!Box.has(ящик, МешокБори::блок)) {
                     continue;
                  }

                  лучший = p.toImmutable();
                  ближе = d;
               }
            }
         }
      }

      return лучший;
   }

   private static boolean местоЕсть(Inventory ящик) {
      for(int i = 0; i < ящик.size(); ++i) {
         ItemStack s = ящик.getStack(i);
         if (s.isEmpty() || МешокБори.блок(s) && s.getCount() < s.getMaxCount()) {
            return true;
         }
      }

      return false;
   }

   private void уСундука(BoryaEntity who, ServerWorld мир, long сейчас) {
      if (this.сундук != null && мир.getBlockState(this.сундук).getBlock() instanceof ChestBlock) {
         if (!this.уСундука) {
            if (this.подойти(who, this.сундук, 1.8)) {
               who.stop();
               this.trip = -1;
               Box.open(мир, this.сундук);
               this.открыт = this.сундук;
               Gaze.глазами(who, Vec3d.ofCenter(this.сундук));
               this.уСундука = true;
               this.паузаДо = сейчас + 10L;
            } else {
               if (сейчас - this.шагС > (long)this.дойти || this.неВышло >= 3) {
                  McFriend.LOGGER.info("Боря: блоки — до сундука {} не дошёл", this.сундук.toShortString());
                  this.кончил = true;
               }

            }
         } else {
            Gaze.глазами(who, Vec3d.ofCenter(this.сундук));
            if (сейчас >= this.паузаДо) {
               if (!this.переложил) {
                  Inventory ящик = Box.at(мир, this.сундук);
                  if (ящик != null) {
                     Inventory var7 = who.bag();
                     if (var7 instanceof МешокБори) {
                        МешокБори мешок = (МешокБори)var7;
                        int сколько = this.шаг == Блоки.Шаг.ВЗЯТЬ ? взять(ящик, мешок, 128 - ЗапасБлоков.всего(who)) : положить(мешок, ящик, ЗапасБлоков.всего(who) - 128);
                        McFriend.LOGGER.info("Боря: блоки — {} {} шт., блоков {}", new Object[]{this.шаг == Блоки.Шаг.ВЗЯТЬ ? "взял из сундука" : "положил в сундук", сколько, ЗапасБлоков.всего(who)});
                     }
                  }

                  who.swingHand(Hand.field_5808);
                  this.переложил = true;
                  this.паузаДо = сейчас + 10L;
               } else {
                  Box.close(мир, this.сундук);
                  this.открыт = null;
                  this.кончил = true;
               }
            }
         }
      } else {
         this.кончил = true;
      }
   }

   private static int взять(Inventory ящик, МешокБори мешок, int надо) {
      int взял = 0;

      for(int i = 0; i < ящик.size() && взял < надо; ++i) {
         ItemStack s = ящик.getStack(i);
         if (МешокБори.блок(s)) {
            int n = Math.min(s.getCount(), надо - взял);
            ItemStack часть = s.copyWithCount(n);
            ItemStack ост = мешок.addStack(часть);
            int легло = n - ост.getCount();
            s.decrement(легло);
            взял += легло;
            if (s.isEmpty()) {
               ящик.setStack(i, ItemStack.EMPTY);
            }

            if (легло < n) {
               break;
            }
         }
      }

      ящик.markDirty();
      мешок.добратьБлоки();
      return взял;
   }

   private static int положить(МешокБори мешок, Inventory ящик, int лишнее) {
      int положил = 0;

      for(int i = 0; i < 27 && положил < лишнее; ++i) {
         ItemStack s = мешок.getStack(i);
         if (МешокБори.блок(s)) {
            int n = Math.min(s.getCount(), лишнее - положил);
            ItemStack часть = s.copyWithCount(n);
            int легло = n - вЯщик(ящик, часть).getCount();
            s.decrement(легло);
            положил += легло;
            if (s.isEmpty()) {
               мешок.setStack(i, ItemStack.EMPTY);
            }

            if (легло < n) {
               break;
            }
         }
      }

      мешок.markDirty();
      ящик.markDirty();
      return положил;
   }

   private static ItemStack вЯщик(Inventory ящик, ItemStack s) {
      for(int i = 0; i < ящик.size() && !s.isEmpty(); ++i) {
         ItemStack там = ящик.getStack(i);
         if (!там.isEmpty() && ItemStack.areItemsAndComponentsEqual(там, s) && там.getCount() < там.getMaxCount() && ящик.isValid(i, s)) {
            int n = Math.min(там.getMaxCount() - там.getCount(), s.getCount());
            там.increment(n);
            s.decrement(n);
         }
      }

      for(int i = 0; i < ящик.size() && !s.isEmpty(); ++i) {
         if (ящик.getStack(i).isEmpty() && ящик.isValid(i, s)) {
            ящик.setStack(i, s.copy());
            s.setCount(0);
         }
      }

      return s;
   }

   private void копатьНаМесте(BoryaEntity who, ServerWorld мир, long сейчас) {
      if (this.яма == null) {
         this.кончил = true;
      } else {
         if (!this.пришёл) {
            double до = Math.hypot(who.getX() - ((double)this.яма.центр.getX() + (double)0.5F), who.getZ() - ((double)this.яма.центр.getZ() + (double)0.5F));
            if (до > (double)this.яма.радиус + (double)3.0F) {
               if (!this.подойти(who, this.яма.центр.up(), (double)this.яма.радиус + (double)2.0F) && (сейчас - this.шагС > (long)this.дойти || this.неВышло >= 3)) {
                  this.плохое(who);
                  this.кончил = true;
               }

               return;
            }

            if (this.trip >= 0 && who.trip() == this.trip) {
               who.stop();
            }

            this.trip = -1;
            this.пришёл = true;
            who.hurry(false);
            this.выкопалВ = сейчас;
         }

         this.копать(who, мир, сейчас, who.дом().дом());
      }
   }

   private void копать(BoryaEntity who, ServerWorld мир, long сейчас, HomeMemory.Дом дом) {
      if (this.яма == null) {
         this.кончил = true;
      } else {
         if (this.цель != null && !ЗапасБлоков.Яма.можноКопать(мир, this.цель, дом, this.ты)) {
            мир.setBlockBreakingInfo(who.getId(), this.цель, -1);
            this.новая();
         }

         if (this.цель == null) {
            if (!who.isOnGround()) {
               return;
            }

            if (сейчас - this.выкопалВ > 600L) {
               McFriend.LOGGER.info("Боря: блоки — {} с ни одного блока, тут не выходит", 30);
               this.плохое(who);
               this.кончил = true;
               return;
            }

            this.цель = this.яма.следующая(мир, who, дом, this.ты);
            if (this.цель == null) {
               McFriend.LOGGER.info("Боря: блоки — тут копать больше нечего, {}", this.яма.центр.toShortString());
               this.кончил = true;
               return;
            }
         }

         BlockPos б = this.цель;
         if (who.isOnGround() && достать(мир, who.getPos(), who.getEyePos(), б)) {
            if (this.trip >= 0 && who.trip() == this.trip) {
               who.stop();
            }

            this.trip = -1;
            who.копаетДелом();
            if (Burrow.выкопать(who, мир, б, this)) {
               ++this.выкопал;
               this.выкопалВ = сейчас;
               this.новая();
            }

         } else if (this.trip < 0 || who.trip() != this.trip || сейчас >= this.идтиДо) {
            if (this.стать != null) {
               if (this.trip >= 0 && who.trip() == this.trip) {
                  who.stop();
               }

               this.неСтать.add(this.стать);
               ++this.мест;
            }

            this.trip = -1;
            this.стать = this.мест < 3 ? this.место(мир, who, б) : null;
            if (this.стать == null) {
               this.яма.пропущено.add(б.asLong());
               this.новая();
            } else {
               who.строить(false);
               who.вплавь(false);
               who.hurry(false);
               if (who.sendTo(this.стать)) {
                  this.trip = who.trip();
               }

               this.идтиДо = сейчас + 400L;
            }
         }
      }
   }

   private void плохое(BoryaEntity who) {
      if (this.шаг == Блоки.Шаг.КОПАТЬ) {
         who.запасБлоков().плохоеМесто();
      } else if (this.шаг == Блоки.Шаг.ВХОД) {
         who.запасБлоков().плохоеУВхода();
      }

   }

   private void новая() {
      this.цель = null;
      this.стать = null;
      this.мест = 0;
      this.неСтать.clear();
   }

   private boolean подойти(BoryaEntity who, BlockPos куда, double близко) {
      double dx = who.getX() - ((double)куда.getX() + (double)0.5F);
      double dz = who.getZ() - ((double)куда.getZ() + (double)0.5F);
      if (Math.hypot(dx, dz) <= близко && Math.abs(who.getY() - (double)куда.getY()) < (double)2.5F) {
         return true;
      } else {
         boolean идёт = this.trip >= 0 && who.trip() == this.trip;
         boolean ушла = this.послан == null || this.послан.getSquaredDistance(куда) > (double)9.0F;
         long сейчас = who.getWorld().getTime();
         if ((!идёт || ушла) && сейчас >= this.идтиНеРаньше) {
            double даль = Math.hypot(dx, dz);
            if (!идёт && !ушла && this.trip >= 0 && даль > this.дальПослал - (double)1.0F) {
               ++this.неВышло;
            }

            who.вплавь(true);
            who.строить(who.естьЧемСтроить());
            who.копатьЗаБлоками(true);
            who.hurry(даль > (double)16.0F);
            if (who.sendTo(куда)) {
               this.trip = who.trip();
               this.послан = куда.toImmutable();
            } else {
               ++this.неВышло;
            }

            this.дальПослал = даль;
            this.идтиНеРаньше = сейчас + 20L;
         }

         return false;
      }
   }

   private BlockPos место(ServerWorld мир, BoryaEntity who, BlockPos б) {
      double рост = (double)who.getHeight();
      double глаза = (double)who.getStandingEyeHeight();
      BlockPos лучшее = null;
      double ближе = Double.MAX_VALUE;

      for(int dx = -4; dx <= 4; ++dx) {
         for(int dz = -4; dz <= 4; ++dz) {
            for(int dy = -3; dy <= 2; ++dy) {
               BlockPos м = б.method_10069(dx, dy, dz);
               if (!this.неСтать.contains(м) && мир.isChunkLoaded(м) && !Terrain.wet(мир, м) && Terrain.standable(мир, м, рост)) {
                  Vec3d ноги = Vec3d.ofBottomCenter(м);
                  if (достать(мир, ноги, ноги.add((double)0.0F, глаза, (double)0.0F), б)) {
                     double д = who.getPos().squaredDistanceTo(ноги);
                     if (д < ближе) {
                        ближе = д;
                        лучшее = м;
                     }
                  }
               }
            }
         }
      }

      return лучшее;
   }

   static boolean достать(ServerWorld мир, Vec3d ноги, Vec3d глаза, BlockPos б) {
      if (глаза.distanceTo(Vec3d.ofCenter(б)) > (double)4.5F) {
         return false;
      } else {
         return BlockPos.ofFloored(ноги.x, ноги.y - 0.01, ноги.z).equals(б) ? true : видно(мир, глаза, б);
      }
   }

   private static boolean видно(ServerWorld мир, Vec3d глаза, BlockPos б) {
      double[] к = new double[]{0.05, (double)0.5F, 0.95};

      for(double x : к) {
         for(double y : к) {
            for(double z : к) {
               if ((x == (double)0.5F ? 0 : 1) + (y == (double)0.5F ? 0 : 1) + (z == (double)0.5F ? 0 : 1) != 2) {
                  Vec3d точка = new Vec3d((double)б.getX() + x, (double)б.getY() + y, (double)б.getZ() + z);
                  BlockHitResult луч = мир.raycast(new RaycastContext(глаза, точка, ShapeType.field_17558, FluidHandling.field_1348, ShapeContext.absent()));
                  if (луч.getType() == Type.field_1333 || луч.getBlockPos().equals(б)) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   private static enum Шаг {
      ВЗЯТЬ,
      ПОЛОЖИТЬ,
      КОПАТЬ,
      РЯДОМ,
      ВХОД;

      // $FF: synthetic method
      private static Шаг[] $values() {
         return new Шаг[]{ВЗЯТЬ, ПОЛОЖИТЬ, КОПАТЬ, РЯДОМ, ВХОД};
      }
   }
}
