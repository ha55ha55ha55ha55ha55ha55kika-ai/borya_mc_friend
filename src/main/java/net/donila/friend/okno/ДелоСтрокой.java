package net.donila.friend.okno;

import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.Map;
import java.util.function.Function;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Task;
import net.donila.friend.task.Мастерит;

public final class ДелоСтрокой {
   public static final int БЕЗ = 0;
   public static final int СЕРДЦЕ = 1;
   public static final int МОЛНИЯ = 2;
   private static final Map<String, Как> ДЕЛА;
   private static final Как ПРИКАЗ;
   private static final Как НИЧЕГО;

   private ДелоСтрокой() {
   }

   private static Как вещь(String строка, Item что) {
      return new Как(строка, (б) -> new ItemStack(что), 0);
   }

   private static Как вЛевой(String строка) {
      return new Как(строка, (б) -> б.getOffHandStack().copyWithCount(1), 0);
   }

   private static Как делает(String строка, Item обычно) {
      return new Как(строка, (б) -> {
         Task patt0$temp = б.tasks().current();
         ItemStack var10000;
         if (patt0$temp instanceof Мастерит м) {
            var10000 = м.мастерит();
         } else {
            var10000 = ItemStack.EMPTY;
         }

         ItemStack что = var10000;
         return что.isEmpty() ? new ItemStack(обычно) : что.copyWithCount(1);
      }, 0);
   }

   private static ItemStack брошено(BoryaEntity б) {
      ItemEntity e = б.брошеноМне();
      return e != null && e.isAlive() ? e.getStack().copyWithCount(1) : б.getMainHandStack().copyWithCount(1);
   }

   public static Дело из(BoryaEntity б) {
      Task дело = б.tasks().current();
      Как как = б.ordered() ? ПРИКАЗ : (дело == null ? НИЧЕГО : (Как)ДЕЛА.get(дело.name()));
      if (как == null) {
         String имя = дело.name();
         return new Дело(имя.isEmpty() ? НИЧЕГО.строка() : Character.toUpperCase(имя.charAt(0)) + имя.substring(1), ItemStack.EMPTY, 0);
      } else {
         return new Дело(как.строка(), (ItemStack)как.значок().apply(б), как.особый());
      }
   }

