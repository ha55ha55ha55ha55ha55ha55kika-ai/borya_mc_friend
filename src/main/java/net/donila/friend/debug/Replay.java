package net.donila.friend.debug;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FluidBlock;
import net.minecraft.command.argument.BlockArgumentParser;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageSources;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.zip.GZIPInputStream;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Move;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import org.joml.Vector3f;

public final class Replay {
   public static final String МЕТКА = "mcfriend_povtor";
   static final Path ПАПКА = Path.of(System.getProperty("mcfriend.replays", "Z:\\стенд-сервер\\отчёты\\повторы"));
   private static final int ДО_БЕДЫ = 400;
   private static final int ЧАСТИЦЫ_КАЖДЫЕ = 10;
   private static final int ФЛАГИ = 50;
   private static Показ идёт;
   private static final int КАНАЛ_ПОВТОРА = 3;

   private Replay() {
   }

   private static Запись прочитать(Path файл) throws IOException {
      Запись з = new Запись();
      RegistryWrapper.Impl<Block> реестр = Registries.BLOCK.getReadOnlyWrapper();

      for(String строка : Files.readAllLines(файл, StandardCharsets.UTF_8)) {
         if (!строка.isEmpty() && !строка.startsWith("#")) {
            String[] ч = строка.split(" ");

            try {
               int тик;
               switch (ч[0]) {
                  case "поход":
                     з.номер = Integer.parseInt(ч[1]);
                     continue;
                  case "сид":
                     з.сид = Long.parseLong(ч[1]);
                     continue;
                  case "цель":
                     з.цель = new BlockPos(Integer.parseInt(ч[1]), Integer.parseInt(ч[2]), Integer.parseInt(ч[3]));
                     continue;
                  case "т":
                     тик = Integer.parseInt(ч[1]);
                     if (з.первый < 0) {
                        з.первый = тик;
                     }
                     break;
                  case "б":
                     з.блоки.add(new Блок(Integer.parseInt(ч[1]), new BlockPos(Integer.parseInt(ч[2]), Integer.parseInt(ч[3]), Integer.parseInt(ч[4])), BlockArgumentParser.block(реестр, ч[5], false).comp_622(), BlockArgumentParser.block(реестр, ч[6], false).comp_622()));
                     continue;
                  case "п":
                     List<BlockPos> куда = new ArrayList();
                     List<String> виды = new ArrayList();
                     if (!"-".equals(ч[3])) {
                        for(String ход : ч[3].split(";")) {
                           String[] к = ход.split(",");
                           куда.add(new BlockPos(Integer.parseInt(к[0]), Integer.parseInt(к[1]), Integer.parseInt(к[2])));
                           виды.add(к[3]);
                        }
                     }

                     з.пути.put(Integer.parseInt(ч[1]), new Путь(куда, виды));
                     continue;
                  case "р":
                     з.руки.put(Integer.parseInt(ч[1]), ч[2]);
                     continue;
                  case "м":
                     з.взмахи.add(Integer.parseInt(ч[1]));
                     continue;
                  case "у":
                     з.удары.put(Integer.parseInt(ч[1]), ч[2]);
                     continue;
                  case "мб":
                     ((List)з.злые.computeIfAbsent(Integer.parseInt(ч[1]), (т) -> new ArrayList())).add(new Злой(Integer.parseInt(ч[2]), ч[3], Double.parseDouble(ч[4]), Double.parseDouble(ч[5]), Double.parseDouble(ч[6]), Float.parseFloat(ч[7]), Float.parseFloat(ч[8]), Float.parseFloat(ч[9]), "1".equals(ч[10]), ч[11]));
                     continue;
                  case "ты":
                     з.ты.put(Integer.parseInt(ч[1]), new Игрок(Double.parseDouble(ч[2]), Double.parseDouble(ч[3]), Double.parseDouble(ч[4]), Float.parseFloat(ч[5]), "1".equals(ч[6])));
                     continue;
                  case "д":
                     з.дела.put(Integer.parseInt(ч[1]), ч.length > 2 ? ч[2].replace('_', ' ') : "");
                     continue;
                  case "с":
                     з.слова.put(Integer.parseInt(ч[1]), ч.length > 2 ? ч[2].replace('_', ' ') : "");
                     continue;
                  case "итог":
                     з.итог = ч[1].replace('_', ' ');
                     з.почему = ч[2].replace('_', ' ');
                  default:
                     continue;
               }

               while(!з.кадры.isEmpty() && з.первый + з.кадры.size() < тик) {
                  з.кадры.add((Кадр)з.кадры.get(з.кадры.size() - 1));
               }

               з.кадры.add(new Кадр(Double.parseDouble(ч[2]), Double.parseDouble(ч[3]), Double.parseDouble(ч[4]), Float.parseFloat(ч[5]), Float.parseFloat(ч[6]), Float.parseFloat(ч[7]), Float.parseFloat(ч[8]), Float.parseFloat(ч[9]), Integer.parseInt(ч[10]), ч[11], Integer.parseInt(ч[12])));
            } catch (CommandSyntaxException | RuntimeException var15) {
               ++з.плохих;
            }
         }
      }

      return з;
   }

