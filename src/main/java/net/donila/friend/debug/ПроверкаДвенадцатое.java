package net.donila.friend.debug;

import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.vehicle.AbstractMinecartEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap.Type;
import net.minecraft.world.World;

import java.lang.reflect.Field;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.OwnLoading;
import net.donila.friend.mind.Settings;

public final class ПроверкаДвенадцатое {
   static final int ПОЛЕ_X = 4780;
   static final int ПОЛЕ_Z = -3100;
   static final int СУША_X = 4604;
   static final int СУША_Z = -2876;
   static final int ДАЛЬ_X = 4366;
   static final int ДАЛЬ_Z = -2888;
   static final int У_МОРЯ_X = 1785;
   static final int У_МОРЯ_Z = -626;
   static final int ОЗЕРО_X = 4600;
   static final int ОЗЕРО_Z = -3150;
   static final BlockPos ДЕРЕВО = new BlockPos(1803, 70, -835);
   public static final List<Проверка.Пункт> ПУНКТЫ = List.of(new Проверка.Пункт("Проверка: еда от тебя, пока ищет зверя", "Боря голоден и ищет зверя, зверей вокруг нет. У тебя 4 жареные курицы. Подойди к Боре, пока он ищет, и кинь ему одну (Q), глядя на него, хоть на бегу.", "Бросает искать, идёт к курице и сразу берёт её, благодарит и ест. Пока ты не кинул, ходит по округе, ищет зверя.", (с) -> ПроверкаГолод.голодный(с, (double)4.0F, (б) -> тебе(с, new ItemStack(Items.field_8544, 4)))), new Проверка.Пункт("Проверка: долго шёл к тебе", "Боря в 70 блоках к западу от тебя и будто уже 10 минут идёт к тебе. «Иди за мной» включена. Стой на месте и жди, пока он дойдёт.", "Идёт к тебе (может незаметно появиться поближе). Подойдя, радостно говорит, что долго шёл, например «Наконец-то мы вместе! Я так скучал.». Один раз.", (с) -> с.поле(4780, -3100, 70).заТобой().через(5, (б) -> б.разлука().врозь(12040L))), new Проверка.Пункт("Проверка: под деревом после дождя", "Боря под тем самым деревом из игры, на острове. Ты на берегу в 210 блоках к югу. Идёт дождь, «Иди за мной» включена. Через 15 секунд дождь кончится. Открой окно на H и смотри.", "Кончился дождь, и Боря сразу выходит из-под дерева и идёт к тебе, дальше плывёт: в окне «Где он: в N блоках от тебя», и N становится меньше. На месте не стоит.", ПроверкаДвенадцатое::подДеревом), new Проверка.Пункт("Проверка: окно H, Боря издалека", "Боря в 240 блоках к западу и идёт к тебе, «Иди за мной» включена. Открой окно на H и смотри минуту.", "Боря в окне идёт ровно, без рывков. Голова смотрит туда, куда он идёт, а не в твою сторону. В рамке «Где он: в N блоках от тебя», N становится меньше.", (с) -> далеко(с).заТобой().через(3, ПроверкаДвенадцатое::неБылРядом)), new Проверка.Пункт("Проверка: окно H, Боря под водой", "Боря нырнул в озеро прямо у тебя. Сразу открой окно на H. Пока он глубоко, камера окна под водой; у поверхности опусти её мышью.", "Камера окна под водой: всё в синей дымке цвета воды, как в игре, видно ближе, неба нет. Сперва темнее и гуще, через несколько секунд светлее, как у тебя, когда ныряешь. Борю видно. Камера над водой: Борю видно сквозь воду, круглой дыры в воде нет.", (с) -> с.уОзера(4600, -3150).через(10, (б) -> {
         int y = рельеф(с.мир, 4600, -3150);
         б.requestTeleport((double)4600.5F, (double)(y - 4), (double)-3155.5F);
      })), new Проверка.Пункт("Проверка: окно H, вещи рядом с Борей", "Боря рядом и ждёт. Вокруг него вещи на земле, стрела, лодка, вагонетка и шарики опыта. Открой окно на H, покрути камеру мышью.", "В окне видно и вещи на земле (крутятся), и стрелу, и лодку, и вагонетку, и шарики опыта. Мир в окне виден дальше, чем раньше: до 30 блоков от Бори, потом дымка.", (с) -> рядом(с, 6).подождиМеня().через(20, ПроверкаДвенадцатое::вещиВокруг)), new Проверка.Пункт("Проверка: окно H, вещи у Бори издалека", "Боря в 240 блоках к западу, ждёт на месте, вокруг него вещи на земле, стрела, лодка, вагонетка и шарики опыта. Открой окно на H.", "Всё то же видно и издалека: вещи на земле, стрела, лодка, вагонетка, шарики опыта; Боря стоит ровно, без рывков.", (с) -> далеко(с).подождиМеня().через(40, ПроверкаДвенадцатое::вещиВокруг)), new Проверка.Пункт("Проверка: окно H, частицы рядом", "Боря рядом и ждёт, в двух шагах от него горит костёр. В руке у тебя лопата. Открой окно на H, посмотри на дым, потом закрой окно, вскопай пару блоков земли рядом с Борей и снова открой окно.", "В окне виден дым костра. Когда копаешь рядом с Борей, в окне видно, как летят крошки земли (открой окно сразу после удара).", (с) -> рядом(с, 4).подождиМеня().вРуку(Items.field_8699).через(20, ПроверкаДвенадцатое::костёр)), new Проверка.Пункт("Проверка: окно H, частицы у Бори издалека", "Боря в 240 блоках к западу, ты будто отпустил его там кнопкой «Можешь не ходить за мной». У него мало земли, дома нет: он копает себе землю тут же. Открой окно на H и смотри, пока копает.", "Видно, как от его лопаты летят крошки земли, и они не чёрные. Пузыри и брызги в воде издалека пока не видны: их игра делает у себя, сервер про них не знает.", (с) -> рядом(с, 6).потом((б) -> {
         вдаль(с.мир, б, 4366, -2888);
         ПроверкаВторой.блоки(б, 5);
         б.запасБлоков().отпустил();
         неБылРядом(б);
         б.запасБлоков().тик(б);
      })));

