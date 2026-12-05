package net.donila.friend.debug;

import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.poi.PointOfInterestTypes;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Comparator;
import java.util.Objects;
import java.util.stream.Stream;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

public final class VillagerInBed {
   private static final double БОРЯ_БЛИЖЕ = (double)64.0F;
   private static final double ПРИЦЕЛ = (double)6.0F;

   private VillagerInBed() {
   }

   public static void register() {
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(dispatcher, registry, environment) -> dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal("житель").requires((кто) -> кто.hasPermissionLevel(2))).executes((c) -> положить((ServerCommandSource)c.getSource()))));
   }

   private static int положить(ServerCommandSource откуда) throws CommandSyntaxException {
      ServerPlayerEntity ты = откуда.getPlayerOrThrow();
      ServerWorld мир = ты.getServerWorld();
      BlockPos кровать = подПрицелом(мир, ты);
      boolean смотришь = кровать != null;
      if (кровать == null) {
         Stream var10000 = мир.getEntitiesByClass(BoryaEntity.class, ты.getBoundingBox().expand((double)64.0F), LivingEntity::isAlive).stream();
         Objects.requireNonNull(ты);
         BoryaEntity боря = (BoryaEntity)var10000.min(Comparator.comparingDouble(ты::squaredDistanceTo)).orElse((Object)null);
         if (боря == null) {
            откуда.sendError(Text.literal("Бори рядом нет (или посмотри на кровать)"));
            return 0;
         }

         кровать = боря.кровать().где();
         if (кровать == null) {
            откуда.sendError(Text.literal("У Бори нет своей кровати — назначь колесом «Это твоя кровать» или посмотри на кровать"));
            return 0;
         }
      }

      BlockState s = мир.getBlockState(кровать);
      if (s.getBlock() instanceof BedBlock && !(Boolean)s.get(BedBlock.OCCUPIED)) {
         VillagerEntity житель = (VillagerEntity)EntityType.field_6077.create(мир);
         if (житель == null) {
            return 0;
         } else {
            житель.refreshPositionAndAngles((double)кровать.getX() + (double)0.5F, (double)кровать.getY(), (double)кровать.getZ() + (double)0.5F, 0.0F, 0.0F);
            мир.spawnEntity(житель);
            мир.getPointOfInterestStorage().getPosition((тип) -> тип.matchesKey(PointOfInterestTypes.field_39291), (тип, где) -> где.equals(кровать), кровать, 1);
            житель.getBrain().remember(MemoryModuleType.field_18438, GlobalPos.create(мир.getRegistryKey(), кровать));
            житель.sleep(кровать);
            McFriend.LOGGER.info("Боря: /житель — житель лёг в {} {}", смотришь ? "кровать под прицелом" : "кровать Бори", кровать.toShortString());
            откуда.sendFeedback(() -> Text.literal(смотришь ? "Житель лёг в эту кровать." : "Житель лёг в кровать Бори. Ночью Боря придёт и прогонит его."), false);
            return 1;
         }
      } else {
         откуда.sendError(Text.literal(смотришь ? "Эта кровать занята" : "Кровать Бори занята или её нет"));
         return 0;
      }
   }

   private static BlockPos подПрицелом(ServerWorld мир, ServerPlayerEntity ты) {
      HitResult var3 = ты.raycast((double)6.0F, 1.0F, false);
      if (var3 instanceof BlockHitResult попал) {
         if (попал.getType() == Type.field_1332) {
            BlockPos где = попал.getBlockPos();
            BlockState s = мир.getBlockState(где);
            if (!(s.getBlock() instanceof BedBlock)) {
               return null;
            }

            return s.get(BedBlock.PART) == BedPart.field_12560 ? где : где.method_10093((Direction)s.get(BedBlock.FACING));
         }
      }

      return null;
   }
}