   public static String начать(ServerWorld мир, int номер, ServerPlayerEntity кто) {
      Path файл = ПАПКА.resolve("поход-" + номер + ".txt");
      if (!Files.exists(файл, new LinkOption[0])) {
         return "Нет записи " + String.valueOf(файл) + ". Прогони походы на стенде.";
      } else {
         Запись з;
         try {
            з = прочитать(файл);
         } catch (IOException беда) {
            return "Запись не читается: " + беда.getMessage();
         }

         if (з.кадры.isEmpty()) {
            return "В записи нет ни одного кадра.";
         } else {
            стоп();
            идёт = new Показ(з, мир, кто == null ? null : кто.getUuid());
            StringBuilder ответ = new StringBuilder(String.format(Locale.ROOT, "Повтор похода %d: %s%s, %.0f с.", з.номер, з.итог, "-".equals(з.почему) ? "" : " (" + з.почему + ")", (double)з.кадры.size() / (double)20.0F));
            Path мирФайл = ПАПКА.resolve("поход-" + номер + ".мир");
            if (Files.exists(мирФайл, new LinkOption[0])) {
               try {
                  int поменяли = 0;

                  for(Клетка к : вокруг(мирФайл)) {
                     BlockState было = мир.getBlockState(к.где());
                     if (было != к.как()) {
                        идёт.стояло.add(new Клетка(к.где(), было));
                        мир.setBlockState(к.где(), к.как(), 50);
                        ++поменяли;
                     }
                  }

                  ответ.append(" Мир вокруг пути — как на стенде: поправлено блоков ").append(поменяли).append('.');
               } catch (RuntimeException | CommandSyntaxException | IOException беда) {
                  ответ.append(" Мир вокруг пути не прочитался: ").append(((Exception)беда).getMessage()).append('.');
               }
            } else {
               ответ.append(" Мира вокруг пути в записи нет — деревья и корни могут не совпасть.");
            }

            if (з.сид != Long.MIN_VALUE && мир.getSeed() != з.сид) {
               ответ.append(" ВНИМАНИЕ: у этого мира сид ").append(мир.getSeed()).append(", а у записи ").append(з.сид).append(" — рельеф не совпадёт.");
            }

            if (з.плохих > 0) {
               ответ.append(" Строк не прочитано: ").append(з.плохих).append('.');
            }

            if (кто != null) {
               Кадр к = (Кадр)з.кадры.get(0);
               кто.teleport(мир, к.x() - (double)4.0F, к.y() + (double)3.0F, к.z(), -90.0F, 25.0F);
            }

            return ответ.toString();
         }
      }
   }

   public static void стоп() {
      Показ п = идёт;
      if (п != null) {
         идёт = null;
         применитьДо(п, Integer.MIN_VALUE, false);

         for(int i = п.стояло.size() - 1; i >= 0; --i) {
            Клетка к = (Клетка)п.стояло.get(i);
            п.мир.setBlockState(к.где(), к.как(), 50);
         }

         if (п.актёр != null && !п.актёр.isRemoved()) {
            п.актёр.discard();
         }

         п.куклы.values().forEach(Entity::discard);
         п.куклы.clear();
         if (п.ты != null) {
            п.ты.discard();
         }

      }
   }