   static {
      ДЕЛА = Map.ofEntries(Map.entry("nothing to do", вещь("Ничего не делает", Items.field_8557)), Map.entry("дома", вещь("Дома", Items.OAK_DOOR)), Map.entry("ходить за мной", вещь("Идёт за тобой", Items.field_8251)), Map.entry("добыть дерево", вещь("Рубит дерево для тебя", Items.OAK_LOG)), Map.entry("Поесть", вещь("Ищет, что поесть", Items.field_8176)), Map.entry("спать", вещь("Спит", Items.RED_BED)), Map.entry("нести кровать", вещь("Несёт кровать", Items.RED_BED)), Map.entry("дерётся", вещь("Дерётся", Items.field_8371)), Map.entry("враг атакует", вещь("Прячется от врага", Items.field_8255)), Map.entry("страх", вещь("Боится", Items.field_8073)), Map.entry("грохот", вещь("Испугался грохота", Items.field_8054)), Map.entry("укрыться", вещь("Прячется от дождя", Items.field_8705)), Map.entry("вылез из воды", вещь("Вылез из воды", Items.LILY_PAD)), Map.entry("цветок", вЛевой("Рассматривает цветок")), Map.entry("получил", вЛевой("Рассматривает подарок")), Map.entry("рыба", вЛевой("Рассматривает рыбу")), Map.entry("отдаёт обратно", вЛевой("Отдаёт тебе вещь")), Map.entry("поднимает, что ты бросил", new Как("Подбирает, что ты бросил", ДелоСтрокой::брошено, 0)), Map.entry("замурован", вещь("Выбирается из ловушки", Items.field_8403)), Map.entry("уступает", вещь("Уступает тебе место", Items.OAK_PLANKS)), Map.entry("ворчит на тебя", вещь("Ворчит на тебя", Items.field_39057)), Map.entry("сказать тебе", вещь("Хочет тебе что-то сказать", Items.field_8674)), Map.entry("издали", вещь("Смотрит издали", Items.field_27070)), Map.entry("разобрать стройку", вещь("Разбирает свою стройку", Items.COBBLESTONE)), Map.entry("копает себе землю", вещь("Копает себе землю", Items.DIRT)), Map.entry("рубит себе дерево", вещь("Рубит себе дерево", Items.OAK_LOG)), Map.entry("делает топор", делает("Делает топор", Items.field_8406)), Map.entry("делает кирку", делает("Делает кирку", Items.field_8647)), Map.entry("делает лопату", делает("Делает лопату", Items.field_8876)), Map.entry("делает мотыгу", делает("Делает мотыгу", Items.field_8167)), Map.entry("делает меч", делает("Делает меч", Items.field_8091)), Map.entry("идёт за камнем", вещь("Идёт за камнем", Items.COBBLESTONE)), Map.entry("копает себе камень", вещь("Копает себе камень", Items.COBBLESTONE)), Map.entry("просит булыжник", вещь("Просит булыжник", Items.COBBLESTONE)), Map.entry("берёт булыжник из сундука", вещь("Берёт булыжник из сундука", Items.CHEST)), Map.entry("берёт дерево из сундука", вещь("Берёт дерево из сундука", Items.CHEST)), Map.entry("кладёт дерево в сундук", вещь("Кладёт дерево в сундук", Items.CHEST)), Map.entry("берёт инструмент из сундука", вещь("Берёт инструмент из сундука", Items.CHEST)), Map.entry("ставит верстак", вещь("Ставит верстак", Items.CRAFTING_TABLE)), Map.entry("забирает свой верстак", вещь("Забирает свой верстак", Items.CRAFTING_TABLE)), Map.entry("делает себе вещи", вещь("Делает себе вещи", Items.CRAFTING_TABLE)), Map.entry("идёт за деревом", вещь("Идёт за деревом", Items.OAK_LOG)), Map.entry("просит дерево", вещь("Просит дерево", Items.OAK_LOG)), Map.entry("берёт железо из сундука", вещь("Берёт железо из сундука", Items.CHEST)), Map.entry("берёт топливо из сундука", вещь("Берёт топливо из сундука", Items.CHEST)), Map.entry("просит железо", вещь("Просит железо", Items.field_8620)), Map.entry("ставит печку", вещь("Ставит печку", Items.FURNACE)), Map.entry("плавит железо", вещь("Плавит железо", Items.FURNACE)), Map.entry("просит вернуть", вещь("Просит вернуть своё", Items.FURNACE)), Map.entry("подбирает своё у печки", вещь("Подбирает своё у печки", Items.FURNACE)), Map.entry("забирает свою печку", вещь("Забирает свою печку", Items.FURNACE)), Map.entry("делает нагрудник", делает("Делает нагрудник", Items.field_8523)), Map.entry("делает поножи", делает("Делает поножи", Items.field_8396)), Map.entry("делает ботинки", делает("Делает ботинки", Items.field_8660)), Map.entry("делает шлем", делает("Делает шлем", Items.field_8743)), Map.entry("делает щит", делает("Делает щит", Items.field_8255)), Map.entry("берёт блоки из сундука", вещь("Берёт блоки из сундука", Items.CHEST)), Map.entry("кладёт лишние блоки в сундук", вещь("Кладёт лишние блоки в сундук", Items.CHEST)), Map.entry("собирает саженцы", вещь("Собирает саженцы", Items.OAK_SAPLING)), Map.entry("кладёт саженцы в сундук", вещь("Кладёт саженцы в сундук", Items.CHEST)), Map.entry("берёт саженцы из сундука", вещь("Берёт саженцы из сундука", Items.CHEST)), Map.entry("сажает рощу", вещь("Сажает рощу", Items.OAK_SAPLING)), Map.entry("идёт домой", вещь("Идёт домой", Items.OAK_DOOR)), Map.entry("ждёт у входа", вещь("Ждёт тебя у входа", Items.TORCH)), Map.entry("в своей шахте", вещь("В своей шахте", Items.field_8403)), Map.entry("обморок", new Как("В обмороке", (б) -> ItemStack.EMPTY, 2)), Map.entry("без сознания", new Как("Без сознания", (б) -> ItemStack.EMPTY, 1)));
      ПРИКАЗ = вещь("Выполняет приказ", Items.field_8895);
      НИЧЕГО = (Как)ДЕЛА.get("nothing to do");
   }

   public static record Дело(String строка, ItemStack значок, int особый) {
   }

   private static record Как(String строка, Function<BoryaEntity, ItemStack> значок, int особый) {
   }
}
