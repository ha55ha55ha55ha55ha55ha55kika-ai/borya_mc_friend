package net.donila.friend.task;

import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction.Axis;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeEvents;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Zones;

final class Tell implements Task {
   static final int RANK = 1;
   static final double БЛИЗКО = (double)2.5F;
   static final double БЛИЗКО_ЗАПАС = (double)1.0F;
   static final double ИЗ_СЕРЕДИНЫ = (double)8.0F;
   static final int INNER = 1;
   static final int OUTER = 2;
   static final int DOWN = 4;
   static final int UP = 3;
   static final int ОТ_СТЕНЫ = 2;
   static final int ДО_ПОСТРОЙКИ = 3;
   static final int ПОЛ_НИЖЕ = 3;
   static final double ДОШЁЛ = 0.6;
   static final double ПОЧТИ_ДОШЁЛ = (double)2.5F;
   static final int БЛОКОВ_ДО = 4096;
   static final double REAIM = (double)2.0F;
   static final int CHECK = 10;
   static final int GIVE_UP = 600;
   static final int REST = 40;
   static final int ДЕРЖАТЬ = 20;
   static final int ДОВЕРНУТЬСЯ = 30;
   static final int ВЕЩЕЙ = 10;
   static final int ВЗГЛЯДОВ = 4;
   private static final double[] ПОДЪЁМ = new double[]{0.15, -0.1, (double)0.25F, (double)0.0F};
   static final double КОМНАТА = (double)12.0F;
   static final double ВДАЛЬ = (double)6.0F;
   static final int ИСКАТЬ_ВИДНЫЙ = 16;
   static final int ПОСЛЕ_ВЗГЛЯДА = 10;
   private Шаг шаг;
   private PlayerEntity player;
   private BlockPos aim;
   private Vec3d aimedFrom;
   private int trip;
   private boolean walking;
   private int walked;
   private int rest;
   private int nextCheck;
   private int nextLook;
   private BlockPos место;
   private boolean вКомнате;
   private Set<BlockPos> комната;
   private List<BlockPos> блоки;
   private HomeEvents.Сказано готово;
   private List<Взгляд> взгляды;
   private int номер;
   private int едет;
   private int держит;
   private boolean осмотрелся;
   private boolean изДома;
   private boolean сказал;
   private HomeEvents.Сказано сказано;
   private boolean глаза;

   Tell() {
      this.шаг = Tell.Шаг.ЗАЙТИ;
      this.trip = -1;
      this.комната = Set.of();
      this.блоки = List.of();
      this.взгляды = List.of();
   }

   public String name() {
      return "сказать тебе";
   }

   public int rank() {
      return 1;
   }

   public String doing() {
      String var10000;
      switch (this.шаг.ordinal()) {
         case 0 -> var10000 = this.вКомнате ? "идёт в дом" : "идёт к постройке";
         case 1 -> var10000 = "осматривается";
         case 2 -> var10000 = this.rest > 0 ? "пережидает" : (this.walking ? "идёт к тебе" : "рядом");
         case 3 -> var10000 = "поворачивается к тебе";
         case 4 -> var10000 = "говорит тебе";
         case 5 -> var10000 = "не дойти, ждёт минуту";
         default -> throw new MatchException((String)null, (Throwable)null);
      }

      return var10000;
   }