   private static List<Клетка> вокруг(Path файл) throws IOException, CommandSyntaxException {
      RegistryWrapper.Impl<Block> реестр = Registries.BLOCK.getReadOnlyWrapper();
      List<BlockState> палитра = new ArrayList();
      List<Клетка> клетки = new ArrayList();
      BufferedReader чтение = new BufferedReader(new InputStreamReader(new GZIPInputStream(Files.newInputStream(файл)), StandardCharsets.UTF_8));

      String строка;
      try {
         while((строка = чтение.readLine()) != null) {
            String[] ч = строка.split(" ");
            if ("з".equals(ч[0])) {
               палитра.add(BlockArgumentParser.block(реестр, ч[2], false).comp_622());
            } else if ("в".equals(ч[0])) {
               клетки.add(new Клетка(new BlockPos(Integer.parseInt(ч[1]), Integer.parseInt(ч[2]), Integer.parseInt(ч[3])), (BlockState)палитра.get(Integer.parseInt(ч[4]))));
            }
         }
      } catch (Throwable var8) {
         try {
            чтение.close();
         } catch (Throwable var7) {
            var8.addSuppressed(var7);
         }

         throw var8;
      }

      чтение.close();
      return клетки;
   }

   public static Entity актёр() {
      Показ п = идёт;
      return п == null ? null : п.актёр;
   }

   public static int тикПоказа() {
      Показ п = идёт;
      return п != null && п.актёр != null ? п.тик() : -1;
   }

   private static void тик(MinecraftServer сервер) {
      Показ п = идёт;
      if (п != null) {
         ++п.тики;
         if (п.актёр == null || п.актёр.isRemoved()) {
            п.актёр = null;
            Кадр к = п.кадр();
            if (!п.мир.shouldTickEntity(BlockPos.ofFloored(к.x(), к.y(), к.z()))) {
               return;
            }

            завестиАктёра(п);
            применитьДо(п, п.тик(), false);
            п.показан = п.тик();
         }

         if (!п.пауза) {
            п.позиция = Math.min((double)п.всего(), п.позиция + п.скорость);
         }

         int сейчас = п.тик();
         применитьДо(п, сейчас, true);

         for(int т = п.показан + 1; т <= сейчас; ++т) {
            if (п.запись.взмахи.contains(т)) {
               п.актёр.swingHand(Hand.field_5808);
            }

            String чем = (String)п.запись.удары.get(т);
            if (чем != null) {
               п.мир.sendEntityDamage(п.актёр, удар(п.актёр, чем));
            }

            String сказал = (String)п.запись.слова.get(т);
            if (сказал != null) {
               сказать(п, "Боря: «" + сказал + "»");
            }
         }

         п.показан = Math.max(п.показан, сейчас);
         рука(п, false);
         поставить(п);
         вокруг(п);
         boolean конец = п.позиция >= (double)п.всего();
         if (конец && "погиб".equals(п.запись.итог) && !п.умер) {
            п.мир.sendEntityStatus(п.актёр, (byte)3);
            п.умер = true;
         }

         if (конец && !п.сказалКонец) {
            п.сказалКонец = true;
            String var10001 = п.запись.итог;
            сказать(п, "Конец записи: " + var10001 + ("-".equals(п.запись.почему) ? "" : " (" + п.запись.почему + ")") + ". Назад — /повтор беда или /повтор тик N, убрать — /повтор стоп.");
         }

         надписи(п);
      }
   }

   private static void завестиАктёра(Показ п) {
      WalkerEntity актёр = (WalkerEntity)ModEntities.WALKER.create(п.мир);
      if (актёр != null) {
         актёр.addCommandTag("mcfriend_povtor");
         актёр.setAiDisabled(true);
         актёр.setNoGravity(true);
         актёр.setInvulnerable(true);
         Кадр к = п.кадр();
         актёр.refreshPositionAndAngles(к.x(), к.y(), к.z(), к.поворот(), к.наклон());
         актёр.setHeadYaw(к.голова());
         актёр.setBodyYaw(к.тело());
         п.актёр = актёр;
         п.умер = false;
         п.надпись = "";
         рука(п, true);
         п.мир.spawnEntity(актёр);
      }
   }

