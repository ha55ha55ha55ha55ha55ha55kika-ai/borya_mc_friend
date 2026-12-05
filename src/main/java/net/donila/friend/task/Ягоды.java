package net.donila.friend.task;

import net.minecraft.block.BlockState;
import net.minecraft.block.CaveVines;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.food.Food;
import net.donila.friend.meter.Meter;
import net.donila.friend.mind.Settings;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

public final class Ягоды implements Task {
   static final int RANK = 11;
   static final int ЛОЗА_ДАЛЬ = 8;
   static final double ДОТЯНЕТСЯ = 2.6;
   static final int ДОЛЬШЕ = 800;
   static final int ПОТОМ_РАЗ_ИЗ = 3;
   static final int СТОЛБ_ДО = 6;
   static final long НЕ_ДОСТАТЬ_ТИКОВ = 1200L;
   private static final Map<BlockPos, Long> НЕ_ДОСТАТЬ = new HashMap();
   private Шаг шаг;
   private BlockPos лоза;
   private PlayerEntity ты;
   private int с;
   private final Посылка посылка;
   private int trip;
   private boolean впервые;
   private boolean спросил;
   private boolean засвечусь;
   private boolean съел;
   private boolean кончил;
   private Pillar столб;
   private BlockPos низ;
   private int съедено;
   private boolean ест;
   private int наВерху;
   static final int НА_ВЕРХУ = 15;
   static final int ПОДНЯТЬ_ТИКОВ = 160;
   static final double ПОДНЯТЬ_ДАЛЬ = (double)6.0F;
   static final String ХОЧУ = "ягоды";
   private long сбилВ;
   private long поднимаетС;
   private boolean ягодаВнизу;
   private ItemStack вМешке;
   private ItemStack костюм;
   private boolean вРуке;
   private int ждал;
   private int пауза;
   private int жевал;
   private int жевать;
   private static final Map<BoryaEntity, long[]> РЯДОМ = new WeakHashMap();
   private int искалВ;
   private boolean нашёл;

   public Ягоды() {
      this.шаг = Ягоды.Шаг.ИДЁТ;
      this.посылка = new Посылка();
      this.trip = -1;
      this.сбилВ = -1L;
      this.поднимаетС = -1L;
      this.вМешке = ItemStack.EMPTY;
      this.костюм = ItemStack.EMPTY;
      this.искалВ = -1073741824;
   }

   public String name() {
      return "рвёт ягоды";
   }

   public String doing() {
      String var10000;
      switch (this.шаг.ordinal()) {
         case 0 -> var10000 = "идёт к ягодам";
         case 1 -> var10000 = "строит столб к ягодам";
         case 2 -> var10000 = this.съел ? "съел ягоду" : "рвёт";
         case 3 -> var10000 = "поднимает ягоду";
         case 4 -> var10000 = "жуёт ягоду";
         case 5 -> var10000 = "разбирает столб";
         default -> throw new MatchException((String)null, (Throwable)null);
      }

      return var10000;
   }

   public int rank() {
      return 11;
   }

   static boolean впервые(BoryaEntity who) {
      return who.met().встреч(Lines.ШАХТА_ЯГОДЫ_ЧТО) == 0;
   }

   static boolean голоден(BoryaEntity who) {
      double сыт = Поесть.сытость(who);
      return сыт < (double)5.0F && Поесть.выбрать(who, сыт).isEmpty();
   }

   static boolean голодКЯгодам(BoryaEntity who, ServerWorld мир) {
      if (голоден(who) && Теснота.подЗемлёй(мир, who.getBlockPos())) {
         long[] было = (long[])РЯДОМ.get(who);
         if (было != null && (long)who.age - было[0] < 10L && (long)who.age >= было[0]) {
            return было[1] != 0L;
         } else {
            boolean есть = лоза(мир, who) != null;
            РЯДОМ.put(who, new long[]{(long)who.age, есть ? 1L : 0L});
            return есть;
         }
      } else {
         return false;
      }
   }

