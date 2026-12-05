package net.donila.friend.debug;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction.Axis;
import net.minecraft.world.Heightmap.Type;

import java.util.List;
import java.util.function.Consumer;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Task;
import net.donila.friend.task.Поесть;
import net.donila.friend.task.Рыба;

public final class ПроверкаГолод {
   private static final int X = 4650;
   private static final int Z = -3100;
   private static final BlockPos ДОМИК = new BlockPos(4423, 0, -3103);
   public static final List<Проверка.Пункт> ПУНКТЫ = List.of(new Проверка.Пункт("Голод: ест своё", "Стой и смотри. Он голоден, в кармане 3 хлеба.", "Достаёт хлеб и ест, со звуком. Съест два, третий оставит.", (с) -> голодный(с, (double)4.0F, (б) -> б.bag().setStack(0, new ItemStack(Items.field_8229, 3)))), new Проверка.Пункт("Голод: просит, ты даёшь хлеб", "Он голоден, еды нет нигде. У тебя 3 хлеба. Он спросит еду: брось ему хлеб (Q).", "Спрашивает «есть что поесть?», над полоской «Боря ждёт ответа: нажми R», в чате кнопок нет. Подбирает хлеб, ест, говорит спасибо.", (с) -> голодный(с, (double)4.0F, (б) -> {
         б.addCommandTag("голод_без_обхода");
         тебе(б, new ItemStack(Items.field_8229, 3));
      })), new Проверка.Пункт("Голод: просит, ты отказал", "Он голоден, еды нет нигде. Он спросит еду: нажми R и выбери в колесе «Нет».", "Говорит «ну ладно...». Потом 5 минут не просит.", (с) -> голодный(с, (double)4.0F, (б) -> б.addCommandTag("голод_без_обхода"))), new Проверка.Пункт("Голод: даёшь не еду", "Он голоден, еды нет нигде. У тебя палка. Он спросит еду: брось ему палку (Q).", "Кидает палку обратно, говорит «это не еда» и спрашивает ещё раз.", (с) -> голодный(с, (double)4.0F, (б) -> {
         б.addCommandTag("голод_без_обхода");
         тебе(б, new ItemStack(Items.field_8600));
      })), new Проверка.Пункт("Голод: сундук дома", "Домик за ним. В сундуке хлеб, золотое яблоко и гнилая плоть. Он голоден, в кармане пусто. Смотри.", "Идёт в дом к сундуку, открывает, берёт хлеб, ест. Золотое яблоко и гнилую плоть не трогает.", (с) -> с.домик(ДОМИК).поле(ДОМИК.getX() + 14, ДОМИК.getZ(), 5).через(1, (б) -> {
         сытость(б, (double)4.0F);
         безЗверей(б);
         сундук(б);
      })), new Проверка.Пункт("Голод: охота", "Он голоден, еды нет. Впереди две коровы. Смотри.", "Бежит к корове, бьёт кулаками, подбирает мясо и кожу, ест сырое. Если мяса мало, идёт ко второй.", (с) -> голодный(с, (double)4.0F, (б) -> {
         корова(б, -10, 2, false);
         корова(б, -12, -4, false);
      })), new Проверка.Пункт("Голод: в загоне не трогает", "Он голоден, еды нет. Рядом корова в загоне, дальше вольная. Смотри.", "Корову в загоне не трогает. Идёт к вольной и добывает её.", (с) -> голодный(с, (double)4.0F, (б) -> {
         корова(б, -7, 0, true);
         корова(б, -16, -5, false);
      })), new Проверка.Пункт("Голод: в дождь не охотится", "Идёт дождь. Он голоден, еды нет, рядом корова. Отойди от него блоков на 15 и подожди, пока он спрячется. Потом подойди к его укрытию.", "На охоту не идёт, прячется под крышу или дерево. Пока ты далеко, не просит. Подошёл к укрытию ближе 6 блоков: просит еду.", (с) -> голодный(с, (double)4.0F, (б) -> {
         б.getServer().getOverworld().setWeather(0, 24000, true, false);
         ((ServerWorld)б.getWorld()).setRainGradient(1.0F);
         Проверка.погодаТебе(б.getServer(), true);
         корова(б, -8, 0, false);
      })), new Проверка.Пункт("Голод: пустой живот", "Он совсем голоден, здоровье 5. Он спросит еду: нажми R и выбери «Нет». Подожди минуту.", "В чате один раз: «Боря голоден и может упасть в обморок». Когда сытость дойдёт до 0, здоровье тает до половины сердечка и не ниже.", (с) -> голодный(с, (double)0.5F, (б) -> {
         б.addCommandTag("голод_без_обхода");
         б.setHealth(5.0F);
      })), new Проверка.Пункт("Голод: ты подобрал его добычу", "Он голоден, корова стоит вплотную к тебе. Стой рядом: когда он её добудет, мясо подберётся тобой раньше него. Нажми R, «Нет». Потом R, «Иди за мной».", "«Эй! Это моя добыча!», подходит и просит. «Нет»: бурчит, минуту злится и на тебя не смотрит. «Иди за мной» не слушает, отказывает своей фразой. Бросил бы мясо: ест и радуется.", (с) -> голодный(с, (double)4.0F, (б) -> корова(б, 2, 0, false))), new Проверка.Пункт("Голод: с «Иди за мной» ты убежал", "«Иди за мной» нажата, он голоден, корова в 10 блоках от него. Как только он пойдёт за ней, беги прочь блоков на 80 и стой к нему спиной.", "Ты успел убежать дальше 60 блоков: поел и появился у тебя за спиной, незаметно. Ближе: прибежал сам. «Всё, поел» говорит, уже когда рядом с тобой.", (с) -> голодный(с.заТобой(), (double)4.0F, (б) -> корова(б, 0, 10, false))), new Проверка.Пункт("Голод: зверей рядом нет, ты рядом", "Он голоден, еды нет, зверей ближе 64 блоков нет. Корова в 100 блоках от него, на суше. Стой на месте и смотри.", "Обходит округу вокруг тебя, не дальше 64 блоков от тебя. Находит корову, добывает и ест.", (с) -> голодный(с, (double)4.0F, (б) -> коровуВдали(б, 100))), new Проверка.Пункт("Голод: зверей нет, тебя рядом нет", "Он голоден, еды нет, зверей нет совсем, дома нет. Он в 100 блоках к западу от тебя. Жди на месте, это минуты 3.", "Обходит округу вокруг себя, никого не находит и идёт к тебе. Пришёл: просит еду. Найдёт по дороге зверя: добудет и наестся, это тоже верно.", (с) -> с.поле(4780, -3100, 100).через(1, (б) -> {
         б.addCommandTag("голод_без_жребия");
         безЗабора(б);
         сытость(б, (double)4.0F);
         безЗверей(б);
      })), new Проверка.Пункт("Голод: совсем голоден, дом далеко", "Сытость 2,5. Его домик с хлебом в сундуке в 220 блоках к западу. Он в 80 блоках к западу от тебя, тебя рядом нет. Смотри издали или иди за ним.", "Сразу идёт домой, по дороге ищет зверей. Дома берёт хлеб из сундука и ест.", (с) -> с.домик(ДОМИК).поле(4650, -3100, 80).через(1, (б) -> {
         б.addCommandTag("голод_без_жребия");
         безЗабора(б);
         сытость(б, (double)2.5F);
         безЗверей(б);
         сундук(б);
      })));
   static final List<Проверка.Пункт> ПОСЛЕ = List.of(new Проверка.Пункт("Голод: Найди еды", "Он сыт. Вокруг пять коров. Нажми R и выбери «Попросить», потом «Найди еды». Стой и смотри.", "Отвечает, что сходит, и идёт охотиться. Добывает несколько коров (мяса 4–7 кусков, бывает и меньше). Возвращается к тебе, говорит «держи» или похожее и кидает тебе мясо на этом слове. Сам добытое не ест, пока не голоден.", (с) -> голодный(с, (double)8.0F, (б) -> {
         корова(б, -10, 2, false);
         корова(б, -12, -4, false);
         корова(б, -14, 6, false);
         корова(б, -9, -8, false);
         корова(б, -16, 0, false);
      })), new Проверка.Пункт("Голод: даёшь не еду, в руке", "Он голоден, еды нет нигде. У тебя земля. Он спросит еду через 10 секунд после того, как ты промолчишь, напомнит. Брось ему землю (Q).", "Берёт землю в левую руку, вытягивает руку и глядит на неё, говорит, что это не еда, и только потом кидает тебе. Первый раз спрашивает, ждёт 10 секунд и напоминает; после напоминания ждёт 30.", (с) -> голодный(с, (double)4.0F, (б) -> {
         б.addCommandTag("голод_без_обхода");
         тебе(б, new ItemStack(Items.DIRT));
      })));
   private static final int ПОРТАЛ = 4;
   private static final int[] случай = new int[5];
   private static final int ПЛОЩАДКА = 8;
   static final List<Проверка.Пункт> РЕПЛИКИ = List.of(new Проверка.Пункт("Голод: ты отказал", "Он голоден, еды нет. Он спросит еду: нажми R, «Нет».", "Грустная фраза вроде «ладно, сам поищу», глядя на тебя.", (с) -> голодный(с, (double)4.0F, (б) -> б.addCommandTag("голод_без_обхода"))), new Проверка.Пункт("Голод: дал еду", "Он голоден, у тебя хлеб и золотое яблоко. Он спросит еду: брось хлеб (Q). Нажми клавишу ещё раз и брось золотое яблоко.", "За хлеб радостное спасибо, ест. За золотое яблоко своя фраза: бережёт его, не ест.", (с) -> голодный(с, (double)4.0F, (б) -> {
         б.addCommandTag("голод_без_обхода");
         тебе(б, new ItemStack(Items.field_8229, 2));
         тебе(б, new ItemStack(Items.field_8463));
      })), new Проверка.Пункт("Голод: отдаёт тебе свою", "Он сыт, у него хлеб. Твоя полоска еды почти пустая. Стой рядом и смотри.", "Говорит «держи» или «ща! погодь!» и кидает тебе хлеб ровно на слове «держи», «на», «вот»; без такого слова — когда договорил.", (с) -> голодный(с, (double)9.0F, (б) -> {
         б.bag().setStack(0, new ItemStack(Items.field_8229, 5));
         PlayerEntity ты = б.getWorld().getClosestPlayer(б, (double)32.0F);
         if (ты != null) {
            ты.getHungerManager().setFoodLevel(4);
         }

      })), new Проверка.Пункт("Голод: охота, добыл, сырое", "Он голоден, кнопки нет, впереди две коровы. Смотри.", "Говорит, что идёт охотиться. Добыв последнего зверя, «есть!» или похожее. Ест сырое, иногда ворчит, что сырое.", (с) -> голодный(с, (double)4.0F, (б) -> {
         корова(б, -10, 2, false);
         корова(б, -12, -4, false);
      })), new Проверка.Пункт("Голод: зверь в воде", "Он голоден, корова в пруду в 9 блоках. Смотри.", "В воду за ней не лезет, фраза про воду. Если добыл её с берега, а мясо упало в воду, через 5 секунд бросает мясо и говорит про мясо в воде.", (с) -> голодный(с, (double)4.0F, (б) -> {
         ServerWorld мир = (ServerWorld)б.getWorld();
         int x0 = б.getBlockX() - 9;
         int z0 = б.getBlockZ();
         int y = мир.getTopY(Type.field_13203, x0, z0);

         for(int dx = -2; dx <= 2; ++dx) {
            for(int dz = -2; dz <= 2; ++dz) {
               мир.setBlockState(new BlockPos(x0 + dx, y - 1, z0 + dz), Blocks.field_10382.getDefaultState(), 3);
               мир.setBlockState(new BlockPos(x0 + dx, y - 2, z0 + dz), Blocks.field_10382.getDefaultState(), 3);
            }
         }

         EntityType.field_6085.spawn(мир, new BlockPos(x0, y - 1, z0), SpawnReason.field_16462);
      })), new Проверка.Пункт("Голод: не добраться до зверя", "Он голоден, блоков у него нет. Каждое нажатие клавиши: новый случай. Корова на каменном столбе, в яме, на островке за водой; потом так же свинья, овца, курица. Какой случай, пишет чат.", "Подходит, не может добраться и говорит фразу про этого зверя и про то, где он: выше, ниже или за преградой. Зверь остаётся там, цел.", (с) -> {
      int к = случай[0]++ % 12;
      EntityType<? extends AnimalEntity>[] звери = new EntityType[]{EntityType.field_6085, EntityType.field_6093, EntityType.field_6115, EntityType.field_6132};
      String[] места = new String[]{"выше", "ниже", "за преградой"};
      String где = места[к % 3];
      EntityType<? extends AnimalEntity> кто = звери[к / 3];
      голодный(с, (double)4.0F, (б) -> {
         недоступный(б, кто, где);
         PlayerEntity ты = б.getWorld().getClosestPlayer(б, (double)32.0F);
         if (ты != null) {
            String var10001 = кто.getName().getString();
            ты.sendMessage(Text.literal("Случай: " + var10001 + ", " + где), false);
         }

      });
   }), new Проверка.Пункт("Голод: Найди еды, разные случаи", "Каждое нажатие клавиши — новый случай, название в чате: дождь; зверей нет; он голоден; у тебя полный инвентарь; ты убегаешь. В каждом нажми R, «Попросить», «Найди еды».", "Дождь: «после дождя схожу», идёт, когда кончится. Зверей нет: два круга, второй шире, «прости, ничего не нашёл». Голоден: съедает кусок и говорит. Полный инвентарь: «положу тут». Убежал дальше 30 блоков: «еле нашёл тебя».", (с) -> {
      int к = случай[1]++ % 5;
      String[] имена = new String[]{"дождь", "зверей нет", "он голоден", "полный инвентарь", "убеги, пока он ходит"};
      голодный(с, к == 2 ? (double)3.5F : (double)8.0F, (б) -> {
         ServerWorld мир = (ServerWorld)б.getWorld();
         PlayerEntity ты = мир.getClosestPlayer(б, (double)32.0F);
         if (к != 1) {
            корова(б, -10, 2, false);
            корова(б, -12, -4, false);
            корова(б, -14, 6, false);
         }

         if (к == 0) {
            мир.getServer().getOverworld().setWeather(0, 6000, true, false);
         }

         if (к == 3 && ты != null) {
            for(int i = 0; i < 40; ++i) {
               ты.getInventory().insertStack(new ItemStack(Items.DIRT, 64));
            }
         }

         if (ты != null) {
            ты.sendMessage(Text.literal("Случай: " + имена[к]), false);
         }

      });
   }), new Проверка.Пункт("Голод: Найди еды, обижен", "Каждое нажатие клавиши — новый случай, название в чате: обижен за удары, за стену, за добычу. Нажми R, «Попросить», «Найди еды».", "Отказывает своей фразой на каждую обиду: про удары, про стену, про добычу.", (с) -> {
      int к = случай[2]++ % 3;
      голодный(с, (double)8.0F, (б) -> {
         long до = б.getWorld().getTime() + 2400L;
         if (к == 0) {
            б.обиделсяДо(до);
         } else if (к == 1) {
            б.обиделсяЗаСтену(до);
         } else {
            б.обиделсяЗаДобычу(до);
         }

         PlayerEntity ты = б.getWorld().getClosestPlayer(б, (double)32.0F);
         if (ты != null) {
            ты.sendMessage(Text.literal("Случай: обижен " + (к == 0 ? "за удары" : (к == 1 ? "за стену" : "за добычу"))), false);
         }

      });
   }), new Проверка.Пункт("Голод: с кнопкой", "«Иди за мной» нажата. Каждое нажатие клавиши: новый случай, какой, пишет чат. Всё время иди куда-нибудь, не стой: постоишь на месте полминуты, и «Иди за мной» выключится сама. «Чуть голоден»: иди с ним минуту, первый раз он забурчит через 30–60 секунд. «Голоднее»: рядом корова; пока он ест, ходи неподалёку, а вернётся к тебе, иди куда-нибудь подальше: после еды полминуты стоянки он считает заново.", "Чуть голоден: бурчит на ходу и идёт за тобой дальше, потом бурчит раз в 2–3 минуты. Голоднее: «схожу поесть, догоню», уходит к корове, добывает и ест, а вернувшись к тебе, «всё, поел», и идёт за тобой дальше.", (с) -> {
      int к = случай[3]++ % 2;
      голодный(с, к == 0 ? (double)6.0F : (double)4.0F, (б) -> {
         if (к == 1) {
            корова(б, -10, 2, false);
         }

         случай(б, к == 0 ? "чуть голоден" : "голоднее, рядом корова");
      }).заТобой();
   }), new Проверка.Пункт("Голод: ты ешь", "Он чуть голоден, у тебя хлеб. Съешь хлеб рядом с ним: держи ПКМ.", "Пока ты ешь, просит кусочек. Еду у тебя сам не просит: голоден ещё не так сильно.", (с) -> голодный(с, (double)6.0F, (б) -> {
         тебе(б, new ItemStack(Items.field_8229, 3));
         PlayerEntity ты = б.getWorld().getClosestPlayer(б, (double)32.0F);
         if (ты != null) {
            ты.getHungerManager().setFoodLevel(14);
         }

      })), new Проверка.Пункт("Голод: золотое от беды, чат", "Каждое нажатие клавиши: новый случай, какой, пишет чат. «Золотое яблоко»: у него золотое яблоко, через 5 секунд здоровья у него станет мало, смотри на него. «Совсем голоден»: он спросит еду, нажми R и выбери «Нет», потом подожди минуту.", "Золотое яблоко: съедает его и говорит про это. Совсем голоден: в чате красным «Боря очень голоден. Если не поест, упадёт в обморок.»", (с) -> {
      int к = случай[4]++ % 2;
      голодный(с, к == 0 ? (double)8.0F : 0.2, (б) -> {
         if (к == 0) {
            б.bag().setStack(0, new ItemStack(Items.field_8463));
         } else {
            б.addCommandTag("голод_без_обхода");
         }

         случай(б, к == 0 ? "золотое яблоко" : "совсем голоден");
      });
      if (к == 0) {
         с.через(100, (б) -> б.setHealth(5.0F));
      }

   }));
   private static final BlockPos ПЕЩЕРА = new BlockPos(4373, 58, -3113);
   public static final List<Проверка.Пункт> ПУНКТ_23 = List.of(new Проверка.Пункт("Огонь: пруд рядом", "Боря сыт и стоит перед тобой, за ним в 4 блоках пруд в кольце из чёрного камня. Через 2 секунды Боря загорится. Стой и смотри.", "Молча бежит к пруду, у края не мнётся, в воде мяукает «ай» и гаснет. Потом возвращается к своему делу.", (с) -> огонь(с, ПРУД_РЯДОМ).через(40, ПроверкаГолод::поджечь)), new Проверка.Пункт("Огонь: с «Иди за мной»", "«Иди за мной» нажата, ты стоишь, Боря рядом, слева пруд в кольце из чёрного камня. Через 2 секунды Боря загорится. Стой на месте.", "Бежит в пруд, гаснет и сразу возвращается к тебе. «Иди за мной» не выключилась.", (с) -> огонь(с, ПРУД_У_ТЕБЯ).заТобой().через(40, ПроверкаГолод::поджечь)), new Проверка.Пункт("Огонь: дождь, под навесом", "Идёт дождь. Боря стоит под навесом из бирюзовых досок, пруда нет. Через 3 секунды он загорится. Стой и смотри.", "Выходит из-под навеса под дождь и сразу гаснет.", (с) -> огонь(с, (BlockPos)null).через(1, (б) -> {
         навес((ServerWorld)б.getWorld());
         б.getServer().getOverworld().setWeather(0, 24000, true, false);
         ((ServerWorld)б.getWorld()).setRainGradient(1.0F);
         Проверка.погодаТебе(б.getServer(), true);
      }).через(60, ПроверкаГолод::поджечь)), new Проверка.Пункт("Огонь: пруд далеко", "Боря сыт и стоит перед тобой, за ним в 12 блоках пруд. Через 2 секунды Боря загорится.", "До пруда больше 8 шагов: в воду не бежит, горит, как раньше.", (с) -> огонь(с, ПРУД_ДАЛЕКО).через(40, ПроверкаГолод::поджечь)));
   private static final int ОГОНЬ_X = 4810;
   private static final int ОГОНЬ_Z = -3260;
   static final BlockPos ПРУД_РЯДОМ = new BlockPos(4799, 0, -3260);
   static final BlockPos ПРУД_У_ТЕБЯ = new BlockPos(4806, 0, -3265);
   static final BlockPos ПРУД_ДАЛЕКО = new BlockPos(4790, 0, -3260);
   static final BlockPos ПРУД_ДРАКА = new BlockPos(4797, 0, -3255);
   private static final List<BlockPos> ПРУДЫ;
   public static final List<Проверка.Пункт> ПУНКТ_22;
   public static final List<Проверка.Пункт> ПУНКТ_52;
   public static final List<Проверка.Пункт> ПУНКТ_49_50;