   private static void поставить(Показ п) {
      List<Кадр> кадры = п.запись.кадры;
      int i = MathHelper.clamp((int)Math.floor(п.позиция), 0, кадры.size() - 1);
      int j = Math.min(i + 1, кадры.size() - 1);
      float доля = (float)(п.позиция - Math.floor(п.позиция));
      Кадр а = (Кадр)кадры.get(i);
      Кадр б = (Кадр)кадры.get(j);
      п.актёр.setPosition(MathHelper.lerp((double)доля, а.x(), б.x()), MathHelper.lerp((double)доля, а.y(), б.y()), MathHelper.lerp((double)доля, а.z(), б.z()));
      п.актёр.setYaw(MathHelper.lerpAngleDegrees(доля, а.поворот(), б.поворот()));
      п.актёр.setBodyYaw(MathHelper.lerpAngleDegrees(доля, а.тело(), б.тело()));
      п.актёр.setHeadYaw(MathHelper.lerpAngleDegrees(доля, а.голова(), б.голова()));
      п.актёр.setPitch(MathHelper.lerp(доля, а.наклон(), б.наклон()));
      п.актёр.setVelocity(Vec3d.ZERO);
   }

   private static void вокруг(Показ п) {
      Set<Integer> есть = new HashSet();

      for(Злой з : (List)п.запись.злые.getOrDefault(п.тик(), List.of())) {
         MobEntity кукла = (MobEntity)п.куклы.get(з.id());
         if (кукла == null || кукла.isRemoved()) {
            кукла = завестиКуклу(п, з);
         }

         if (кукла != null) {
            есть.add(з.id());
            кукла.setPosition(з.x(), з.y(), з.z());
            кукла.setYaw(з.поворот());
            кукла.setBodyYaw(з.тело());
            кукла.setHeadYaw(з.голова());
            кукла.setVelocity(Vec3d.ZERO);
         }
      }

      п.куклы.entrySet().removeIf((е) -> {
         if (есть.contains(е.getKey())) {
            return false;
         } else {
            ((MobEntity)е.getValue()).discard();
            return true;
         }
      });
      Игрок ты = (Игрок)п.запись.ты.get(п.тик());
      if (ты != null) {
         if (п.ты == null || п.ты.isRemoved()) {
            ArmorStandEntity стойка = (ArmorStandEntity)EntityType.field_6131.create(п.мир);
            if (стойка == null) {
               return;
            }

            стойка.addCommandTag("mcfriend_povtor");
            стойка.setNoGravity(true);
            стойка.setInvulnerable(true);
            стойка.refreshPositionAndAngles(ты.x(), ты.y(), ты.z(), ты.поворот(), 0.0F);
            п.ты = стойка;
            п.мир.spawnEntity(стойка);
         }

         п.ты.setPosition(ты.x(), ты.y(), ты.z());
         п.ты.setYaw(ты.поворот());
         п.ты.setCustomName(п.надписи ? Text.literal(ты.наблюдатель() ? "ТЫ (наблюдатель)" : "ТЫ") : null);
         п.ты.setCustomNameVisible(п.надписи);
      }
   }

   private static MobEntity завестиКуклу(Показ п, Злой з) {
      Object var3 = EntityType.get(з.тип()).map((т) -> т.create(п.мир)).orElse((Object)null);
      if (var3 instanceof MobEntity кукла) {
         кукла.addCommandTag("mcfriend_povtor");
         кукла.setAiDisabled(true);
         кукла.setNoGravity(true);
         кукла.setInvulnerable(true);
         кукла.setSilent(true);
         кукла.setBaby(з.ребёнок());
         кукла.equipStack(EquipmentSlot.field_6173, new ItemStack((ItemConvertible)Registries.ITEM.get(Identifier.of(з.рука()))));
         кукла.refreshPositionAndAngles(з.x(), з.y(), з.z(), з.поворот(), 0.0F);
         п.куклы.put(з.id(), кукла);
         п.мир.spawnEntity(кукла);
         return кукла;
      } else {
         return null;
      }
   }

