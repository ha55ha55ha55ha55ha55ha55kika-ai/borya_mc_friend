package net.donila.friend.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.debug.BoxReport;
import net.donila.friend.debug.Cut;
import net.donila.friend.move.Moves;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public class Frame extends Item {
   private static final Map<UUID, BlockPos[]> BOXES = new HashMap();

   public Frame(Item.Settings properties) {
      super(properties);
   }

   public ActionResult useOnBlock(ItemUsageContext context) {
      PlayerEntity player = context.getPlayer();
      if (!context.getWorld().isClient && player instanceof ServerPlayerEntity server) {
         if (player.isSneaking()) {
            BOXES.remove(player.getUuid());
            show(server);
            say(server, "выделение сброшено");
            return ActionResult.field_21466;
         } else {
            BlockPos[] box = (BlockPos[])BOXES.computeIfAbsent(player.getUuid(), (key) -> new BlockPos[2]);
            BlockPos at = context.getBlockPos();
            if (box[0] != null && box[1] == null) {
               box[1] = at;
               say(server, String.format("угол B: %s · коробка %s", at.toShortString(), size(box[0], box[1])));
            } else {
               box[0] = at;
               box[1] = null;
               say(server, "угол A: " + at.toShortString());
            }

            show(server);
            return ActionResult.field_21466;
         }
      } else {
         return ActionResult.field_5812;
      }
   }

   public TypedActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
      ItemStack held = player.getStackInHand(hand);
      if (!level.isClient && player instanceof ServerPlayerEntity server) {
         this.save(server);
         return TypedActionResult.consume(held);
      } else {
         return TypedActionResult.success(held);
      }
   }

   private void save(ServerPlayerEntity player) {
      BlockPos[] box = (BlockPos[])BOXES.get(player.getUuid());
      if (box != null && box[0] != null && box[1] != null) {
         BlockPos[] pair = ModItems.Wand.lastPair(player);
         if (pair == null) {
            say(player, "сперва проложи маршрут Указкой: шифт-тычок начало, шифт-тычок конец");
         } else {
            long cells = Cut.cells(box[0], box[1]);
            if (cells > 2000000L) {
               say(player, String.format("коробка великовата: %d клеток, больше %d нельзя", cells, 2000000L));
            } else if (inside(box, pair[0]) && inside(box, pair[1])) {
               Moves.Body body = ModItems.Wand.bodyFor(player, true);
               String tool = player.getOffHandStack().isEmpty() ? "" : Registries.ITEM.getId(player.getOffHandStack().getItem()).toString();
               LocalDateTime var10000 = LocalDateTime.now();
               String name = "срез-" + var10000.format(DateTimeFormatter.ofPattern("MM-dd-HH-mm-ss"));

               try {
                  Cut.Done done = Cut.write(player.getWorld(), box[0], box[1], pair[0], pair[1], body, tool, name);
                  say(player, String.format("записано: %s · %d блоков из %d клеток", done.name(), done.blocks(), done.cells()));
                  McFriend.LOGGER.info("Рамка: записан срез {} — {} блоков, коробка {} клеток, начало {}, цель {}", new Object[]{done.name(), done.blocks(), done.cells(), pair[0].toShortString(), pair[1].toShortString()});
               } catch (IOException problem) {
                  say(player, "не записалось: " + problem.getMessage());
                  McFriend.LOGGER.warn("Рамка: не записалось", problem);
               }

            } else {
               say(player, "начало или цель вне рамки — расширь её");
            }
         }
      } else {
         say(player, "сперва обведи область: два тычка по блокам");
      }
   }

   private static boolean inside(BlockPos[] box, BlockPos at) {
      return at.getX() >= Math.min(box[0].getX(), box[1].getX()) && at.getX() <= Math.max(box[0].getX(), box[1].getX()) && at.getY() >= Math.min(box[0].getY(), box[1].getY()) && at.getY() <= Math.max(box[0].getY(), box[1].getY()) && at.getZ() >= Math.min(box[0].getZ(), box[1].getZ()) && at.getZ() <= Math.max(box[0].getZ(), box[1].getZ());
   }

   private static String size(BlockPos a, BlockPos b) {
      return String.format("%d×%d×%d = %d клеток", Math.abs(a.getX() - b.getX()) + 1, Math.abs(a.getY() - b.getY()) + 1, Math.abs(a.getZ() - b.getZ()) + 1, Cut.cells(a, b));
   }

   private static void show(ServerPlayerEntity player) {
      BlockPos[] box = (BlockPos[])BOXES.get(player.getUuid());
      BoxReport report = box == null ? BoxReport.none() : new BoxReport(box[0] != null, box[0] == null ? BlockPos.ORIGIN : box[0], box[1] != null, box[1] == null ? BlockPos.ORIGIN : box[1]);
      ServerPlayNetworking.send(player, report);
   }

   private static void say(ServerPlayerEntity player, String text) {
      player.sendMessage(Text.literal("[рамка] " + text), true);
   }
}
