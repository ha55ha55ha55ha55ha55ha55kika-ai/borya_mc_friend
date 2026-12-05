package net.donila.friend.talk;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Meter;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;

public final class Talk {
   public static final String МОЛЧИТ = "молчит";
   public static final String ДАЛ_ВЕЩЬ = "дал вещь";
   public static final int LONGEST_WAIT = 600;
   static final String COMMAND = "mcfriend";
   static final int SILENCE = -1;
   private static final Map<Long, Line> open = new HashMap();
   private static long nextId = 1L;

   private Talk() {
   }

   public static Line begin(BoryaEntity who, ServerPlayerEntity to, String name, String task, List<String> answers, boolean wait, int seconds, boolean llm, Object чья) {
      MinecraftServer server = to.server;
      List<String> own = new ArrayList();
      boolean wantsGift = false;

      for(String answer : answers) {
         if (!"молчит".equals(answer)) {
            if ("дал вещь".equals(answer)) {
               wantsGift = true;
            } else {
               own.add(answer);
            }
         }
      }

      long until = wait ? (long)server.getTicks() + 20L * (long)Math.max(1, Math.min(600, seconds)) : Long.MAX_VALUE;
      Line line = new Line((long)(nextId++), to.getUuid(), who.getUuid(), own, wait && wantsGift, until);
      prompt(who, name, task, own, wait, line.wantsGift, line.id);
      if (llm) {
         to.sendMessage(Text.literal("[ЛЛМ ещё не подключена — говорю по-тестовому]").formatted(Formatting.field_1063));
      }

      who.bubble().сказать(task, "спокойно", чья);
      if (!wait) {
         line.answer = "";
         return line;
      } else {
         to.sendMessage(buttons(line));
         open.put(line.id, line);
         return line;
      }
   }

   private static Text buttons(Line line) {
      MutableText row = Text.literal("  ");

      for(int i = 0; i < line.answers.size(); ++i) {
         row.append(button("[" + (String)line.answers.get(i) + "]", line.id, i, Formatting.field_1054));
         row.append(" ");
      }

      return row.append(button("[промолчать]", line.id, -1, Formatting.field_1080));
   }

   private static Text button(String text, long id, int index, Formatting colour) {
      return Text.literal(text).styled((style) -> style.withColor(colour).withClickEvent(new ClickEvent(net.minecraft.text.ClickEvent.Action.field_11750, "/mcfriend answer " + id + " " + index)).withHoverEvent(new HoverEvent(net.minecraft.text.HoverEvent.Action.field_24342, Text.literal(index == -1 ? "ответить молчанием" : "ответить так"))));
   }

   static Reply answer(long id, int index, ServerPlayerEntity from) {
      Line line = (Line)open.get(id);
      if (line == null) {
         return new Reply(false, "этот разговор уже кончился");
      } else if (!line.player.equals(from.getUuid())) {
         return new Reply(false, "спрашивали не тебя");
      } else if (index == -1 || index >= 0 && index < line.answers.size()) {
         String chosen = index == -1 ? "молчит" : (String)line.answers.get(index);
         finish(line, chosen);
         return new Reply(true, chosen);
      } else {
         return new Reply(false, "такого ответа нет");
      }
   }

   public static void gift(BoryaEntity who, PlayerEntity from, ItemStack what) {
      if (from != null && what != null && !what.isEmpty() && !open.isEmpty()) {
         for(Line line : List.copyOf(open.values())) {
            if (line.wantsGift && line.player.equals(from.getUuid()) && line.asked.equals(who.getUuid())) {
               line.given = what.copy();
               line.giver = from;
               finish(line, "дал вещь");
               return;
            }
         }

      }
   }

   public static void cancel(Line line) {
      if (line != null) {
         open.remove(line.id);
      }

   }

   public static void hold(Line line) {
      if (line != null && line.answer == null && line.until != Long.MAX_VALUE) {
         ++line.until;
      }

   }