   private static void применитьДо(Показ п, int тик, boolean живьём) {
      List<Блок> блоки = п.запись.блоки;

      while(п.применено < блоки.size() && ((Блок)блоки.get(п.применено)).тик() <= тик) {
         Блок б = (Блок)блоки.get(п.применено++);
         п.мир.setBlockState(б.где(), б.стало(), 50);
         if (живьём) {
            эффект(п.мир, б);
         }
      }

      while(п.применено > 0 && ((Блок)блоки.get(п.применено - 1)).тик() > тик) {
         Блок б = (Блок)блоки.get(--п.применено);
         п.мир.setBlockState(б.где(), б.было(), 50);
      }

   }

   private static boolean пусто(BlockState блок) {
      return блок.isAir() || блок.getBlock() instanceof FluidBlock;
   }

   private static void эффект(ServerWorld мир, Блок б) {
      if (!пусто(б.было()) && пусто(б.стало())) {
         мир.syncWorldEvent(2001, б.где(), Block.getRawIdFromState(б.было()));
      } else if (пусто(б.было()) && !пусто(б.стало())) {
         BlockSoundGroup звук = б.стало().getSoundGroup();
         мир.playSound((PlayerEntity)null, б.где(), звук.getPlaceSound(), SoundCategory.field_15245, (звук.getVolume() + 1.0F) / 2.0F, звук.getPitch() * 0.8F);
      }

   }

   private static void рука(Показ п, boolean всегда) {
      Map.Entry<Integer, String> было = п.запись.руки.floorEntry(п.тик());
      String надо = было == null ? "minecraft:air" : (String)было.getValue();
      String сейчас = Registries.ITEM.getId(п.актёр.getMainHandStack().getItem()).toString();
      if (всегда || !сейчас.equals(надо)) {
         п.актёр.setStackInHand(Hand.field_5808, new ItemStack((ItemConvertible)Registries.ITEM.get(Identifier.of(надо))));
      }

   }

   private static DamageSource удар(Entity кому, String чем) {
      DamageSources источники = кому.getDamageSources();
      DamageSource var10000;
      switch (чем) {
         case "drown" -> var10000 = источники.drown();
         case "inWall" -> var10000 = источники.inWall();
         case "lava" -> var10000 = источники.lava();
         case "inFire" -> var10000 = источники.inFire();
         case "onFire" -> var10000 = источники.onFire();
         case "fall" -> var10000 = источники.fall();
         default -> var10000 = источники.generic();
      }

      return var10000;
   }

   private static void перейти(Показ п, int тик) {
      п.позиция = (double)MathHelper.clamp(тик - п.запись.первый, 0, п.всего());
      п.сказалКонец = false;
      if (п.умер && п.актёр != null) {
         п.актёр.discard();
         п.актёр = null;
      }

      if (п.актёр != null) {
         применитьДо(п, п.тик(), false);
         рука(п, true);
         поставить(п);
      }

      п.показан = п.тик();
   }

   private static void надписи(Показ п) {
      Кадр к = п.кадр();
      int пузыри = MathHelper.clamp((int)Math.ceil((double)к.воздух() / (double)30.0F), 0, 10);
      Map.Entry<Integer, String> дело = п.запись.дела.floorEntry(п.тик());
      String надпись = (дело == null ? "" : (String)дело.getValue() + " · ") + ход(п, к) + " · воздух " + пузыри + "/10 · хп " + Math.round(к.хп());
      if (п.надписи) {
         if (!надпись.equals(п.надпись)) {
            п.актёр.setCustomName(Text.literal(надпись));
         }

         п.актёр.setCustomNameVisible(true);
         п.надпись = надпись;
      } else if (!п.надпись.isEmpty()) {
         п.актёр.setCustomName((Text)null);
         п.актёр.setCustomNameVisible(false);
         п.надпись = "";
      }

      ServerPlayerEntity кто = игрок(п);
      if (кто != null) {
         if (п.тики % 4L == 0L) {
            кто.sendMessage(Text.literal(String.format(Locale.ROOT, "повтор %d · %.1f с из %.1f · ×%s%s · %s", п.запись.номер, п.позиция / (double)20.0F, (double)п.всего() / (double)20.0F, скорость(п.скорость), п.пауза ? " · пауза" : "", надпись)), true);
         }

         if (п.тики % 10L == 0L) {
            линия(п, кто, к);
         }

      }
   }

