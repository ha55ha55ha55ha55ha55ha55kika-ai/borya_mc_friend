package net.donila.friend.talk;

import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

public final class TalkCommand {
   private static final double NEAR = (double)32.0F;

   private TalkCommand() {
   }

   public static void register() {
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(dispatcher, registry, environment) -> dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal("mcfriend").then(CommandManager.literal("answer").then(CommandManager.argument("line", LongArgumentType.longArg(1L)).then(CommandManager.argument("index", IntegerArgumentType.integer(-1)).executes(TalkCommand::answer))))).then(CommandManager.literal("talk").executes(TalkCommand::test))));
   }

   private static int answer(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
      ServerPlayerEntity player = ((ServerCommandSource)context.getSource()).getPlayerOrThrow();
      Talk.Reply reply = Talk.answer(LongArgumentType.getLong(context, "line"), IntegerArgumentType.getInteger(context, "index"), player);
      player.sendMessage(Text.literal(reply.taken() ? "→ " + reply.text() : "(" + reply.text() + ")").formatted(Formatting.field_1080));
      return reply.taken() ? 1 : 0;
   }

   private static int test(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
      ServerPlayerEntity player = ((ServerCommandSource)context.getSource()).getPlayerOrThrow();
      BoryaEntity who = null;
      double best = (double)1024.0F;

      for(BoryaEntity one : player.getServerWorld().getNonSpectatingEntities(BoryaEntity.class, player.getBoundingBox().expand((double)32.0F))) {
         double distance = one.squaredDistanceTo(player);
         if (distance < best) {
            best = distance;
            who = one;
         }
      }

      if (who == null) {
         player.sendMessage(Text.literal("(Бори рядом нет)").formatted(Formatting.field_1080));
         return 0;
      } else {
         Talk.Line line = Talk.begin(who, player, "проверка", "Проверка разговора. Выбери ответ или промолчи.", List.of("да", "нет", "не знаю"), true, 20, who.switched("говорить через ЛЛМ"), (Object)null);
         line.then = (answer) -> {
            String var10001 = who.getName().getString();
            player.sendMessage(Text.literal("<" + var10001 + "> понял: «" + answer + "»"));
         };
         return 1;
      }
   }
}
