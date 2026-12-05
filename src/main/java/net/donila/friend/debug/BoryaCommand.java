package net.donila.friend.debug;

import net.minecraft.command.argument.RegistryEntryReferenceArgumentType;
import net.minecraft.command.suggestion.SuggestionProviders;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.UnbreakableComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.command.SummonCommand;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.task.Burrow;
import net.donila.friend.task.Spots;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

public final class BoryaCommand {
   private static final int ДАЛЬ_НЕ_БОЛЬШЕ = 64;
   private static final int ПО_ВЫСОТЕ = 12;
   private static final float РАЗБРОС_ГРАДУСОВ = 30.0F;
   private static final int РАЗБРОС_БЛОКОВ = 3;
   private static final int ЖРЕБИЕВ = 24;
   private static final double НЕ_ВПЛОТНУЮ = (double)1.5F;
   private static final boolean ДЛЯ_РЕБЯТ = BoryaCommand.class.getClassLoader().getResource("mcfriend-dlya-rebyat.txt") != null;

   private BoryaCommand() {
   }

   public static void register() {
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(dispatcher, registry, environment) -> dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal("боря").requires((кто) -> ДЛЯ_РЕБЯТ || кто.hasPermissionLevel(2))).then(CommandManager.literal("очнись").executes((c) -> очнись((ServerCommandSource)c.getSource())))).then(((LiteralArgumentBuilder)CommandManager.literal("моб").requires((кто) -> кто.hasPermissionLevel(2))).then(((RequiredArgumentBuilder)((RequiredArgumentBuilder)места(CommandManager.argument("кто", RegistryEntryReferenceArgumentType.registryEntry(registry, RegistryKeys.field_41266)).suggests(SuggestionProviders.SUMMONABLE_ENTITIES), false)).then(слово("дома", false, BoryaCommand.Где.ДОМА))).then(места(CommandManager.argument("блоков", IntegerArgumentType.integer(1, 64)), true))))));
   }

   private static <T extends ArgumentBuilder<ServerCommandSource, T>> T места(T узел, boolean сЧислом) {
      return (T)узел.executes((c) -> моб(c, сЧислом, BoryaCommand.Где.ПЕРЕД, false)).then(CommandManager.literal("шлем").executes((c) -> моб(c, сЧислом, BoryaCommand.Где.ПЕРЕД, true))).then(слово("сзади", сЧислом, BoryaCommand.Где.СЗАДИ)).then(CommandManager.literal("от").then(слово("тебя", сЧислом, BoryaCommand.Где.ОТ_ТЕБЯ))).then(CommandManager.literal("за").then(слово("тобой", сЧислом, BoryaCommand.Где.ЗА_ТОБОЙ))).then(CommandManager.literal("у").then(слово("тебя", сЧислом, BoryaCommand.Где.У_ТЕБЯ)));
   }

   private static LiteralArgumentBuilder<ServerCommandSource> слово(String слово, boolean сЧислом, Где где) {
      return (LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal(слово).executes((c) -> моб(c, сЧислом, где, false))).then(CommandManager.literal("шлем").executes((c) -> моб(c, сЧислом, где, true)));
   }

   private static int очнись(ServerCommandSource откуда) {
      int сколько = 0;

      for(ServerWorld мир : откуда.getServer().getWorlds()) {
         for(BoryaEntity боря : мир.getEntitiesByType(ModEntities.BORYA, BoryaEntity::погиб)) {
            боря.очнуться();
            ++сколько;
         }
      }

      откуда.sendFeedback(() -> Text.literal(сколько == 0 ? "Боря и так в сознании" : "Боря очнулся"), false);
      return сколько;
   }

   private static int моб(CommandContext<ServerCommandSource> c, boolean сЧислом, Где где, boolean шлем) throws CommandSyntaxException {
      ServerCommandSource откуда = (ServerCommandSource)c.getSource();
      RegistryEntry.Reference<EntityType<?>> кто = RegistryEntryReferenceArgumentType.getSummonableEntityType(c, "кто");
      int блоков = сЧислом ? IntegerArgumentType.getInteger(c, "блоков") : где.даль;
      ServerWorld мир = откуда.getWorld();
      Vec3d я = откуда.getPosition();
      BoryaEntity боря = null;

      for(BoryaEntity любой : мир.getEntitiesByType(ModEntities.BORYA, (всякий) -> true)) {
         if (боря == null || любой.squaredDistanceTo(я) < боря.squaredDistanceTo(я)) {
            боря = любой;
         }
      }

      if (боря == null) {
         откуда.sendError(Text.literal("Бори в этом мире нет"));
         return 0;
      } else if (где == BoryaCommand.Где.ДОМА && боря.дом().дом() == null) {
         откуда.sendError(Text.literal("У Бори нет дома"));
         return 0;
      } else {
         double рост = (double)((EntityType)кто.comp_349()).getDimensions().comp_2186();
         Random жребий = мир.getRandom();
         BlockPos ноги = где == BoryaCommand.Где.ДОМА ? вДоме(мир, боря, рост, жребий) : снаружи(откуда, боря, где, блоков, рост, жребий);
         if (ноги == null) {
            откуда.sendError(Text.literal(где == BoryaCommand.Где.ДОМА ? "В доме Бори негде встать" : "Там негде встать: поверни Борю или поставь ближе"));
            return 0;
         } else {
            Entity моб = SummonCommand.summon(откуда, кто, Vec3d.ofBottomCenter(ноги), new NbtCompound(), true);
            boolean вШлеме = шлем && моб instanceof MobEntity;
            if (вШлеме) {
               ItemStack каска = new ItemStack(Items.field_8267);
               каска.set(DataComponentTypes.field_49630, new UnbreakableComponent(false));
               ((MobEntity)моб).equipStack(EquipmentSlot.field_6169, каска);
               ((MobEntity)моб).setEquipmentDropChance(EquipmentSlot.field_6169, 0.0F);
            }

            Vec3d от = где.отТебя() ? я : боря.getPos();
            long вышло = Math.round(Math.hypot(моб.getX() - от.x, моб.getZ() - от.z));
            String сказать = (где == BoryaCommand.Где.ДОМА ? ", " : ", " + вышло + " бл. ") + где.словами + (вШлеме ? ", в шлеме" : "");
            откуда.sendFeedback(() -> Text.literal("Поставил: ").append(моб.getDisplayName()).append(сказать), false);
            return 1;
         }
      }
   }

   private static BlockPos снаружи(ServerCommandSource откуда, BoryaEntity боря, Где где, int блоков, double рост, Random жребий) {
      ServerWorld мир = откуда.getWorld();
      Vec3d я = откуда.getPosition();
      Vec3d середина = где.отТебя() ? я : боря.getPos();
      float var10000;
      switch (где.ordinal()) {
         case 1 -> var10000 = боря.bodyYaw + 180.0F;
         case 2 -> var10000 = Math.hypot(боря.getX() - я.x, боря.getZ() - я.z) < (double)0.5F ? боря.bodyYaw : (float)Math.toDegrees(Math.atan2(-(боря.getX() - я.x), боря.getZ() - я.z));
         case 3 -> var10000 = откуда.getRotation().y + 180.0F;
         case 4 -> var10000 = жребий.nextFloat() * 360.0F;
         default -> var10000 = боря.bodyYaw;
      }

      float курс = var10000;
      int разброс = Math.min(3, блоков / 3);

      for(int раз = 0; раз < 24; ++раз) {
         float угол = где == BoryaCommand.Где.У_ТЕБЯ ? жребий.nextFloat() * 360.0F : курс + (жребий.nextFloat() * 2.0F - 1.0F) * 30.0F;
         int даль = Math.max(1, блоков + жребий.nextInt(2 * разброс + 1) - разброс);
         BlockPos ноги = встать(мир, середина, угол, даль, рост);
         if (ноги != null && неВплотную(ноги, боря, я)) {
            return ноги;
         }
      }

      for(int даль = блоков - 1; даль >= Math.max(1, (блоков + 1) / 2); --даль) {
         BlockPos ноги = встать(мир, середина, курс, даль, рост);
         if (ноги != null && неВплотную(ноги, боря, я)) {
            return ноги;
         }
      }

      return null;
   }

   private static BlockPos встать(ServerWorld мир, Vec3d середина, float курс, int даль, double рост) {
      float угол = курс * ((float)Math.PI / 180F);
      return Spots.ground(мир, MathHelper.floor(середина.x - (double)(MathHelper.sin(угол) * (float)даль)), MathHelper.floor(середина.z + (double)(MathHelper.cos(угол) * (float)даль)), MathHelper.floor(середина.y), 12, 12, рост);
   }

   private static boolean неВплотную(BlockPos ноги, BoryaEntity боря, Vec3d я) {
      Vec3d тут = Vec3d.ofBottomCenter(ноги);
      return Math.hypot(тут.x - боря.getX(), тут.z - боря.getZ()) >= (double)1.5F && Math.hypot(тут.x - я.x, тут.z - я.z) >= (double)1.5F;
   }

   private static BlockPos вДоме(ServerWorld мир, BoryaEntity боря, double рост, Random жребий) {
      List<BlockPos> места = new ArrayList(Burrow.местаДома(боря, мир, Double.MAX_VALUE));
      места.removeIf((p) -> Math.hypot((double)p.getX() + (double)0.5F - боря.getX(), (double)p.getZ() + (double)0.5F - боря.getZ()) < (double)1.5F || Spots.ground(мир, p.getX(), p.getZ(), p.getY(), 0, 0, рост) == null);
      return места.isEmpty() ? null : (BlockPos)места.get(жребий.nextInt(места.size()));
   }

   private static enum Где {
      ПЕРЕД("перед Борей", 20),
      СЗАДИ("за спиной у Бори", 20),
      ОТ_ТЕБЯ("за Борей, с дальней от тебя стороны", 10),
      ЗА_ТОБОЙ("у тебя за спиной", 10),
      У_ТЕБЯ("рядом с тобой", 3),
      ДОМА("в доме Бори", 0);

      final String словами;
      final int даль;

      private Где(String словами, int даль) {
         this.словами = словами;
         this.даль = даль;
      }

      boolean отТебя() {
         return this == ЗА_ТОБОЙ || this == У_ТЕБЯ;
      }

      // $FF: synthetic method
      private static Где[] $values() {
         return new Где[]{ПЕРЕД, СЗАДИ, ОТ_ТЕБЯ, ЗА_ТОБОЙ, У_ТЕБЯ, ДОМА};
      }
   }
}