   private ПроверкаДвенадцатое() {
   }

   static void костёр(BoryaEntity б) {
      World var2 = б.getWorld();
      if (var2 instanceof ServerWorld мир) {
         BlockPos var3 = BlockPos.ofFloored(б.getX() + (double)2.0F, б.getY(), б.getZ());
         мир.setBlockState(var3, Blocks.field_17350.getDefaultState(), 3);
      }
   }

   private static Проверка.Сцена далеко(Проверка.Сцена с) {
      return рядом(с, 6).потом((б) -> вдаль(с.мир, б, 4366, -2888));
   }

   private static Проверка.Сцена рядом(Проверка.Сцена с, int даль) {
      прибрать(с.мир, 4601, -2876);
      прибрать(с.мир, 4366, -2888);
      return с.поле(4604, -2876, даль);
   }

   static void прибрать(ServerWorld мир, int x, int z) {
      мир.method_8497(x >> 4, z >> 4);
      Box вокруг = new Box((double)(x - 12), (double)мир.getBottomY(), (double)(z - 12), (double)(x + 12), (double)мир.getTopY(), (double)(z + 12));

      for(Entity е : мир.getEntitiesByClass(Entity.class, вокруг, (еx) -> еx instanceof ItemEntity || еx instanceof ArrowEntity || еx instanceof BoatEntity || еx instanceof AbstractMinecartEntity || еx instanceof ExperienceOrbEntity)) {
         е.discard();
      }

      for(int dx = -10; dx <= 10; ++dx) {
         for(int dz = -8; dz <= 8; ++dz) {
            int cx = x + dx;
            int cz = z + dz;
            int было = мир.method_14178().getChunkGenerator().getHeight(cx, cz, Type.field_13195, мир, мир.method_14178().getNoiseConfig());
            int стало = рельеф(мир, cx, cz);

            for(int y = стало - 1; y <= стало + 1; ++y) {
               BlockPos p = new BlockPos(cx, y, cz);
               if (мир.getBlockState(p).isOf(Blocks.field_17350)) {
                  мир.setBlockState(p, Blocks.field_10124.getDefaultState(), 3);
               }
            }

            for(int y = рельеф(мир, cx, cz); y < было; ++y) {
               мир.setBlockState(new BlockPos(cx, y, cz), y == было - 1 ? Blocks.field_10219.getDefaultState() : Blocks.field_10566.getDefaultState(), 3);
            }
         }
      }

   }