   private ПроверкаГолод() {
   }

   static Проверка.Сцена голодный(Проверка.Сцена с, double сыт, Consumer<BoryaEntity> ещё) {
      безДомика(с.мир);
      безПостроек(с.мир);
      безПортала(с.мир);
      безСтены(с.мир);
      return с.поле(4650, -3100, 3).через(1, (б) -> {
         б.addCommandTag("голод_без_жребия");
         безЗабора(б);
         сытость(б, сыт);
         безЗверей(б);
         ПроверкаЕда.безПрудов(б);
         ещё.accept(б);
      });
   }

   private static void безДомика(ServerWorld мир) {
      int cx = 4647;
      int y = Where.рельеф(мир, cx, -3100, Type.field_13195);

      for(BlockPos где : BlockPos.iterate(new BlockPos(cx - 3, y - 2, -3103), new BlockPos(cx + 3, y + 40, -3097))) {
         if (мир.getBlockState(где).isOf(Blocks.field_10161)) {
            мир.setBlockState(где, Blocks.field_10124.getDefaultState(), 3);
         }
      }

      for(VillagerEntity житель : мир.getNonSpectatingEntities(VillagerEntity.class, new net.minecraft.util.math.Box((double)(cx - 10), (double)(y - 4), (double)-3110.0F, (double)(cx + 10), (double)(y + 44), (double)-3090.0F))) {
         житель.discard();
      }

   }