   public boolean claims(BoryaEntity who) {
      HomeEvents события = who.событияДома();
      if (события.ждёт() && !события.отложена(who.getWorld().getTime())) {
         if (who.злится()) {
            return false;
         } else if (!who.погода().снаружиДождь() && !who.погода().вСухомУДождя() || who.погода().вУкрытии() && вДоме(who, события)) {
            this.look(who);
            return this.player != null && события.тыУПостройки(this.player) && !who.bubble().говорит() && !who.шахта().нельзяЗаТобой();
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static boolean вДоме(BoryaEntity who, HomeEvents события) {
      Zones.Зона з = события.зона();
      return з != null && who.getY() >= (double)(з.низ() - 1) && who.getY() <= (double)(з.верх() + 1) && HomeGuess.внутри(з, who.getX(), who.getZ());
   }

   public void begin(BoryaEntity who) {
      this.шаг = Tell.Шаг.ЗАЙТИ;
      this.aim = null;
      this.aimedFrom = null;
      this.trip = -1;
      this.walking = false;
      this.walked = 0;
      this.rest = 0;
      this.nextCheck = 0;
      this.готово = null;
      this.взгляды = List.of();
      this.номер = 0;
      this.осмотрелся = false;
      this.изДома = false;
      this.сказал = false;
      this.сказано = null;
      this.глаза = false;
      this.гдеВстать(who);
      if (this.место == null) {
         McFriend.LOGGER.info("Боря: иду сказать тебе — у постройки встать негде, осмотрюсь у тебя; ты в {} бл", String.format("%.0f", who.distanceTo(this.player)));
         this.шаг = Tell.Шаг.К_ТЕБЕ;
      } else {
         McFriend.LOGGER.info("Боря: иду сказать тебе — сперва {} {}; ты в {} бл", new Object[]{this.вКомнате ? "в дом, в середину, мест в комнате " + this.комната.size() + ", —" : "к постройке, комнаты нет, —", this.место.toShortString(), String.format("%.0f", who.distanceTo(this.player))});
         if (this.дошёл(who, false)) {
            this.осмотреться(who);
         } else {
            who.безЛопаты(true);
            who.hurry(true);
            who.вплавь(true);
            if (!who.sendTo(this.место)) {
               this.отложить(who, "дороги нет");
            } else {
               this.trip = who.trip();
               this.walking = true;
               this.walked = 0;
            }
         }
      }
   }

   public boolean done(BoryaEntity who) {
      if (this.шаг == Tell.Шаг.ОТЛОЖИЛ) {
         return true;
      } else if (this.шаг == Tell.Шаг.ГОВОРИТ) {
         return !this.сказал || !who.bubble().моя(this);
      } else {
         return this.player == null || !who.событияДома().ждёт() || !who.событияДома().тыУПостройки(this.player);
      }
   }

   public void end(BoryaEntity who) {
      this.спугнули(who);
      who.событияДома().договорил();
      if (this.mine(who)) {
         who.stop();
      }

      who.hurry(false);
      who.вплавь(false);
      who.безЛопаты(false);
      this.отпуститьГлаза(who);
      this.aim = null;
      this.aimedFrom = null;
      this.trip = -1;
      this.walking = false;
   }

   public void tick(BoryaEntity who) {
      if (this.player != null && this.player.getWorld() != who.getWorld()) {
         this.player = null;
      }

      this.look(who);
      if (this.player != null) {
         switch (this.шаг.ordinal()) {
            case 0:
               this.заходит(who);
               break;
            case 1:
               this.осматривает(who);
               break;
            case 2:
               this.кТебе(who);
               break;
            case 3:
               this.поворачивается(who);
            case 4:
            case 5:
         }

      }
   }

   private void гдеВстать(BoryaEntity who) {
      this.место = null;
      this.вКомнате = false;
      this.комната = Set.of();
      this.блоки = List.of();
      Zones.Зона з = who.событияДома().зона();
      if (з != null) {
         World var4 = who.getWorld();
         if (var4 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var4;
            List<BlockPos> места = HomeGuess.места(мир, з, (double)who.getHeight());
            if (!места.isEmpty()) {
               this.вКомнате = true;
               this.комната = new HashSet(места);
               this.место = середина(места, this.player);
               return;
            }

            this.блоки = блоки(мир, з);
            this.место = this.уПостройки(who, мир, з);
            return;
         }
      }

   }

   private static BlockPos середина(List<BlockPos> места, PlayerEntity ты) {
      double x = (double)0.0F;
      double y = (double)0.0F;
      double z = (double)0.0F;

      for(BlockPos p : места) {
         x += (double)p.getX() + (double)0.5F;
         y += (double)p.getY();
         z += (double)p.getZ() + (double)0.5F;
      }

      x /= (double)места.size();
      y /= (double)места.size();
      z /= (double)места.size();
      BlockPos твоя = ты == null ? null : ты.getBlockPos();
      BlockPos лучше = null;
      double ближе = Double.MAX_VALUE;

      for(BlockPos p : места) {
         if (!p.equals(твоя)) {
            double dx = (double)p.getX() + (double)0.5F - x;
            double dy = (double)p.getY() - y;
            double dz = (double)p.getZ() + (double)0.5F - z;
            double даль = dx * dx + dy * dy + dz * dz;
            if (даль < ближе) {
               ближе = даль;
               лучше = p;
            }
         }
      }

      return лучше;
   }

   private BlockPos уПостройки(BoryaEntity who, ServerWorld мир, Zones.Зона з) {
      if (this.блоки.isEmpty()) {
         return null;
      } else {
         int x0 = Integer.MAX_VALUE;
         int x1 = Integer.MIN_VALUE;
         int z0 = Integer.MAX_VALUE;
         int z1 = Integer.MIN_VALUE;
         List<BlockPos> стены = new ArrayList();

         for(BlockPos p : this.блоки) {
            x0 = Math.min(x0, p.getX());
            x1 = Math.max(x1, p.getX());
            z0 = Math.min(z0, p.getZ());
            z1 = Math.max(z1, p.getZ());
            if (стена(мир, p)) {
               стены.add(p);
            }
         }

         Vec3d с = центр(this.блоки);
         Spots.Columns колонны = Spots.of(мир);
         BlockPos твоя = this.player == null ? null : this.player.getBlockPos();
         BlockPos лучше = null;
         double ближе = Double.MAX_VALUE;
         double кБоре = Double.MAX_VALUE;

         for(int x = x0 - 3; x <= x1 + 3; ++x) {
            for(int z = z0 - 3; z <= z1 + 3; ++z) {
               if (колонны.loaded(x, z)) {
                  BlockPos ноги = Spots.ground(мир, x, z, з.низ(), 3, 1, (double)who.getHeight());
                  if (ноги != null && !ноги.equals(твоя) && до(стены, ноги, true) >= 2 && до(this.блоки, ноги, false) <= 3) {
                     double dx = (double)x + (double)0.5F - с.x;
                     double dz = (double)z + (double)0.5F - с.z;
                     double даль = dx * dx + dz * dz;
                     double боря = ноги.getSquaredDistance(who.getBlockPos());
                     if (даль < ближе - 1.0E-6 || даль < ближе + 1.0E-6 && боря < кБоре) {
                        лучше = ноги;
                        ближе = даль;
                        кБоре = боря;
                     }
                  }
               }
            }
         }

         return лучше;
      }
   }

   private static int до(List<BlockPos> блоки, BlockPos ноги, boolean вРост) {
      int ближе = Integer.MAX_VALUE;

      for(BlockPos p : блоки) {
         if (!вРост || p.getY() >= ноги.getY() && p.getY() <= ноги.getY() + 1) {
            ближе = Math.min(ближе, Math.max(Math.abs(p.getX() - ноги.getX()), Math.abs(p.getZ() - ноги.getZ())));
         }
      }

      return ближе;
   }

   private static boolean стена(ServerWorld мир, BlockPos p) {
      BlockState s = мир.getBlockState(p);
      if (!HomeGuess.мебель(s) && !(s.getBlock() instanceof DoorBlock) && s.getLuminance() <= 0) {
         VoxelShape форма = s.getCollisionShape(мир, p);
         return !форма.isEmpty() && форма.getMax(Axis.field_11052) > (double)0.5F;
      } else {
         return false;
      }
   }

   private static List<BlockPos> блоки(ServerWorld мир, Zones.Зона з) {
      Placed отметки = Placed.of(мир);
      List<BlockPos> блоки = new ArrayList();
      int x0 = Integer.MAX_VALUE;
      int x1 = Integer.MIN_VALUE;
      int z0 = Integer.MAX_VALUE;
      int z1 = Integer.MIN_VALUE;

      for(int i = 0; i < з.x().length; ++i) {
         x0 = Math.min(x0, (int)Math.floor(з.x()[i]));
         x1 = Math.max(x1, (int)Math.ceil(з.x()[i]));
         z0 = Math.min(z0, (int)Math.floor(з.z()[i]));
         z1 = Math.max(z1, (int)Math.ceil(з.z()[i]));
      }

      for(int y = з.низ(); y < з.верх(); ++y) {
         for(int x = x0; x < x1; ++x) {
            for(int z = z0; z < z1; ++z) {
               if (HomeGuess.внутри(з, (double)x + (double)0.5F, (double)z + (double)0.5F)) {
                  BlockPos p = new BlockPos(x, y, z);
                  if (отметки.есть(p)) {
                     блоки.add(p);
                     if (блоки.size() >= 4096) {
                        return блоки;
                     }
                  }
               }
            }
         }
      }

      return блоки;
   }

   private void заходит(BoryaEntity who) {
      if (this.дошёл(who, false)) {
         if (this.mine(who)) {
            who.stop();
         }

         this.walking = false;
         this.осмотреться(who);
      } else if (!this.mine(who)) {
         this.walking = false;
         if (this.дошёл(who, true)) {
            this.осмотреться(who);
         } else {
            this.отложить(who, String.format("ноги встали в %.0f бл от места", Math.sqrt(who.getBlockPos().getSquaredDistance(this.место))));
         }

      } else {
         if (++this.walked > 600) {
            this.отложить(who, "за 30 с не дошёл");
         }

      }
   }

   private boolean дошёл(BoryaEntity who, boolean почти) {
      if (this.место == null) {
         return false;
      } else {
         BlockPos тут = who.getBlockPos();
         if (this.вКомнате) {
            if (!this.комната.contains(тут)) {
               return false;
            }

            if (почти) {
               return true;
            }
         }

         double dx = who.getX() - ((double)this.место.getX() + (double)0.5F);
         double dz = who.getZ() - ((double)this.место.getZ() + (double)0.5F);
         return Math.abs(тут.getY() - this.место.getY()) <= 1 && Math.hypot(dx, dz) <= (почти ? (double)2.5F : 0.6);
      }
   }

   private void отложить(BoryaEntity who, String почему) {
      if (this.mine(who)) {
         who.stop();
      }

      this.walking = false;
      this.шаг = Tell.Шаг.ОТЛОЖИЛ;
      who.событияДома().отложить(who.getWorld().getTime());
      McFriend.LOGGER.info("Боря: {} — {}; реплика подождёт минуту", this.вКомнате ? "в дом не пройти" : "к постройке не подойти", почему);
   }

   private void осмотреться(BoryaEntity who) {
      this.шаг = Tell.Шаг.ОСМОТР;
      this.готово = who.событияДома().приготовить(who);
      if (this.готово != null) {
         List<Взгляд> взгляды = new ArrayList();
         if (this.готово.фраза().наВещи()) {
            for(HomeEvents.Вещь вещь : this.какиеВещи(who)) {
               взгляды.add(new Взгляд(вещь.где(), вещь));
            }

            McFriend.LOGGER.info("Боря: осматриваю новые вещи — {} из {}", взгляды.size(), this.готово.вещи().size());
         }

         if (взгляды.isEmpty()) {
            List<Vec3d> точки = this.вКомнате ? this.комнату(who) : this.постройку(who);

            for(Vec3d точка : точки) {
               взгляды.add(new Взгляд(точка, (HomeEvents.Вещь)null));
            }

            McFriend.LOGGER.info("Боря: оглядываю {} — взглядов {}", this.вКомнате ? "комнату" : "постройку", точки.size());
         }

         Vec3d глаза = who.getEyePos();
         Круг круг = this.круг(who);
         взгляды.sort(Comparator.comparingDouble((в) -> круг.где(глаза, в.где())));
         this.взгляды = взгляды;
         this.глаза = true;
         this.смотретьНа(who, 0);
      }
   }

   private List<HomeEvents.Вещь> какиеВещи(BoryaEntity who) {
      List<HomeEvents.Вещь> видно = new ArrayList();

      for(HomeEvents.Вещь вещь : this.готово.вещи()) {
         if (видна(who, вещь)) {
            видно.add(вещь);
            if (видно.size() >= 10) {
               break;
            }
         }
      }

      return видно;
   }

   private static boolean видна(BoryaEntity who, HomeEvents.Вещь вещь) {
      for(long клетка : вещь.клетки()) {
         if (Sights.видноВКлетке(who, BlockPos.fromLong(клетка))) {
            return true;
         }
      }

      return false;
   }

   private List<Vec3d> комнату(BoryaEntity who) {
      Vec3d глаза = who.getEyePos();
      double кТебе = Math.atan2(this.player.getZ() - глаза.z, this.player.getX() - глаза.x);
      List<Vec3d> точки = new ArrayList();

      for(int i = 1; i <= 4; ++i) {
         double угол = кТебе + (double)i * (double)2.0F * Math.PI / (double)5.0F;
         Vec3d куда = (new Vec3d(Math.cos(угол), ПОДЪЁМ[(i - 1) % ПОДЪЁМ.length], Math.sin(угол))).normalize();
         BlockHitResult стена = who.getWorld().raycast(new RaycastContext(глаза, глаза.add(куда.multiply((double)12.0F)), ShapeType.field_23142, FluidHandling.field_1348, who));
         точки.add(стена.getType() == Type.field_1333 ? глаза.add(куда.multiply((double)6.0F)) : стена.getPos());
      }

      return точки;
   }

   private List<Vec3d> постройку(BoryaEntity who) {
      if (this.блоки.isEmpty() && who.событияДома().зона() != null) {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            this.блоки = блоки(мир, who.событияДома().зона());
         }
      }

      if (this.блоки.isEmpty()) {
         return List.of();
      } else {
         Vec3d глаза = who.getEyePos();
         Круг круг = this.круг(who);
         List<BlockPos> поКругу = new ArrayList(this.блоки);
         поКругу.sort(Comparator.comparingDouble((p) -> круг.где(глаза, Vec3d.ofCenter(p))));
         List<Vec3d> точки = new ArrayList();
         int n = поКругу.size();

         for(int i = 0; i < 4; ++i) {
            int k = n == 1 ? 0 : (int)Math.round((double)(i * (n - 1)) / (double)3.0F);
            Vec3d точка = видный(who, поКругу, k);
            if (точка != null && !точки.contains(точка)) {
               точки.add(точка);
            }
         }

         return точки;
      }
   }

   private static Vec3d видный(BoryaEntity who, List<BlockPos> поКругу, int k) {
      for(int шаг = 0; шаг <= 16; ++шаг) {
         for(int i : new int[]{k + шаг, k - шаг}) {
            if (i >= 0 && i < поКругу.size() && Sights.видноВКлетке(who, (BlockPos)поКругу.get(i))) {
               return Vec3d.ofCenter((Vec3i)поКругу.get(i));
            }
         }
      }

      return null;
   }

   private Круг круг(BoryaEntity who) {
      Vec3d глаза = who.getEyePos();
      Zones.Зона з = who.событияДома().зона();
      boolean внутри = this.вКомнате || this.блоки.isEmpty() || з != null && HomeGuess.внутри(з, who.getX(), who.getZ());
      return new Круг(угол(глаза, внутри ? this.player.getPos() : центр(this.блоки)), внутри);
   }

   private void смотретьНа(BoryaEntity who, int номер) {
      this.номер = номер;
      this.едет = 0;
      this.держит = -1;
      if (номер < this.взгляды.size()) {
         who.eyes().смотреть(((Взгляд)this.взгляды.get(номер)).где(), false);
      }

   }

   private void осматривает(BoryaEntity who) {
      if (this.готово != null) {
         if (this.номер >= this.взгляды.size()) {
            this.осмотрелся = true;
            this.послеОсмотра(who);
         } else if (this.держит >= 0) {
            if (++this.держит >= 20) {
               Взгляд в = (Взгляд)this.взгляды.get(this.номер);
               if (в.вещь() != null) {
                  this.готово.осмотрел(в.вещь());
               }

               this.смотретьНа(who, this.номер + 1);
            }
         } else {
            if (who.eyes().наЦели() || ++this.едет >= 30) {
               this.держит = 0;
            }

         }
      }
   }

   private void послеОсмотра(BoryaEntity who) {
      if (this.рядом(who, (double)0.0F)) {
         this.повернуться(who, false);
      } else if (this.изДома(who)) {
         this.повернуться(who, true);
      } else {
         McFriend.LOGGER.info("Боря: осмотрелся — иду к тебе, ты в {} бл{}", String.format("%.1f", who.distanceTo(this.player)), who.событияДома().тыВДоме(this.player) ? "" : ", не в доме");
         this.шаг = Tell.Шаг.К_ТЕБЕ;
         this.отпуститьГлаза(who);
         who.безЛопаты(false);
      }
   }

   private boolean рядом(BoryaEntity who, double запас) {
      return (double)who.distanceTo(this.player) <= (double)2.5F + запас && Sights.видно(who, this.player);
   }

   private boolean изДома(BoryaEntity who) {
      boolean вДоме = who.событияДома().тыВДоме(this.player) || this.комната.contains(this.player.getBlockPos());
      return вДоме && (double)who.distanceTo(this.player) <= (double)8.0F && Sights.видно(who, this.player);
   }

   private void повернуться(BoryaEntity who, boolean изДома) {
      this.шаг = Tell.Шаг.ПОВОРОТ;
      this.изДома = изДома;
      this.глаза = true;
      this.едет = 0;
      this.держит = -1;
      who.eyes().смотреть(this.player);
   }

   private void поворачивается(BoryaEntity who) {
      label33: {
         if (this.изДома) {
            if (!this.изДома(who)) {
               break label33;
            }
         } else if (!this.рядом(who, (double)1.0F)) {
            break label33;
         }

         who.eyes().смотреть(this.player);
         if (this.держит >= 0) {
            if (++this.держит >= 10) {
               this.сказать(who);
            }

            return;
         }

         if (who.eyes().наЦели() || ++this.едет >= 30) {
            this.держит = 0;
         }

         return;
      }

      this.шаг = Tell.Шаг.К_ТЕБЕ;
      this.отпуститьГлаза(who);
      who.безЛопаты(false);
   }

   private void сказать(BoryaEntity who) {
      McFriend.LOGGER.info("Боря: {} — {} бл, говорю", this.изДома ? "говорю из дома" : "дошёл до тебя", String.format("%.1f", who.distanceTo(this.player)));
      this.сказано = who.событияДома().сказатьТебе(who, this);
      this.сказал = this.сказано != null;
      this.шаг = Tell.Шаг.ГОВОРИТ;
      if (this.сказано != null) {
         who.событияДома().говорит(this.сказано);
      }

   }

   private void спугнули(BoryaEntity who) {
      Task кто = who.tasks().вытесняет();
      if ((кто instanceof Fear || кто instanceof Boom || кто instanceof Foe) && this.шаг != Tell.Шаг.ОТЛОЖИЛ) {
         long сейчас = who.getWorld().getTime();
         if (this.шаг == Tell.Шаг.ГОВОРИТ) {
            if (this.сказано != null) {
               this.сказано.несказано(сейчас);
               McFriend.LOGGER.info("Боря: спугнули на полуслове («{}») — через минуту скажу то же", кто.name());
            }

         } else {
            if (who.событияДома().ждёт()) {
               who.событияДома().отложить(сейчас);
               McFriend.LOGGER.info("Боря: спугнули («{}») — скажу через минуту", кто.name());
            }

         }
      }
   }

   private void кТебе(BoryaEntity who) {
      Gaze.глазами(who, (Entity)this.player);
      this.глаза = true;
      if (this.rest > 0) {
         --this.rest;
      } else if (this.рядом(who, (double)0.0F)) {
         if (this.mine(who)) {
            who.stop();
         }

         who.hurry(false);
         this.walking = false;
         this.aim = null;
         if (this.осмотрелся) {
            this.повернуться(who, false);
         } else {
            this.осмотреться(who);
         }

      } else if (this.walking && this.mine(who)) {
         this.onTheWay(who);
      } else {
         this.aimAt(who);
      }
   }

   private void onTheWay(BoryaEntity who) {
      if (++this.walked > 600) {
         McFriend.LOGGER.info("Боря: до тебя не дойти, пережду");
         this.pause(who);
      } else if (who.age >= this.nextCheck) {
         this.nextCheck = who.age + 10;
         if (this.aimedFrom != null && this.player.getPos().squaredDistanceTo(this.aimedFrom) > (double)4.0F) {
            this.aimAt(who);
         }

      }
   }

   private void aimAt(BoryaEntity who) {
      PlayerEntity ты = this.player;
      Spots.Columns колонны = Spots.of(who.getWorld());
      BlockPos spot = Spots.near(who.getWorld(), колонны, ты.getBlockPos(), 1, 2, 4, 3, who.getBlockPos(), (double)who.getHeight(), (место) -> Sights.видноОттуда(who, место, ты));
      if (spot == null) {
         spot = Spots.near(who.getWorld(), колонны, ты.getBlockPos(), 1, 2, 4, 3, who.getBlockPos(), (double)who.getHeight());
      }

      if (spot != null && !spot.equals(who.getBlockPos())) {
         who.hurry(true);
         who.вплавь(true);
         if (!who.sendTo(spot)) {
            this.pause(who);
         } else {
            this.aim = spot;
            this.aimedFrom = ты.getPos();
            this.trip = who.trip();
            this.walking = true;
            this.walked = 0;
            this.nextCheck = who.age + 10;
         }
      } else {
         this.pause(who);
      }
   }

   private void pause(BoryaEntity who) {
      if (this.mine(who)) {
         who.stop();
      }

      who.hurry(false);
      this.walking = false;
      this.aim = null;
      this.aimedFrom = null;
      this.trip = -1;
      this.rest = 40;
   }

   private boolean mine(BoryaEntity who) {
      return this.trip >= 0 && who.trip() == this.trip;
   }

   private void отпуститьГлаза(BoryaEntity who) {
      if (this.глаза) {
         who.eyes().отпустить();
         this.глаза = false;
      }

   }

   private static double угол(Vec3d от, Vec3d до) {
      return Math.toDegrees(Math.atan2(до.z - от.z, до.x - от.x));
   }

   private static Vec3d центр(List<BlockPos> блоки) {
      double x = (double)0.0F;
      double y = (double)0.0F;
      double z = (double)0.0F;

      for(BlockPos p : блоки) {
         x += (double)p.getX() + (double)0.5F;
         y += (double)p.getY() + (double)0.5F;
         z += (double)p.getZ() + (double)0.5F;
      }

      return new Vec3d(x / (double)блоки.size(), y / (double)блоки.size(), z / (double)блоки.size());
   }

   private void look(BoryaEntity who) {
      if (who.age >= this.nextLook || this.player == null) {
         this.nextLook = who.age + 10;
         this.player = who.getWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), (double)64.0F, (entity) -> EntityPredicates.EXCEPT_SPECTATOR.test(entity) && entity.isAlive());
      }
   }

   private static enum Шаг {
      ЗАЙТИ,
      ОСМОТР,
      К_ТЕБЕ,
      ПОВОРОТ,
      ГОВОРИТ,
      ОТЛОЖИЛ;

      // $FF: synthetic method
      private static Шаг[] $values() {
         return new Шаг[]{ЗАЙТИ, ОСМОТР, К_ТЕБЕ, ПОВОРОТ, ГОВОРИТ, ОТЛОЖИЛ};
      }
   }

   private static record Взгляд(Vec3d где, HomeEvents.Вещь вещь) {
   }

   private static record Круг(double опора, boolean кругом) {
      double где(Vec3d глаза, Vec3d точка) {
         double у = MathHelper.wrapDegrees(Tell.угол(глаза, точка) - this.опора);
         return this.кругом && у < (double)0.0F ? у + (double)360.0F : у;
      }
   }
}