   private static void линия(Показ п, ServerPlayerEntity кто, Кадр к) {
      Map.Entry<Integer, Путь> e = п.запись.пути.floorEntry(п.тик());
      List<BlockPos> шаги = new ArrayList();
      List<Integer> виды = new ArrayList();
      int шаг = -1;
      if (п.надписи && e != null && !((Путь)e.getValue()).куда().isEmpty()) {
         Путь путь = (Путь)e.getValue();
         шаги.add(п.актёр.getBlockPos());
         шаги.addAll(путь.куда());

         for(String вид : путь.виды()) {
            int номер = 0;

            try {
               номер = Move.Kind.valueOf(вид).ordinal();
            } catch (IllegalArgumentException var12) {
            }

            виды.add(номер);
         }

         шаг = Math.max(0, к.шаг());
      }

      ServerPlayNetworking.send(кто, new RouteReport(п.актёр.getId(), шаги, виды, шаг, п.надписи ? п.запись.цель : null, 3));
      if (п.надписи) {
         for(int h = 0; h < 4; ++h) {
            п.мир.spawnParticles(кто, new DustParticleEffect(new Vector3f(0.6F, 0.3F, 1.0F), 2.0F), true, (double)п.запись.цель.getX() + (double)0.5F, (double)п.запись.цель.getY() + (double)0.5F + (double)h, (double)п.запись.цель.getZ() + (double)0.5F, 2, 0.1, 0.1, 0.1, (double)0.0F);
         }
      }

   }

   private static String ход(Показ п, Кадр к) {
      Map.Entry<Integer, Путь> путь = п.запись.пути.floorEntry(п.тик());
      String ход = путь != null && к.шаг() < ((Путь)путь.getValue()).виды().size() ? словом((String)((Путь)путь.getValue()).виды().get(к.шаг())) : "стоит";
      return к.флаги().contains("d") ? ход + " · думает" : ход;
   }

   private static String словом(String вид) {
      String var10000;
      switch (вид) {
         case "WALK" -> var10000 = "шаг";
         case "DIAGONAL" -> var10000 = "наискось";
         case "ASCEND" -> var10000 = "вверх";
         case "DESCEND" -> var10000 = "вниз";
         case "JUMP" -> var10000 = "прыжок";
         case "DROP" -> var10000 = "сход";
         case "DIG" -> var10000 = "копает";
         case "DOOR" -> var10000 = "дверь";
         case "SWIM" -> var10000 = "плывёт";
         case "LADDER" -> var10000 = "лестница";
         case "BRIDGE" -> var10000 = "мост";
         case "PILLAR" -> var10000 = "столб";
         default -> var10000 = вид;
      }

      return var10000;
   }

   private static String скорость(double скорость) {
      return скорость == Math.rint(скорость) ? String.valueOf((int)скорость) : String.format(Locale.ROOT, "%.2f", скорость).replaceAll("0+$", "");
   }

   private static ServerPlayerEntity игрок(Показ п) {
      return п.кто == null ? null : п.мир.getServer().getPlayerManager().getPlayer(п.кто);
   }

   private static void сказать(Показ п, String текст) {
      ServerPlayerEntity кто = игрок(п);
      if (кто != null) {
         кто.sendMessage(Text.literal(текст));
      }

   }