   private static void безПостроек(ServerWorld мир) {
      int cx = 4638;

      for(int dx = -9; dx <= 10; ++dx) {
         for(int dz = -9; dz <= 9; ++dz) {
            int x = cx + dx;
            int z = -3100 + dz;
            int y = Where.рельеф(мир, x, z, Type.field_13195);

            for(int h = -12; h <= 12; ++h) {
               мир.setBlockState(new BlockPos(x, y + h, z), (h < -1 ? Blocks.field_10566 : (h == -1 ? Blocks.field_10219 : Blocks.field_10124)).getDefaultState(), 2);
            }
         }
      }

   }

   private static void безЗабора(BoryaEntity б) {
      for(BlockPos где : BlockPos.iterate(б.getBlockPos().method_10069(-24, -3, -24), б.getBlockPos().method_10069(24, 3, 24))) {
         if (б.getWorld().getBlockState(где).isOf(Blocks.field_10620)) {
            б.getWorld().setBlockState(где, Blocks.field_10124.getDefaultState(), 2);
         }
      }

   }

   static void сытость(BoryaEntity б, double сыт) {
      б.meters().set("сытость", сыт);
   }

   static double сытость(BoryaEntity б) {
      return б.meters().value("сытость");
   }

   static void тебеВЧат(BoryaEntity б, String что) {
      for(PlayerEntity ты : б.getWorld().getServer().getPlayerManager().getPlayerList()) {
         ты.sendMessage(Text.literal(что).formatted(Formatting.field_1065), false);
      }

   }