   static void вдаль(ServerWorld мир, BoryaEntity б, int x, int z) {
      мир.method_8497(x >> 4, z >> 4);
      б.requestTeleport((double)x + (double)0.5F, (double)рельеф(мир, x, z), (double)z + (double)0.5F);
      б.setVelocity(Vec3d.ZERO);
      разбудить(мир, б);
   }

   static void разбудить(ServerWorld мир, BoryaEntity б) {
      ChunkPos кусок = б.getChunkPos();

      for(int dx = -2; dx <= 2; ++dx) {
         for(int dz = -2; dz <= 2; ++dz) {
            мир.method_8497(кусок.x + dx, кусок.z + dz);
         }
      }

      мир.method_14178().addTicket(OwnLoading.БУДИЛЬНИК, кусок, Settings.get().ownLoading(), кусок);
   }

   private static void подДеревом(Проверка.Сцена с) {
      ServerWorld мир = с.мир;
      мир.method_8497(ДЕРЕВО.getX() >> 4, ДЕРЕВО.getZ() >> 4);
      мир.method_8497(111, -40);
      с.наМесте(new BlockPos(1785, рельеф(мир, 1785, -626), -626), 180.0F);
      мир.setWeather(0, 300, true, false);
      с.заТобой().потом((б) -> {
         б.requestTeleport((double)ДЕРЕВО.getX() + (double)0.5F, (double)ДЕРЕВО.getY(), (double)ДЕРЕВО.getZ() + (double)0.5F);
         неБылРядом(б);
         разбудить(мир, б);
      });
   }

   static void вещиВокруг(BoryaEntity б) {
      World var2 = б.getWorld();
      if (var2 instanceof ServerWorld мир) {
         double var12 = б.getX();
         double z = б.getZ();
         int y = рельеф(мир, (int)Math.floor(var12), (int)Math.floor(z));
         ItemStack[] вещи = new ItemStack[]{new ItemStack(Items.field_8176, 3), new ItemStack(Items.field_8620, 2), new ItemStack(Items.field_8511), new ItemStack(Items.field_8606, 2)};

         for(int i = 0; i < вещи.length; ++i) {
            double угол = (double)i * Math.PI / (double)2.0F;
            ItemEntity вещь = new ItemEntity(мир, var12 + (double)3.0F * Math.cos(угол), (double)y + (double)0.5F, z + (double)3.0F * Math.sin(угол), вещи[i], (double)0.0F, 0.1, (double)0.0F);
            вещь.setPickupDelay(12000);
            мир.spawnEntity(вещь);
         }

         ArrowEntity стрела = new ArrowEntity(EntityType.field_6122, мир);
         стрела.setPosition(var12 - (double)4.0F, (double)y + (double)3.0F, z + (double)1.0F);
         стрела.setVelocity((double)0.0F, (double)-1.0F, (double)0.0F);
         мир.spawnEntity(стрела);
         BoatEntity лодка = (BoatEntity)EntityType.field_6121.create(мир);
         if (лодка != null) {
            лодка.refreshPositionAndAngles(var12 + (double)5.0F, (double)y, z - (double)3.0F, 30.0F, 0.0F);
            мир.spawnEntity(лодка);
         }

         MinecartEntity вагонетка = (MinecartEntity)EntityType.field_6096.create(мир);
         if (вагонетка != null) {
            вагонетка.refreshPositionAndAngles(var12 - (double)5.0F, (double)y, z - (double)3.0F, 0.0F, 0.0F);
            мир.spawnEntity(вагонетка);
         }

         for(int i = 0; i < 4; ++i) {
            мир.spawnEntity(new ExperienceOrbEntity(мир, var12 + (double)1.5F - (double)i, (double)y + 0.3, z + (double)4.0F, 3 + i * 5));
         }

      }
   }

   static void неБылРядом(BoryaEntity б) {
      try {
         Field поле = BoryaEntity.class.getDeclaredField("былРядом");
         поле.setAccessible(true);
         поле.setBoolean(б, false);
      } catch (ReflectiveOperationException e) {
         McFriend.LOGGER.warn("ПРОВЕРКА | былРядом не снять: {}", e.toString());
      }

   }

   private static void тебе(Проверка.Сцена с, ItemStack что) {
      с.ты.getInventory().insertStack(что);
   }

   private static int рельеф(ServerWorld мир, int x, int z) {
      return мир.getTopY(Type.field_13203, x, z);
   }
}