   public static void tick(MinecraftServer server) {
      if (!open.isEmpty()) {
         long now = (long)server.getTicks();
         Iterator<Line> it = open.values().iterator();

         while(it.hasNext()) {
            Line line = (Line)it.next();
            if (now > line.until) {
               it.remove();
               settle(line, "молчит");
            }
         }

      }
   }

   private static void finish(Line line, String answer) {
      open.remove(line.id);
      settle(line, answer);
   }

   private static void settle(Line line, String answer) {
      line.answer = answer;
      McFriend.LOGGER.info("Разговор {}: кончился ответом «{}»", line.id, answer);
      if (line.then != null) {
         line.then.accept(answer);
      }

   }

   private static void prompt(BoryaEntity who, String name, String task, List<String> answers, boolean wait, boolean gift, long id) {
      StringBuilder text = new StringBuilder();
      text.append("# разговор «").append(name).append("», ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append("\n\n");
      text.append("=== задача ===\n").append(task).append("\n\n");
      text.append("=== кто говорит ===\n").append(who.getName().getString()).append('\n');

      for(Meter meter : who.meters().all()) {
         text.append(String.format("%s %.1f из %.0f%n", meter.name(), meter.value(), meter.max()));
      }

      text.append("\n=== чем может кончиться ===\n");
      if (!wait) {
         text.append("(ответа не ждём — просто сказать)\n");
      } else {
         for(String answer : answers) {
            text.append("- ").append(answer).append('\n');
         }

         if (gift) {
            text.append("- ").append("дал вещь").append("   (не ответил словами, а дал вещь в руки или бросил под ноги)\n");
         }

         text.append("- ").append("молчит").append("   (не ответил вовремя)\n");
      }

      long now = who.getWorld().getTime();
      List<Diary.Entry> recent = who.diary().all(now);
      text.append("\n=== недавнее из журнала ===\n");
      if (recent.isEmpty()) {
         text.append("(пусто)\n");
      }

      for(int i = 0; i < recent.size() && i < 10; ++i) {
         Diary.Entry entry = (Diary.Entry)recent.get(i);
         String обстановка = String.join("; ", Stream.of(entry.place(), entry.daytime()).filter((s) -> !s.isEmpty()).toList());
         text.append(String.format("%d мин назад%s: %s%s %s%s%s%n", (now - entry.when()) / 1200L, обстановка.isEmpty() ? "" : " (" + обстановка + ")", entry.what(), entry.whom().isEmpty() ? "" : " (" + entry.whom() + ")", entry.detail(), entry.count() > 1 ? " ×" + entry.count() : "", entry.why().isEmpty() ? "" : " — " + entry.why()));
      }

      try {
         Path folder = FabricLoader.getInstance().getGameDir().resolve("mcfriend").resolve("разговор");
         Files.createDirectories(folder);
         String file = name.replaceAll("[\\\\/:*?\"<>|]", "_").trim() + ".txt";
         Files.writeString(folder.resolve(file), text.toString(), StandardCharsets.UTF_8);
      } catch (RuntimeException | IOException fault) {
         McFriend.LOGGER.warn("Разговор {}: промт не записался — {}", id, ((Exception)fault).toString());
      }

   }

   public static final class Line {
      final long id;
      final UUID player;
      final UUID asked;
      final List<String> answers;
      final boolean wantsGift;
      ItemStack given;
      PlayerEntity giver;
      long until;
      String answer;
      Consumer<String> then;

      private Line(long id, UUID player, UUID asked, List<String> answers, boolean wantsGift, long until) {
         this.given = ItemStack.EMPTY;
         this.id = id;
         this.player = player;
         this.asked = asked;
         this.answers = answers;
         this.wantsGift = wantsGift;
         this.until = until;
      }

      public String answer() {
         return this.answer;
      }

      public ItemStack given() {
         return this.given;
      }

      public PlayerEntity giver() {
         return this.giver;
      }
   }

   static record Reply(boolean taken, String text) {
   }
}
