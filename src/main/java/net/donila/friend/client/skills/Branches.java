package net.donila.friend.client.skills;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class Branches {
   static final Set<String> ЗАБАГОВАНЫ = Set.of("шахта", "добыча");
   static final String ЗАБАГОВАНО = "Пока очень забаговано";
   static final int ЗАБАГОВАНО_ЦВЕТ = 16733525;
   private static final String[] МАТЕРИАЛ = new String[]{"Деревянные", "Каменные и золотые", "Железные", "Алмазные", "Незеритовые"};
   private static final String[] ЧЕМ = new String[]{"деревянными", "каменными и золотыми", "железными", "алмазными", "незеритовыми"};
   private static final Item[][] ИНСТРУМЕНТЫ;
   static final Ветка БОРЯ;

   private Branches() {
   }

   static {
      ИНСТРУМЕНТЫ = new Item[][]{{Items.field_8406, Items.field_8876, Items.field_8167}, {Items.field_8062, Items.field_8776, Items.field_8431}, {Items.field_8475, Items.field_8699, Items.field_8609}, {Items.field_8556, Items.field_8250, Items.field_8527}, {Items.field_22025, Items.field_22023, Items.field_22026}};
      List<Узел> узлы = new ArrayList();

      for(int i = 0; i < 5; ++i) {
         Item[] и = ИНСТРУМЕНТЫ[i];
         String var10003 = "и" + (i + 1);
         int var10005 = i + 1;
         Вид var10006 = Branches.Вид.МОЖНО;
         ItemStack var10007 = new ItemStack(и[0]);
         List var10012 = List.of(new Веер(new ItemStack(и[1]), -38.0F), new Веер(new ItemStack(и[2]), 38.0F));
         Знак var10014 = Branches.Знак.НИЧЕГО;
         String var10015 = МАТЕРИАЛ[i] + " инструменты";
         String var10016 = ЧЕМ[i];
         узлы.add(new Узел(var10003, 0, var10005, var10006, var10007, -1.0F, -2.0F, -11.0F, 13.0F, var10012, true, var10014, var10015, "Работает " + var10016 + " инструментами."));
      }

      узлы.add(new Узел("бой", 1, 1, Branches.Вид.МОЖНО, new ItemStack(Items.field_8371), -1.0F, -2.0F, -11.0F, 13.0F, List.of(), true, Branches.Знак.НИЧЕГО, "Бой", "Учится драться. Открывает ветку боя."));
      узлы.add(new Узел("шахта", 1, 2, Branches.Вид.МОЖНО, new ItemStack(Items.LANTERN), -1.0F, -2.0F, -11.0F, 13.0F, List.of(), true, Branches.Знак.НИЧЕГО, "Шахта", "Ходит с тобой в шахту."));
      узлы.add(new Узел("добыча", 1, 4, Branches.Вид.МОЖНО, new ItemStack(Items.CRAFTING_TABLE), -1.0F, -2.0F, -11.0F, 13.0F, List.of(), true, Branches.Знак.НИЧЕГО, "Добыча", "Сам делает себе вещи."));
      int[][] пустые = new int[][]{{1, 5}, {2, 1}, {2, 3}, {2, 5}, {3, 2}, {3, 3}, {3, 5}};

      for(int[] п : пустые) {
         узлы.add(new Узел("?" + п[0] + п[1], п[0], п[1], Branches.Вид.ПУСТО, ItemStack.EMPTY, 0.0F, 0.0F, 0.0F, 0.0F, List.of(), true, Branches.Знак.НИЧЕГО, "", ""));
      }

      БОРЯ = new Ветка("borya", "Боря", McFriend.id("textures/gui/skills/branch_borya.png"), List.copyOf(узлы), List.of("Инструменты", "Ловкость", "Выносливость", "Мешок"), Set.of());
   }

   @Environment(EnvType.CLIENT)
   static enum Вид {
      ЕСТЬ,
      МОЖНО,
      ПУСТО;

      // $FF: synthetic method
      private static Вид[] $values() {
         return new Вид[]{ЕСТЬ, МОЖНО, ПУСТО};
      }
   }

   @Environment(EnvType.CLIENT)
   static enum Знак {
      НИЧЕГО,
      КРИТ,
      ВЗМАХ;

      // $FF: synthetic method
      private static Знак[] $values() {
         return new Знак[]{НИЧЕГО, КРИТ, ВЗМАХ};
      }
   }

   @Environment(EnvType.CLIENT)
   static record Веер(ItemStack что, float угол) {
   }

   @Environment(EnvType.CLIENT)
   static record Узел(String id, int ряд, int ст, Вид вид, ItemStack значок, float sx, float sy, float рукX, float рукY, List<Веер> веер, boolean место, Знак знак, String имя, String что) {
   }

   @Environment(EnvType.CLIENT)
   static record Ветка(String id, String название, Identifier окно, List<Узел> узлы, List<String> ряды, Set<Integer> безСвязей) {
   }
}
