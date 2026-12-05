package net.donila.friend.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.debug.JumpTest;
import net.donila.friend.debug.SpeedTest;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Terrain;

public class Gauge extends Item {
   private static final Map<UUID, BlockPos> STARTS = new HashMap();
   private static final Map<UUID, BlockPos> FINISHES = new HashMap();

   public Gauge(Item.Settings properties) {
      super(properties);
   }

   public ActionResult useOnBlock(ItemUsageContext context) {
      if (context.getWorld().isClient) {
         return ActionResult.field_5812;
      } else {
         PlayerEntity var3 = context.getPlayer();
         if (var3 instanceof ServerPlayerEntity) {
            ServerPlayerEntity player = (ServerPlayerEntity)var3;
            BlockPos var4 = Terrain.footing(context.getWorld(), context.getBlockPos().method_10093(context.getSide()), 1.8);
            return player.isSneaking() ? this.begin(player) : this.mark(player, var4);
         } else {
            return ActionResult.field_5811;
         }
      }
   }

   private ActionResult mark(PlayerEntity player, BlockPos spot) {
      UUID id = player.getUuid();
      if (STARTS.get(id) == null) {
         STARTS.put(id, spot);
         FINISHES.remove(id);
         say(player, "Старт: " + spot.toShortString() + ". Теперь ткни в конец");
         return ActionResult.field_21466;
      } else if (FINISHES.get(id) == null) {
         FINISHES.put(id, spot);
         double length = Math.sqrt(((BlockPos)STARTS.get(id)).getSquaredDistance(spot));
         String var10001 = spot.toShortString();
         say(player, "Финиш: " + var10001 + ", длина " + String.format("%.0f", length) + " бл. Шифт — поехали");
         return ActionResult.field_21466;
      } else {
         STARTS.put(id, spot);
         FINISHES.remove(id);
         say(player, "Начинаю заново. Старт: " + spot.toShortString());
         return ActionResult.field_21466;
      }
   }

   private ActionResult begin(ServerPlayerEntity player) {
      if (SpeedTest.running()) {
         SpeedTest.stop();
         say(player, "Прежний замер оборван");
         return ActionResult.field_21466;
      } else {
         BlockPos start = (BlockPos)STARTS.get(player.getUuid());
         BlockPos finish = (BlockPos)FINISHES.get(player.getUuid());
         if (start != null && finish != null) {
            SpeedTest.start(player, start, finish);
            return ActionResult.field_21466;
         } else {
            say(player, "Нужны обе точки: ткни в начало, потом в конец");
            return ActionResult.field_5814;
         }
      }
   }

   public TypedActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
      ItemStack held = player.getStackInHand(hand);
      if (!level.isClient && player instanceof ServerPlayerEntity server) {
         if (player.isSneaking()) {
            WalkerEntity.tracing = !WalkerEntity.tracing;
            say(player, WalkerEntity.tracing ? "След включён — теперь каждый тик пишется в лог" : "След выключен");
            return TypedActionResult.consume(held);
         } else if (JumpTest.running()) {
            JumpTest.stop();
            say(player, "Прежний замер прыжка оборван");
            return TypedActionResult.consume(held);
         } else {
            BlockPos start = (BlockPos)STARTS.get(player.getUuid());
            BlockPos line = (BlockPos)FINISHES.get(player.getUuid());
            if (start != null && line != null) {
               JumpTest.start(server, start, line);
               return TypedActionResult.consume(held);
            } else {
               say(player, "Нужны обе точки: начало разбега и черта, с которой прыгать");
               return TypedActionResult.fail(held);
            }
         }
      } else {
         return TypedActionResult.success(held);
      }
   }

   private static void say(PlayerEntity player, String text) {
      player.sendMessage(Text.literal("[мерка] " + text), true);
   }
}