   private static void портал(ServerWorld мир) {
      int x = 4654;
      int y = Where.рельеф(мир, x, -3100, Type.field_13195);
      BlockState огонь = (BlockState)Blocks.field_10316.getDefaultState().with(NetherPortalBlock.AXIS, Axis.field_11051);

      for(int dz = -1; dz <= 2; ++dz) {
         for(int h = -1; h <= 3; ++h) {
            if (dz == -1 || dz == 2 || h == -1 || h == 3) {
               мир.setBlockState(new BlockPos(x, y + h, -3100 + dz), Blocks.field_10540.getDefaultState(), 3);
            }
         }
      }

      for(int dz = 0; dz <= 1; ++dz) {
         for(int h = 0; h <= 2; ++h) {
            мир.setBlockState(new BlockPos(x, y + h, -3100 + dz), огонь, 18);
         }
      }

   }

   private static void безПортала(ServerWorld мир) {
      int x = 4654;
      int y = Where.рельеф(мир, x, -3100, Type.field_13195);

      for(int dz = -1; dz <= 2; ++dz) {
         for(int h = -1; h <= 3; ++h) {
            BlockPos где = new BlockPos(x, y + h, -3100 + dz);
            if (мир.getBlockState(где).isOf(Blocks.field_10540) || мир.getBlockState(где).isOf(Blocks.field_10316)) {
               мир.setBlockState(где, (h == -1 ? Blocks.field_10219 : Blocks.field_10124).getDefaultState(), 18);
            }
         }
      }

   }