   public static void register() {
      if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
         CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(dispatcher, registry, environment) -> dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal("повтор").requires((кто) -> кто.hasPermissionLevel(2))).executes((c) -> список((ServerCommandSource)c.getSource()))).then(CommandManager.argument("номер", IntegerArgumentType.integer(1)).executes((c) -> пуск((ServerCommandSource)c.getSource(), IntegerArgumentType.getInteger(c, "номер"))))).then(CommandManager.literal("пауза").executes((c) -> сПоказом((ServerCommandSource)c.getSource(), (п) -> {
                  п.пауза = !п.пауза;
                  return п.пауза ? "Пауза. Ещё раз /повтор пауза — дальше." : "Дальше.";
               })))).then(CommandManager.literal("скорость").then(CommandManager.argument("во_сколько", DoubleArgumentType.doubleArg(0.05, (double)4.0F)).executes((c) -> сПоказом((ServerCommandSource)c.getSource(), (п) -> {
                  п.скорость = DoubleArgumentType.getDouble(c, "во_сколько");
                  return "Скорость ×" + скорость(п.скорость) + ".";
               }))))).then(CommandManager.literal("беда").executes((c) -> сПоказом((ServerCommandSource)c.getSource(), (п) -> {
                  перейти(п, п.запись.последний() - 400);
                  п.пауза = false;
                  return "За 20 секунд до конца записи.";
               })))).then(CommandManager.literal("тик").then(CommandManager.argument("n", IntegerArgumentType.integer(0)).executes((c) -> сПоказом((ServerCommandSource)c.getSource(), (п) -> {
                  перейти(п, IntegerArgumentType.getInteger(c, "n"));
                  int var10000 = п.тик();
                  return "Тик " + var10000 + " из " + п.запись.последний() + ".";
               }))))).then(CommandManager.literal("надписи").executes((c) -> сПоказом((ServerCommandSource)c.getSource(), (п) -> {
                  п.надписи = !п.надписи;
                  return п.надписи ? "Надписи и путь включены." : "Надписи и путь выключены — можно снимать.";
               })))).then(CommandManager.literal("стоп").executes((c) -> {
               boolean был = идёт != null;
               стоп();
               ((ServerCommandSource)c.getSource()).sendFeedback(() -> Text.literal(был ? "Повтор убран, блоки вернул как было." : "Повтора нет."), false);
               return 1;
            }))));
         ServerTickEvents.END_SERVER_TICK.register(Replay::тик);
         ServerLifecycleEvents.SERVER_STOPPING.register((ServerLifecycleEvents.ServerStopping)(сервер) -> стоп());
         ServerEntityEvents.ENTITY_LOAD.register((ServerEntityEvents.Load)(сущность, мир) -> {
            Показ п = идёт;
            if (сущность.getCommandTags().contains("mcfriend_povtor") && (п == null || п.актёр != сущность && п.ты != сущность && !п.куклы.containsValue(сущность))) {
               сущность.discard();
            }

         });
      }
   }

   private static int пуск(ServerCommandSource кто, int номер) {
      String ответ = начать(кто.getServer().getOverworld(), номер, кто.getPlayer());
      кто.sendFeedback(() -> Text.literal(ответ), false);
      return 1;
   }

   private static int сПоказом(ServerCommandSource кто, Function<Показ, String> что) {
      Показ п = идёт;
      if (п == null) {
         кто.sendError(Text.literal("Повтора нет. Начать: /повтор <номер>."));
         return 0;
      } else {
         String ответ = (String)что.apply(п);
         кто.sendFeedback(() -> Text.literal(ответ), false);
         return 1;
      }
   }

   private static int список(ServerCommandSource кто) {
      TreeMap<Integer, String> всё = new TreeMap();

      try {
         DirectoryStream<Path> файлы = Files.newDirectoryStream(ПАПКА, "поход-*.txt");

         try {
            for(Path файл : файлы) {
               String имя = файл.getFileName().toString();
               int номер = Integer.parseInt(имя.substring("поход-".length(), имя.length() - ".txt".length()));
               String итог = "не дописан";

               for(String строка : Files.readAllLines(файл, StandardCharsets.UTF_8)) {
                  if (строка.startsWith("итог ")) {
                     String[] ч = строка.split(" ");
                     String var10000 = ч[1].replace('_', ' ');
                     итог = var10000 + ("-".equals(ч[2]) ? "" : " (" + ч[2].replace('_', ' ') + ")") + String.format(Locale.ROOT, ", %.0f с", (double)Integer.parseInt(ч[3]) / (double)20.0F);
                  }
               }

               всё.put(номер, итог);
            }
         } catch (Throwable var12) {
            if (файлы != null) {
               try {
                  файлы.close();
               } catch (Throwable var11) {
                  var12.addSuppressed(var11);
               }
            }

            throw var12;
         }

         if (файлы != null) {
            файлы.close();
         }
      } catch (RuntimeException | IOException беда) {
         String var10001 = String.valueOf(ПАПКА);
         кто.sendError(Text.literal("Записи не читаются: " + var10001 + " — " + ((Exception)беда).getMessage()));
         return 0;
      }

      if (всё.isEmpty()) {
         кто.sendError(Text.literal("Записей нет в " + String.valueOf(ПАПКА) + ". Прогони походы на стенде."));
         return 0;
      } else {
         StringBuilder текст = new StringBuilder("Записи походов:");

         for(Map.Entry<Integer, String> одна : всё.entrySet()) {
            текст.append("\n  ").append(одна.getKey()).append(" — ").append((String)одна.getValue());
         }

         текст.append("\nПоказать: /повтор <номер>.");
         кто.sendFeedback(() -> Text.literal(текст.toString()), false);
         return 1;
      }
   }

   private static record Кадр(double x, double y, double z, float поворот, float тело, float голова, float наклон, float хп, int воздух, String флаги, int шаг) {
   }

   private static record Блок(int тик, BlockPos где, BlockState было, BlockState стало) {
   }

   private static record Путь(List<BlockPos> куда, List<String> виды) {
   }

   private static record Клетка(BlockPos где, BlockState как) {
   }

   private static record Злой(int id, String тип, double x, double y, double z, float поворот, float тело, float голова, boolean ребёнок, String рука) {
   }

   private static record Игрок(double x, double y, double z, float поворот, boolean наблюдатель) {
   }

   private static final class Запись {
      int номер;
      long сид = Long.MIN_VALUE;
      BlockPos цель;
      String итог;
      String почему;
      int первый;
      int плохих;
      final List<Кадр> кадры;
      final List<Блок> блоки;
      final TreeMap<Integer, Путь> пути;
      final TreeMap<Integer, String> руки;
      final Set<Integer> взмахи;
      final TreeMap<Integer, String> удары;
      final Map<Integer, List<Злой>> злые;
      final Map<Integer, Игрок> ты;
      final TreeMap<Integer, String> дела;
      final Map<Integer, String> слова;

      private Запись() {
         this.цель = BlockPos.ORIGIN;
         this.итог = "?";
         this.почему = "-";
         this.первый = -1;
         this.кадры = new ArrayList();
         this.блоки = new ArrayList();
         this.пути = new TreeMap();
         this.руки = new TreeMap();
         this.взмахи = new HashSet();
         this.удары = new TreeMap();
         this.злые = new HashMap();
         this.ты = new HashMap();
         this.дела = new TreeMap();
         this.слова = new HashMap();
      }

      int последний() {
         return this.первый + this.кадры.size() - 1;
      }
   }

   private static final class Показ {
      final Запись запись;
      final ServerWorld мир;
      final UUID кто;
      WalkerEntity актёр;
      final Map<Integer, MobEntity> куклы = new HashMap();
      ArmorStandEntity ты;
      double позиция;
      int применено;
      final List<Клетка> стояло = new ArrayList();
      int показан;
      double скорость = (double)1.0F;
      boolean пауза;
      boolean надписи = true;
      boolean умер;
      boolean сказалКонец;
      String надпись = "";
      long тики;

      Показ(Запись запись, ServerWorld мир, UUID кто) {
         this.запись = запись;
         this.мир = мир;
         this.кто = кто;
         this.показан = запись.первый;
      }

      int тик() {
         return this.запись.первый + (int)Math.floor(this.позиция);
      }

      int всего() {
         return this.запись.кадры.size() - 1;
      }

      Кадр кадр() {
         return (Кадр)this.запись.кадры.get(MathHelper.clamp((int)Math.floor(this.позиция), 0, this.всего()));
      }
   }
}