   public boolean claims(BoryaEntity who) {
      if (who.tasks().current() == this) {
         return !this.кончил;
      } else {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            if (Теснота.подЗемлёй(мир, who.getBlockPos()) && ПодЗемлёй.свободен(who)) {
               if (Lines.ШАХТА_ПЫШНАЯ.equals(ПодЗемлёй.пещера(мир, who.getBlockPos())) && who.met().встреч(Lines.ШАХТА_ПЫШНАЯ) == 0) {
                  return false;
               }

               PlayerEntity ты = ПодЗемлёй.ты(who);
               boolean попробовать = впервые(who) && ты != null && (double)who.distanceTo(ты) <= (double)8.0F;
               if (!попробовать && !голоден(who)) {
                  return false;
               }

               if (who.age - this.искалВ >= 10 || who.age < this.искалВ) {
                  this.искалВ = who.age;
                  this.нашёл = лоза(мир, who) != null;
               }

               return this.нашёл;
            }
         }

         return false;
      }
   }

   static BlockPos лоза(ServerWorld мир, BoryaEntity who) {
      long сейчас = мир.getTime();
      НЕ_ДОСТАТЬ.values().removeIf((до) -> до <= сейчас);
      BlockPos я = who.getBlockPos();
      Vec3d глаза = who.getEyePos();
      BlockPos лучшая = null;
      double ближе = Double.MAX_VALUE;

      for(BlockPos к : BlockPos.iterate(я.method_10069(-8, -2, -8), я.method_10069(8, 9, 8))) {
         BlockState что = мир.getBlockState(к);
         if (что.getBlock() instanceof CaveVines && CaveVines.hasBerries(что) && !НЕ_ДОСТАТЬ.containsKey(к)) {
            Vec3d ягода = Vec3d.ofCenter(к);
            double даль = ягода.squaredDistanceTo(глаза);
            if (!(даль >= ближе) && мир.raycast(new RaycastContext(глаза, ягода, ShapeType.field_17558, FluidHandling.field_1348, who)).getType() == Type.field_1333) {
               ближе = даль;
               лучшая = к.toImmutable();
            }
         }
      }

      return лучшая;
   }

   public void begin(BoryaEntity who) {
      World var3 = who.getWorld();
      BlockPos var10001;
      if (var3 instanceof ServerWorld мир) {
         var10001 = лоза(мир, who);
      } else {
         var10001 = null;
      }

      this.лоза = var10001;
      this.ты = ПодЗемлёй.ты(who);
      this.с = who.age;
      this.впервые = впервые(who);
      this.ест = голоден(who);
      this.съедено = 0;
      this.кончил = this.лоза == null;
      this.кЛозе();
      if (this.кончил) {
         this.нашёл = false;
         this.искалВ = who.age;
      }

      if (!this.кончил) {
         who.строить(true);
         who.копатьЗаБлоками(true);
         McFriend.LOGGER.info("Боря: под землёй {} — рву светящиеся ягоды, {}", this.впервые ? "впервые вижу" : "голоден", this.лоза.toShortString());
      }

   }

   private void кЛозе() {
      this.шаг = Ягоды.Шаг.ИДЁТ;
      this.посылка.сброс();
      this.trip = -1;
      this.спросил = false;
      this.засвечусь = false;
      this.съел = false;
      this.низ = null;
      this.наВерху = 0;
      this.сбилВ = -1L;
      this.поднимаетС = -1L;
      this.ягодаВнизу = false;
   }

   public void tick(BoryaEntity who) {
      if (!this.кончил) {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            if (who.age - this.с > 800 && this.шаг != Ягоды.Шаг.РАЗБИРАЕТ) {
               this.ест = false;
               if (this.столб != null) {
                  this.шаг = Ягоды.Шаг.РАЗБИРАЕТ;
               } else {
                  this.кончил = true;
               }

               return;
            }

            if (this.шаг == Ягоды.Шаг.РАЗБИРАЕТ) {
               if (this.столб == null || this.столб.разобрать(who, мир)) {
                  this.столб = null;
                  if (this.ягодаВнизу) {
                     this.ягодаВнизу = false;
                     this.шаг = Ягоды.Шаг.ПОДБИРАЕТ;
                     this.поднимаетС = мир.getTime();
                     return;
                  }

                  this.дальше(who, мир);
               }

               return;
            }

            if (this.съел) {
               if (!who.bubble().моя(this)) {
                  this.слезтьИли(who, мир);
               }

               return;
            }

            if (this.шаг == Ягоды.Шаг.ПОДБИРАЕТ) {
               this.подбирать(who, мир);
               return;
            }

            if (this.шаг == Ягоды.Шаг.ЖУЁТ) {
               this.жевать(who, мир);
               return;
            }

            if (this.впервые && this.ты != null && (double)who.distanceTo(this.ты) > (double)8.0F && !who.bubble().моя(this)) {
               McFriend.LOGGER.info("Боря: ягоды впервые — ты в {} бл, бросаю, иду к тебе", String.format(Locale.ROOT, "%.0f", who.distanceTo(this.ты)));
               this.бросить(who, мир);
               return;
            }

            BlockState что = мир.getBlockState(this.лоза);
            if (что.getBlock() instanceof CaveVines && CaveVines.hasBerries(что)) {
               Vec3d ягода = Vec3d.ofCenter(this.лоза);
               Gaze.глазами(who, ягода);
               if (!(who.getEyePos().distanceTo(ягода) <= 2.6) || this.шаг == Ягоды.Шаг.СТРОИТ && !who.isOnGround()) {
                  if (this.шаг == Ягоды.Шаг.СТРОИТ) {
                     if (this.столб.готов()) {
                        this.столб.держать(who);
                        if (++this.наВерху > 15) {
                           this.недостать(who, мир, "достроил столб, а не дотянуться");
                        }
                     } else if (!this.столб.строить(who, мир)) {
                        this.недостать(who, мир, "столб не строится");
                     }

                     return;
                  }

                  if (!this.посылка.пора(who, ягода, (double)1.5F)) {
                     return;
                  }

                  this.посылка.отметить(who);
                  BlockPos к = this.низ == null ? this.гдеВстать(мир, who) : null;
                  if (к != null && who.sendTo(к)) {
                     this.trip = who.trip();
                     this.посылка.послал(who, ягода);
                     return;
                  }

                  if (this.низ == null) {
                     this.низ = this.подЛозой(мир, who);
                     if (this.низ == null) {
                        this.недостать(who, мир, "под лозой встать негде");
                        return;
                     }
                  }

                  if (who.getBlockPos().equals(this.низ) && who.isOnGround()) {
                     int высота = MathHelper.ceil((double)this.лоза.getY() + (double)0.5F - 2.3000000000000003 - (double)((float)this.низ.getY() + who.getStandingEyeHeight()));
                     this.столб = высота > 6 ? null : Pillar.вверх(who, мир, Math.max(1, высота));
                     if (this.столб == null) {
                        this.недостать(who, мир, высота > 6 ? "высоко, столб в " + высота : "столб не поставить");
                        return;
                     }

                     who.stop();
                     this.шаг = Ягоды.Шаг.СТРОИТ;
                     McFriend.LOGGER.info("Боря: ягоды высоко — строю столб в {} под лозой, {}", высота, this.низ.toShortString());
                     return;
                  }

                  if (!who.sendTo(this.низ)) {
                     this.недостать(who, мир, "под лозу не дойти");
                     return;
                  }

                  this.trip = who.trip();
                  this.посылка.послал(who, ягода);
                  return;
               }

               this.рвать(who, мир, что);
               return;
            }

            this.слезтьИли(who, мир);
            return;
         }
      }

   }

   private void рвать(BoryaEntity who, ServerWorld мир, BlockState что) {
      if (this.шаг == Ягоды.Шаг.СТРОИТ && this.столб != null) {
         this.столб.держать(who);
      } else {
         who.stop();
      }

      if (!this.спросил) {
         this.спросил = true;
         if (впервые(who)) {
            this.засвечусь = who.getRandom().nextInt(6) == 0;
            Set<String> метки = this.засвечусь ? Set.of("засвечусь") : Set.of();
            if (Remark.сказать(who, Lines.ШАХТА_ЯГОДЫ_ЧТО, this, метки, метки)) {
               return;
            }

            this.засвечусь = false;
         }
      }

      if (!who.bubble().моя(this)) {
         this.сбить(мир, who, что);
      }
   }

   private void слезтьИли(BoryaEntity who, ServerWorld мир) {
      if (this.столб != null) {
         this.шаг = Ягоды.Шаг.РАЗБИРАЕТ;
      } else {
         this.дальше(who, мир);
      }
   }

   private void дальше(BoryaEntity who, ServerWorld мир) {
      double сыт = Поесть.сытость(who);
      boolean ещё = this.ест && сыт < (double)7.0F && Поесть.выбрать(who, сыт).isEmpty() && who.age - this.с < 800;
      BlockPos следующая = ещё ? лоза(мир, who) : null;
      if (следующая == null) {
         this.кончил = true;
      } else {
         this.лоза = следующая;
         this.впервые = false;
         this.кЛозе();
      }
   }

   private void бросить(BoryaEntity who, ServerWorld мир) {
      this.впервые = false;
      this.ест = false;
      if (this.столб != null) {
         this.шаг = Ягоды.Шаг.РАЗБИРАЕТ;
      } else {
         this.кончил = true;
      }
   }

   private void недостать(BoryaEntity who, ServerWorld мир, String почему) {
      НЕ_ДОСТАТЬ.put(this.лоза, мир.getTime() + 1200L);
      McFriend.LOGGER.info("Боря: до ягод в {} не достать — {}", this.лоза.toShortString(), почему);
      if (this.столб != null && !this.столб.блоки.isEmpty()) {
         this.шаг = Ягоды.Шаг.РАЗБИРАЕТ;
      } else {
         this.столб = null;
         this.дальше(who, мир);
      }
   }

   private BlockPos гдеВстать(ServerWorld мир, BoryaEntity who) {
      BlockPos лучшая = null;

      for(BlockPos к : BlockPos.iterate(this.лоза.method_10069(-2, -4, -2), this.лоза.method_10069(2, 0, 2))) {
         if (Terrain.standable(мир, к, (double)who.getHeight()) && !(Vec3d.ofBottomCenter(к).add((double)0.0F, (double)who.getStandingEyeHeight(), (double)0.0F).distanceTo(Vec3d.ofCenter(this.лоза)) > 2.4) && (лучшая == null || к.getSquaredDistance(who.getBlockPos()) < лучшая.getSquaredDistance(who.getBlockPos()))) {
            лучшая = к.toImmutable();
         }
      }

      return лучшая;
   }

   private BlockPos подЛозой(ServerWorld мир, BoryaEntity who) {
      for(int dy = 1; dy <= 12; ++dy) {
         BlockPos к = this.лоза.method_10087(dy);
         if (Terrain.standable(мир, к, (double)who.getHeight())) {
            return к.toImmutable();
         }

         if (!мир.getBlockState(к).getCollisionShape(мир, к).isEmpty()) {
            return null;
         }
      }

      return null;
   }

   private void сбить(ServerWorld мир, BoryaEntity who, BlockState что) {
      who.swingHand(Hand.field_5808);
      CaveVines.pickBerries(who, что, мир, this.лоза);
      this.сбилВ = мир.getTime();
      this.поднимаетС = this.сбилВ;
      this.ягодаВнизу = false;
      this.шаг = Ягоды.Шаг.ПОДБИРАЕТ;
      Vec3d откуда = Vec3d.ofCenter(this.лоза);
      who.хочу("ягоды", (лежит) -> лежит.getStack().isOf(Items.field_28659) && лежит.getPos().distanceTo(откуда) <= (double)6.0F, this.сбилВ + 800L);
      McFriend.LOGGER.info("Боря: сбил светящуюся ягоду с лозы {} — подниму и съем", this.лоза.toShortString());
   }

   private ItemEntity упавшая(ServerWorld мир, BoryaEntity who) {
      Vec3d откуда = Vec3d.ofCenter(this.лоза);
      ItemEntity лучшая = null;

      for(ItemEntity лежит : мир.getEntitiesByClass(ItemEntity.class, (new Box(this.лоза)).expand((double)6.0F), (л) -> л.isAlive() && л.getStack().isOf(Items.field_28659) && л.getPos().distanceTo(откуда) <= (double)6.0F)) {
         if (лучшая == null || лежит.squaredDistanceTo(who) < лучшая.squaredDistanceTo(who)) {
            лучшая = лежит;
         }
      }

      return лучшая;
   }

   private void подбирать(BoryaEntity who, ServerWorld мир) {
      if (this.столб != null) {
         this.столб.держать(who);
      }

      BoryaEntity.Подобрал п = who.подобрал();
      if (п != null && п.что().isOf(Items.field_28659) && п.когда() >= this.сбилВ) {
         who.неХочу("ягоды");
         this.начатьЖевать(who, мир);
      } else {
         ItemEntity лежит = this.упавшая(мир, who);
         long ждёт = мир.getTime() - this.поднимаетС;
         if ((лежит != null || ждёт <= 20L) && ждёт <= 160L) {
            if (лежит != null) {
               Gaze.глазами(who, (Entity)лежит);
               if (лежит.isOnGround()) {
                  if (this.столб != null) {
                     if (лежит.getY() < who.getY() - 0.6) {
                        McFriend.LOGGER.info("Боря: ягода упала мимо столба — слезаю за ней");
                        this.ягодаВнизу = true;
                        this.шаг = Ягоды.Шаг.РАЗБИРАЕТ;
                     }

                  } else {
                     if ((double)who.distanceTo(лежит) > 1.2 && this.посылка.пора(who, лежит.getPos(), (double)1.5F)) {
                        this.посылка.отметить(who);
                        if (who.sendTo(лежит.getBlockPos())) {
                           this.trip = who.trip();
                           this.посылка.послал(who, лежит.getPos());
                        }
                     }

                  }
               }
            }
         } else {
            who.неХочу("ягоды");
            McFriend.LOGGER.info("Боря: сбитую ягоду не поднял — {}", лежит == null ? "её нет" : "не достать, в " + лежит.getBlockPos().toShortString());
            this.слезтьИли(who, мир);
         }
      }
   }

   private void начатьЖевать(BoryaEntity who, ServerWorld мир) {
      this.вМешке = ItemStack.EMPTY;
      Inventory мешок = who.bag();

      for(int i = 0; i < мешок.size(); ++i) {
         if (мешок.getStack(i).isOf(Items.field_28659)) {
            this.вМешке = мешок.getStack(i);
            break;
         }
      }

      if (this.вМешке.isEmpty()) {
         McFriend.LOGGER.info("Боря: поднятой ягоды в мешке нет — без неё");
         this.слезтьИли(who, мир);
      } else {
         if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
            this.trip = -1;
         }

         this.шаг = Ягоды.Шаг.ЖУЁТ;
         this.вРуке = false;
         this.костюм = ItemStack.EMPTY;
         ItemStack держал = who.getMainHandStack();
         ItemStack неВлезло = держал.isEmpty() ? ItemStack.EMPTY : who.stow(держал);
         if (неВлезло.isEmpty()) {
            this.костюм = this.вМешке.copyWithCount(1);
            who.setStackInHand(Hand.field_5808, this.костюм);
            who.setEquipmentDropChance(EquipmentSlot.field_6173, 0.0F);
            this.вРуке = true;
         } else {
            who.setStackInHand(Hand.field_5808, неВлезло);
         }

         this.пауза = Settings.get().eatPause();
         this.ждал = 0;
         this.жевал = 0;
         this.жевать = Math.max(1, Food.chewTicks(this.вМешке) - 1);
         McFriend.LOGGER.info("Боря: поднял светящуюся ягоду — жую");
      }
   }

   private void жевать(BoryaEntity who, ServerWorld мир) {
      if (this.столб != null) {
         this.столб.держать(who);
      }

      if (this.ждал < this.пауза) {
         ++this.ждал;
         if (this.ждал == this.пауза && this.вРуке) {
            who.setCurrentHand(Hand.field_5808);
         }

      } else if (++this.жевал >= this.жевать) {
         if (this.вРуке && !who.isUsingItem()) {
            this.снятьКостюм(who);
            this.съел = true;
            this.шаг = Ягоды.Шаг.РВЁТ;
         } else {
            if (this.вРуке) {
               who.clearActiveItem();
            }

            double даёт = Food.eat(who.bag(), this.вМешке);
            Meter сытость = who.meters().get("сытость");
            if (сытость != null) {
               сытость.add(даёт);
            }

            who.усталость().поел(who);
            мир.playSound((PlayerEntity)null, who.getX(), who.getY(), who.getZ(), SoundEvents.field_19149, SoundCategory.field_15254, 0.4F, 1.0F);
            this.снятьКостюм(who);
            this.съел = true;
            ++this.съедено;
            this.шаг = Ягоды.Шаг.РВЁТ;
            McFriend.LOGGER.info("Боря: съел светящуюся ягоду — сытости прибыло {}, стало {}", String.format(Locale.ROOT, "%.1f", даёт), String.format(Locale.ROOT, "%.1f", Поесть.сытость(who)));
            boolean послеВопроса = who.met().встреч(Lines.ШАХТА_ЯГОДЫ_СЪЕЛ) == 0 || this.засвечусь;
            if (послеВопроса || who.getRandom().nextInt(3) == 0) {
               Set<String> метки = this.засвечусь ? Set.of("засвечусь") : Set.of();
               Remark.сказать(who, Lines.ШАХТА_ЯГОДЫ_СЪЕЛ, this, метки, метки);
            }

         }
      }
   }

   public boolean done(BoryaEntity who) {
      return this.кончил || who.age - this.с > 800 && this.столб == null;
   }

   private void снятьКостюм(BoryaEntity who) {
      this.вМешке = ItemStack.EMPTY;
      if (this.вРуке) {
         this.вРуке = false;
         if (who.isUsingItem()) {
            who.clearActiveItem();
         }

         if (who.getMainHandStack() == this.костюм) {
            who.setStackInHand(Hand.field_5808, ItemStack.EMPTY);
            who.setEquipmentDropChance(EquipmentSlot.field_6173, 2.0F);
         } else {
            Inventory мешок = who.bag();

            for(int i = 0; i < мешок.size(); ++i) {
               if (мешок.getStack(i) == this.костюм) {
                  мешок.setStack(i, ItemStack.EMPTY);
                  break;
               }
            }
         }

         this.костюм = ItemStack.EMPTY;
      }
   }

   public void end(BoryaEntity who) {
      if (this.trip >= 0 && who.trip() == this.trip) {
         who.stop();
      }

      who.неХочу("ягоды");
      this.снятьКостюм(who);
      who.строить(false);
      who.копатьЗаБлоками(false);
      if (this.лоза != null) {
         Gaze.отпустить(who, Vec3d.ofCenter(this.лоза));
      }

      this.лоза = null;
      this.ты = null;
      this.trip = -1;
      this.столб = null;
      this.низ = null;
   }

   private static enum Шаг {
      ИДЁТ,
      СТРОИТ,
      РВЁТ,
      ПОДБИРАЕТ,
      ЖУЁТ,
      РАЗБИРАЕТ;

      // $FF: synthetic method
      private static Шаг[] $values() {
         return new Шаг[]{ИДЁТ, СТРОИТ, РВЁТ, ПОДБИРАЕТ, ЖУЁТ, РАЗБИРАЕТ};
      }
   }
}