   static void безЗверей(BoryaEntity б) {
      for(AnimalEntity зверь : б.getWorld().getNonSpectatingEntities(AnimalEntity.class, (new net.minecraft.util.math.Box(б.getBlockPos())).expand((double)160.0F))) {
         зверь.discard();
      }

   }

   private static void случай(BoryaEntity б, String имя) {
      PlayerEntity ты = б.getWorld().getClosestPlayer(б, (double)32.0F);
      if (ты != null) {
         ты.sendMessage(Text.literal("Случай: " + имя), false);
      }

   }

   private static void тебе(BoryaEntity б, ItemStack что) {
      PlayerEntity ты = б.getWorld().getClosestPlayer(б, (double)32.0F);
      if (ты != null) {
         ты.getInventory().insertStack(что);
      }

   }

   private static void коровуВдали(BoryaEntity б, int даль) {
      ServerWorld мир = (ServerWorld)б.getWorld();

      for(int i = 0; i < 8; ++i) {
         double угол = (Math.PI / 2D) + (double)i * Math.PI / (double)4.0F;
         int x = (int)Math.floor(б.getX() + Math.cos(угол) * (double)даль);
         int z = (int)Math.floor(б.getZ() + Math.sin(угол) * (double)даль);
         int y = мир.getTopY(Type.field_13203, x, z);
         BlockPos где = new BlockPos(x, y, z);
         if (мир.getFluidState(где).isEmpty() && мир.getFluidState(где.method_10074()).isEmpty() && Math.abs((double)y - б.getY()) <= (double)6.0F) {
            EntityType.field_6085.spawn(мир, где, SpawnReason.field_16462);
            McFriend.LOGGER.info("ПРОВЕРКА | корова в {} бл от него: {}", даль, где.toShortString());
            return;
         }
      }

      McFriend.LOGGER.info("ПРОВЕРКА | суши в {} бл от него не нашлось: корову не поставил", даль);
   }

   private static void корова(BoryaEntity б, int dx, int dz, boolean загон) {
      ServerWorld мир = (ServerWorld)б.getWorld();
      int x = б.getBlockX() + dx;
      int z = б.getBlockZ() + dz;
      int y = мир.getTopY(Type.field_13203, x, z);
      if (загон) {
         for(int ex = -2; ex <= 2; ++ex) {
            for(int ez = -2; ez <= 2; ++ez) {
               if (Math.max(Math.abs(ex), Math.abs(ez)) == 2) {
                  мир.setBlockState(new BlockPos(x + ex, y, z + ez), Blocks.field_10620.getDefaultState(), 3);
               }
            }
         }
      }

      EntityType.field_6085.spawn(мир, new BlockPos(x, y, z), SpawnReason.field_16462);
   }

   private static void недоступный(BoryaEntity б, EntityType<? extends AnimalEntity> кто, String где) {
      ServerWorld мир = (ServerWorld)б.getWorld();
      int x0 = б.getBlockX() - 9;
      int z0 = б.getBlockZ();
      int y = б.getBlockY();

      for(int x = x0 - 8; x <= б.getBlockX() + 1; ++x) {
         for(int z = z0 - 8; z <= z0 + 8; ++z) {
            for(int h = -8; h <= 8; ++h) {
               мир.setBlockState(new BlockPos(x, y + h, z), (h < -1 ? Blocks.field_10566 : (h == -1 ? Blocks.field_10219 : Blocks.field_10124)).getDefaultState(), 2);
            }
         }
      }

      for(int dx = -5; dx <= 5; ++dx) {
         for(int dz = -5; dz <= 5; ++dz) {
            int край = Math.max(Math.abs(dx), Math.abs(dz));
            BlockPos низ = new BlockPos(x0 + dx, y, z0 + dz);
            if (где.equals("выше") && край <= 1) {
               for(int h = 0; h < 4; ++h) {
                  мир.setBlockState(низ.up(h), Blocks.field_10340.getDefaultState(), 3);
               }
            } else if (где.equals("ниже") && край <= 2) {
               for(int h = 1; h <= 6; ++h) {
                  мир.setBlockState(низ.method_10087(h), (край != 2 && h != 6 ? Blocks.field_10124 : Blocks.field_10445).getDefaultState(), 3);
               }
            } else if (где.equals("за преградой") && край >= 2) {
               мир.setBlockState(низ.method_10087(1), Blocks.field_10382.getDefaultState(), 3);
               мир.setBlockState(низ.method_10087(2), Blocks.field_10382.getDefaultState(), 3);
            }
         }
      }

      int yз = где.equals("выше") ? y + 4 : (где.equals("ниже") ? y - 5 : y);
      AnimalEntity зверь = (AnimalEntity)кто.spawn(мир, new BlockPos(x0, yз, z0), SpawnReason.field_16462);
      if (зверь != null && где.equals("за преградой")) {
         зверь.addStatusEffect(new StatusEffectInstance(StatusEffects.field_5909, 12000, 9, false, false));
      }

      б.bag().clear();
   }

   private static Проверка.Сцена огонь(Проверка.Сцена с, BlockPos пруд) {
      return с.поле(4810, -3260, 6).через(1, (б) -> {
         б.addCommandTag("голод_без_жребия");
         безЗверей(б);
         сытость(б, (double)10.0F);
         б.снаряжение().ужеПросил();
         if (пруд != null) {
            пруд((ServerWorld)б.getWorld(), пруд);
         }

      });
   }

   static void поджечьНадолго(BoryaEntity б) {
      б.setFireTicks(200);
      McFriend.LOGGER.info("ПРОВЕРКА | Боря подожжён в драке на 10 с");
   }

   static void поджечь(BoryaEntity б) {
      б.setFireTicks(160);
      McFriend.LOGGER.info("ПРОВЕРКА | Боря подожжён на 8 с");
   }

   static void пруд(ServerWorld мир, BlockPos середина) {
      int y = мир.getTopY(Type.field_13203, середина.getX(), середина.getZ());

      for(int dx = -2; dx <= 2; ++dx) {
         for(int dz = -2; dz <= 2; ++dz) {
            boolean край = Math.abs(dx) == 2 || Math.abs(dz) == 2;
            int x = середина.getX() + dx;
            int z = середина.getZ() + dz;
            мир.setBlockState(new BlockPos(x, y - 1, z), Blocks.field_23873.getDefaultState(), 2);
            мир.setBlockState(new BlockPos(x, y, z), (край ? Blocks.field_23873 : Blocks.field_10382).getDefaultState(), 2);
            мир.setBlockState(new BlockPos(x, y + 1, z), Blocks.field_10124.getDefaultState(), 2);
         }
      }

   }

   private static void навес(ServerWorld мир) {
      int y = мир.getTopY(Type.field_13203, 4804, -3260);

      for(int dx = -1; dx <= 1; ++dx) {
         for(int dz = -1; dz <= 1; ++dz) {
            мир.setBlockState(new BlockPos(4804 + dx, y + 3, -3260 + dz), Blocks.field_22127.getDefaultState(), 2);
         }
      }

   }

   private static int кольцо(ServerWorld мир, BlockPos середина) {
      int y = мир.getTopY(Type.field_13203, середина.getX() + 2, середина.getZ()) - 1;
      return мир.getBlockState(new BlockPos(середина.getX() + 2, y, середина.getZ())).isOf(Blocks.field_23873) ? y : Integer.MIN_VALUE;
   }

   static void безПрудов(ServerWorld мир) {
      for(BlockPos середина : ПРУДЫ) {
         int уровень = кольцо(мир, середина);
         if (уровень != Integer.MIN_VALUE) {
            for(int dx = -2; dx <= 2; ++dx) {
               for(int dz = -2; dz <= 2; ++dz) {
                  BlockPos где = new BlockPos(середина.getX() + dx, уровень, середина.getZ() + dz);
                  if (мир.getBlockState(где).isOf(Blocks.field_10382) || мир.getBlockState(где).isOf(Blocks.field_23873)) {
                     мир.setBlockState(где, Blocks.field_10124.getDefaultState(), 2);
                  }

                  if (мир.getBlockState(где.method_10074()).isOf(Blocks.field_23873)) {
                     мир.setBlockState(где.method_10074(), Blocks.field_10566.getDefaultState(), 2);
                  }
               }
            }
         }
      }

      int y = мир.getTopY(Type.field_13203, 4804, -3260);

      for(int h = y - 6; h <= y; ++h) {
         for(int dx = -1; dx <= 1; ++dx) {
            for(int dz = -1; dz <= 1; ++dz) {
               BlockPos где = new BlockPos(4804 + dx, h, -3260 + dz);
               if (мир.getBlockState(где).isOf(Blocks.field_22127)) {
                  мир.setBlockState(где, Blocks.field_10124.getDefaultState(), 2);
               }
            }
         }
      }

   }

   private static void сМечомВМешке(BoryaEntity б) {
      б.снаряжение().ужеПросил();

      for(int i = 0; i < б.bag().size(); ++i) {
         if (б.bag().getStack(i).isEmpty()) {
            б.bag().setStack(i, new ItemStack(Items.field_8091));
            return;
         }
      }

   }

   private static void трескаВРуку(BoryaEntity б) {
      PlayerEntity ты = б.getWorld().getClosestPlayer(б, (double)32.0F);
      if (ты != null) {
         ты.getInventory().setStack(ты.getInventory().selectedSlot, new ItemStack(Items.field_8429, 3));
      }

   }

   static void сказатьПроРыбу(BoryaEntity б) {
      Lines.Фраза фраза = (Lines.Фраза)Lines.все(Lines.УСТАВИЛСЯ).stream().filter(Рыба::проРыбу).findFirst().orElse((Object)null);
      if (фраза == null) {
         McFriend.LOGGER.warn("ПРОВЕРКА | фразы про рыбу в stare.md нет");
      } else {
         б.рыба().сброс();
         б.said().сказал(Lines.УСТАВИЛСЯ, б.getWorld().getTime());
         б.met().встретил(Lines.УСТАВИЛСЯ);
         б.bubble().сказать((Lines.Фраза)фраза, (Object)null);
         б.рыба().сказал(б, фраза);
      }
   }

   static Проверка.Сцена заСтеной(Проверка.Сцена с, Block блок) {
      безДомика(с.мир);
      безПостроек(с.мир);
      безПортала(с.мир);
      безСтены(с.мир);
      return с.поле(4650, -3100, 7).через(1, (б) -> {
         б.addCommandTag("голод_без_жребия");
         б.addCommandTag("голод_без_обхода");
         безЗабора(б);
         безЗверей(б);
         стена((ServerWorld)б.getWorld(), блок);
         сытость(б, (double)4.0F);
      });
   }

   private static void стена(ServerWorld мир, Block блок) {
      for(int dz = -3; dz <= 3; ++dz) {
         int y = мир.getTopY(Type.field_13203, 4647, -3100 + dz);

         for(int h = 0; h <= 2; ++h) {
            мир.setBlockState(new BlockPos(4647, y + h, -3100 + dz), блок.getDefaultState(), 3);
         }
      }

   }

   static void безСтены(ServerWorld мир) {
      for(int dz = -3; dz <= 3; ++dz) {
         int y = мир.getTopY(Type.field_13203, 4647, -3100 + dz);

         for(int h = y - 4; h <= y + 1; ++h) {
            BlockPos где = new BlockPos(4647, h, -3100 + dz);
            if (мир.getBlockState(где).isOf(Blocks.field_10056) || мир.getBlockState(где).isOf(Blocks.field_10033)) {
               мир.setBlockState(где, Blocks.field_10124.getDefaultState(), 3);
            }
         }
      }

   }

   private static void сундук(BoryaEntity б) {
      ServerWorld мир = (ServerWorld)б.getWorld();
      HomeMemory.Дом дом = б.дом().дом();
      if (дом != null) {
         BlockPos где = new BlockPos(ДОМИК.getX() + 1, дом.низ(), ДОМИК.getZ() - 1);
         мир.setBlockState(где, Blocks.field_10034.getDefaultState(), 3);
         Inventory ящик = Box.at(мир, где);
         if (ящик != null) {
            ящик.setStack(0, new ItemStack(Items.field_8229, 6));
            ящик.setStack(1, new ItemStack(Items.field_8463));
            ящик.setStack(2, new ItemStack(Items.field_8511, 2));
         }

      }
   }

   static {
      ПРУДЫ = List.of(ПРУД_РЯДОМ, ПРУД_У_ТЕБЯ, ПРУД_ДАЛЕКО, ПРУД_ДРАКА);
      ПУНКТ_22 = List.of(new Проверка.Пункт("Рыба: «я в деле»", "Боря сыт и стоит рядом. Через секунду он скажет «…смотря сколько дашь рыбы». В руке у тебя треска: брось одну Боре (Q), глядя на него. Когда он договорит, брось вторую.", "Поднимает рыбу, держит её в вытянутой руке перед собой и смотрит на неё около 3 секунд, потом следит за тобой около 2 секунд и говорит «Я в деле.». Всё это время лицо с прищуром. Вторую рыбу молча кладёт в карман.", (с) -> голодный(с, (double)10.0F, ПроверкаГолод::сМечомВМешке).через(1, ПроверкаГолод::трескаВРуку).через(20, ПроверкаГолод::сказатьПроРыбу)), new Проверка.Пункт("Рыба: просит еду", "Боря голоден, еды и зверей нет. Когда он попросит еду, скажет и «…смотря сколько дашь рыбы». Брось ему треску (Q), глядя на него.", "Это ответ на просьбу: ест и говорит спасибо, без «Я в деле.».", (с) -> голодный(с, (double)4.0F, (б) -> б.addCommandTag("голод_без_обхода")).через(1, ПроверкаГолод::трескаВРуку).когда((б) -> {
            Task patt0$temp = б.tasks().current();
            boolean var10000;
            if (patt0$temp instanceof Поесть еда) {
               if (еда.просит()) {
                  var10000 = true;
                  return var10000;
               }
            }

            var10000 = false;
            return var10000;
         }, ПроверкаГолод::сказатьПроРыбу)));
      ПУНКТ_52 = List.of(new Проверка.Пункт("Голод: ты за стеной", "Поле, Боря голоден, еды и зверей нет. Между вами каменная стена. Стой на месте и жди.", "Через стену еду не просит. Обходит стену, встаёт там, откуда тебя видно, и только тогда просит.", (с) -> заСтеной(с, Blocks.field_10056)), new Проверка.Пункт("Голод: «всё, поел», ты ходишь вокруг", "«Иди за мной» нажата, он голоден, корова в 10 блоках от него. Стой и жди: он сходит поесть и вернётся к тебе. Когда скажет «всё, поел», обойди его, не дальше 3 блоков.", "Пока звучит «всё, поел», он смотрит на тебя и поворачивает голову за тобой до конца фразы, а не в сторону. Отойдёшь дальше 5 блоков: глянет секунду и пойдёт за тобой, договаривая на ходу.", (с) -> голодный(с, (double)4.0F, (б) -> корова(б, -10, 2, false)).заТобой()), new Проверка.Пункт("Голод: ты за стеклом", "То же поле и то же, но стена стеклянная. Стой на месте и жди.", "Сквозь стекло тебя видно: просит сразу, из-за стекла, стену не обходит.", (с) -> заСтеной(с, Blocks.field_10033)));
      ПУНКТ_49_50 = List.of(new Проверка.Пункт("Голод: ты отказал, потом снова", "Он голоден, еды нет. Он спросит еду: нажми R и выбери «Нет». Стой рядом и жди. 5 минут ждать не надо: в этой сцене он спросит снова через 25 секунд.", "Второй раз просит обычной фразой, как в первый, например «есть что поесть?». Не «наконец-то!» и не «где ты был?»: ты ведь был рядом.", (с) -> голодный(с, (double)4.0F, (б) -> {
            б.addCommandTag("голод_без_обхода");
            б.addCommandTag("голод_просит_быстро");
            б.addCommandTag("голод_ждал_быстро");
         })), new Проверка.Пункт("Голод: прошлый раз без тебя", "Он в 130 блоках к западу от тебя, за озером, голоден, рядом с ним две коровы. Стой на месте, пока в чате не будет «Боря поел»: корову он добудет сам. Потом иди к нему. Когда подойдёшь, он снова проголодается: это делает сцена.", "Пока ты далеко, добывает корову и ест. Ты подошёл, он снова голоден и просит обычной фразой, например «есть что поесть?». Не «наконец-то!» и не «где ты был?»: этот голод начался при тебе.", (с) -> {
         безДомика(с.мир);
         безПостроек(с.мир);
         безПортала(с.мир);
         с.поле(4780, -3100, 133).через(1, (б) -> {
            б.addCommandTag("голод_без_жребия");
            б.addCommandTag("голод_без_обхода");
            б.addCommandTag("голод_ждал_быстро");
            безЗабора(б);
            сытость(б, (double)4.0F);
            безЗверей(б);
            корова(б, -10, 2, false);
            корова(б, -12, -4, false);
            Проверка.ждать((кто) -> сытость(кто) >= (double)5.0F, (кто) -> {
               тебеВЧат(кто, "Боря поел. Теперь иди к нему.");
               Проверка.ждать((он) -> он.getWorld().getClosestPlayer(он, (double)8.0F) != null, (он) -> {
                  безЗверей(он);
                  он.bag().clear();
                  сытость(он, (double)4.0F);
               });
            });
         });
      }), new Проверка.Пункт("Голод: ты в шахте", "Ты у входа в пещеру, вход на запад. Боря сыт. Спустись в пещеру шагов на 32, до высоты 43 или ниже: внизу он проголодается. Побудь внизу 40 секунд и поднимись наверх. 2 минуты ждать не надо: в этой сцене хватит 20 секунд.", "Вниз за тобой не идёт: ни просить еду, ни к тебе, ждёт у входа. Поднялся: подходит и просит «наконец-то! есть что поесть?» или похожей фразой. «Наконец-то вышел!» не говорит.", (с) -> с.наМесте(ПЕЩЕРА, 90.0F).через(1, (б) -> {
            б.addCommandTag("голод_без_жребия");
            б.addCommandTag("голод_без_обхода");
            б.addCommandTag("голод_ждал_быстро");
            безЗверей(б);
            сытость(б, (double)6.0F);
            Проверка.ждать((кто) -> кто.шахта().нельзяЗаТобой(), (кто) -> сытость(кто, (double)4.0F));
         })), new Проверка.Пункт("Голод: ты в аду", "У тебя за спиной горит портал в ад. Боря сыт. Зайди в портал и побудь в аду 40 секунд: пока тебя нет, он проголодается. Потом вернись через тот же портал. 2 минуты ждать не надо: в этой сцене хватит 20 секунд.", "Пока ты в аду, ждёт тут. Вернулся: подходит и просит «наконец-то! есть что поесть?» или похожей фразой. Через стену не просит: если между вами стена, сперва встаёт туда, откуда тебя видно.", (с) -> голодный(с, (double)6.0F, (б) -> {
            б.addCommandTag("голод_без_обхода");
            б.addCommandTag("голод_ждал_быстро");
            портал((ServerWorld)б.getWorld());
            Проверка.ждать((кто) -> кто.getWorld().getPlayers().stream().noneMatch((п) -> !п.isSpectator()), (кто) -> сытость(кто, (double)4.0F));
         })), new Проверка.Пункт("Голод: с кнопкой, ты ходишь рядом", "«Иди за мной» нажата, он голоден, корова в 10 блоках от него. Пока он ходит к корове и ест, ходи неподалёку, не дальше 30 блоков отсюда. Вернётся к тебе: иди куда-нибудь подальше, он за тобой.", "«Схожу поесть, догоню», добывает корову, ест. Вернулся: «всё, поел» и идёт за тобой дальше. Сразу, как вернулся, не говорит, что ты остановился.", (с) -> голодный(с, (double)4.0F, (б) -> корова(б, -10, 2, false)).заТобой()), new Проверка.Пункт("Голод: с кнопкой, ты стоишь", "«Иди за мной» нажата, он голоден, корова в 10 блоках от него. Стой на месте всё время и смотри.", "«Схожу поесть, догоню», добывает корову, ест. Вернулся: «всё, поел». Примерно через полминуты после еды говорит, что ты остановился, и «Иди за мной» выключается. Не сразу, как вернулся.", (с) -> голодный(с, (double)4.0F, (б) -> корова(б, -10, 2, false)).заТобой()));
   }
}
