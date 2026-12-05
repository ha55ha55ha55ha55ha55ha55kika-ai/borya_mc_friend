package net.donila.friend.item;

import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.debug.Slice;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Route;
import net.donila.friend.move.Router;
import net.donila.friend.move.Terrain;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;

public class ModItems {
   public static final Item WAND;
   private static final RegistryKey<ItemGroup> TOOLS;
   public static final Item MARKER;
   public static final Item GAUGE;
   public static final Item CHISEL;
   public static final Item FRAME;
   public static final Item STAMP;
   public static final Item CALL;
   public static final Item EXIT;
   public static final Item RECORDER;

   public static void register() {
      ItemGroupEvents.modifyEntriesEvent(TOOLS).register((ItemGroupEvents.ModifyEntries)(entries) -> {
         entries.add(WAND);
         entries.add(MARKER);
         entries.add(GAUGE);
         entries.add(CHISEL);
         entries.add(CALL);
         entries.add(EXIT);
         entries.add(RECORDER);
         entries.add(STAMP);
         entries.add(FRAME);
      });
   }

   static {
      WAND = (Item)Registry.register(Registries.ITEM, McFriend.id("wand"), new Wand((new Item.Settings()).maxCount(1)));
      TOOLS = RegistryKey.of(RegistryKeys.ITEM_GROUP, Identifier.ofVanilla("tools_and_utilities"));
      MARKER = (Item)Registry.register(Registries.ITEM, McFriend.id("marker"), new Marker((new Item.Settings()).maxCount(1)));
      GAUGE = (Item)Registry.register(Registries.ITEM, McFriend.id("gauge"), new Gauge((new Item.Settings()).maxCount(1)));
      CHISEL = (Item)Registry.register(Registries.ITEM, McFriend.id("chisel"), new Chisel((new Item.Settings()).maxCount(1)));
      FRAME = (Item)Registry.register(Registries.ITEM, McFriend.id("frame"), new Frame((new Item.Settings()).maxCount(1)));
      STAMP = (Item)Registry.register(Registries.ITEM, McFriend.id("stamp"), new Stamp((new Item.Settings()).maxCount(1)));
      CALL = (Item)Registry.register(Registries.ITEM, McFriend.id("call"), new Call((new Item.Settings()).maxCount(1)));
      EXIT = (Item)Registry.register(Registries.ITEM, McFriend.id("exit"), new Exit((new Item.Settings()).maxCount(1)));
      RECORDER = (Item)Registry.register(Registries.ITEM, McFriend.id("recorder"), new Recorder((new Item.Settings()).maxCount(1)));
   }

   public static class Wand extends Item {
      private static final double SEARCH = (double)256.0F;
      private static final int LOG_MOVES = 80;
      private static final Map<UUID, BlockPos> STARTS = new HashMap();
      private static final Map<UUID, Plan> PLANS = new HashMap();
      private static float millis;
      private static int cells;

      public static BlockPos[] lastPair(PlayerEntity player) {
         Plan plan = (Plan)PLANS.get(player.getUuid());
         return plan == null ? null : new BlockPos[]{plan.from(), plan.to()};
      }

      public static void watchTools(MinecraftServer server) {
         for(ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            Plan plan = (Plan)PLANS.get(player.getUuid());
            if (plan != null) {
               ItemStack now = player.getOffHandStack();
               double mining = player.getAttributeValue(EntityAttributes.field_51581);
               if (now.getItem() != plan.tool() || !(Math.abs(mining - plan.mining()) < 1.0E-6)) {
                  replan(player, plan.from(), plan.to());
               }
            }
         }

      }

      private static void replan(ServerPlayerEntity player, BlockPos from, BlockPos to) {
         long began = System.nanoTime();
         Found found = plan((PlayerEntity)player, (BlockPos)from, to);
         double ms = (double)(System.nanoTime() - began) / (double)1000000.0F;
         Route route = found.route();
         remember(player, from, to);
         draw(player, from, to, route);
         ItemStack tool = player.getOffHandStack();
         player.sendMessage(Text.literal(String.format("[%s · %s] %d ходов, цена %.0f тиков", tool.isEmpty() ? "рукой" : tool.getName().getString(), found.run() ? "бегом" : "шагом", route.size(), route.cost())), true);
         McFriend.LOGGER.info("Указка: переложила маршрут под «{}» {} — {} ходов, цена {}, {} мс", new Object[]{tool.isEmpty() ? "рукой" : tool.getName().getString(), found.run() ? "БЕГОМ" : "ШАГОМ", route.size(), String.format("%.1f", route.cost()), String.format("%.1f", ms)});
      }

      private static void remember(PlayerEntity player, BlockPos from, BlockPos to) {
         PLANS.put(player.getUuid(), new Plan(from, to, player.getOffHandStack().getItem(), player.getAttributeValue(EntityAttributes.field_51581)));
      }

      public Wand(Item.Settings properties) {
         super(properties);
      }

      public ActionResult useOnBlock(ItemUsageContext context) {
         World level = context.getWorld();
         if (level.isClient) {
            return ActionResult.field_5812;
         } else {
            PlayerEntity player = context.getPlayer();
            BlockPos spot = Terrain.footing(level, context.getBlockPos().method_10093(context.getSide()), 1.8);
            return player != null && player.isSneaking() ? this.plan(context, player, spot) : this.send(context, player, spot);
         }
      }

      public TypedActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
         ItemStack held = player.getStackInHand(hand);
         if (level.isClient) {
            return TypedActionResult.success(held);
         } else if (!player.isSneaking()) {
            return TypedActionResult.pass(held);
         } else {
            List<WalkerEntity> walkers = level.getNonSpectatingEntities(WalkerEntity.class, player.getBoundingBox().expand((double)256.0F));
            if (walkers.isEmpty()) {
               player.sendMessage(Text.literal("[ходок] Ходока рядом нет"), true);
               return TypedActionResult.fail(held);
            } else {
               Objects.requireNonNull(player);
               walkers.sort(Comparator.comparingDouble(player::squaredDistanceTo));
               WalkerEntity.Mode became = ((WalkerEntity)walkers.get(0)).flipMode();
               player.sendMessage(Text.literal("[ходок] Поиск: " + became.label()), true);
               return TypedActionResult.success(held);
            }
         }
      }

      private ActionResult plan(ItemUsageContext context, PlayerEntity player, BlockPos spot) {
         BlockPos start = (BlockPos)STARTS.remove(player.getUuid());
         if (start == null) {
            STARTS.put(player.getUuid(), spot);
            say(context, "Начало: " + spot.toShortString() + ". Ткни с шифтом ещё раз — конец");
            clear(player);
            return ActionResult.field_21466;
         } else {
            long began = System.nanoTime();
            Found found = plan(player, start, spot);
            double ms = (double)(System.nanoTime() - began) / (double)1000000.0F;
            Route route = found.route();
            describe(context.getWorld(), start, spot, route, found.body(), ms);
            remember(player, start, spot);
            draw(player, start, spot, route);
            say(context, route.reached() ? String.format("Маршрут %s: %d ходов, цена %.1f", found.run() ? "бегом" : "шагом", route.size(), route.cost()) : "До конца дороги нет. Дотянулся на " + route.size() + " ходов");
            return ActionResult.field_21466;
         }
      }

      private static void describe(World level, BlockPos start, BlockPos goal, Route route, Moves.Body body, double ms) {
         McFriend.LOGGER.info("=== МАРШРУТ {} -> {} ===", start.toShortString(), goal.toShortString());
         Moves.Digging digs = body.digging();
         McFriend.LOGGER.info("тело: шаг блока {} тиков, переступает {}, рост {}, прыжок={}, копает {}", new Object[]{String.format("%.2f", body.walkCost()), String.format("%.2f", body.stepHeight()), String.format("%.2f", body.height()), body.canJump(), !digs.allowed() ? "НЕТ" : (digs.tool().isEmpty() ? "РУКОЙ" : digs.tool().getName().getString())});
         if (route.isEmpty()) {
            McFriend.LOGGER.info("ходов нет вообще. {} | просмотрено {} | за {} мс", new Object[]{route.why(), route.visited(), String.format("%.1f", ms)});
         } else {
            int shown = Math.min(route.size(), 80);

            for(int i = 0; i < shown; ++i) {
               Move move = (Move)route.moves().get(i);
               McFriend.LOGGER.info("{}. {} -> {}  {}  {} тиков", new Object[]{i + 1, move.from().toShortString(), move.to().toShortString(), name(move.kind()), String.format("%.2f", move.cost())});
               if (move.kind() == Move.Kind.JUMP) {
                  McFriend.LOGGER.info(Slice.overJump(level, move.from(), move.to(), body));
               }
            }

            if (route.size() > shown) {
               McFriend.LOGGER.info("... и ещё {} ходов", route.size() - shown);
            }

            McFriend.LOGGER.info("итого: {} ходов, цена {} тиков, посчитал за {} мс", new Object[]{route.size(), String.format("%.1f", route.cost()), String.format("%.1f", ms)});
            McFriend.LOGGER.info("ПОЧЕМУ ЗАКОНЧИЛ: {} | просмотрено клеток {} | за радиусом {}", new Object[]{route.why(), route.visited(), route.clipped()});
         }
      }

      private static String name(Move.Kind kind) {
         String var10000;
         switch (kind) {
            case WALK -> var10000 = "шаг     ";
            case DIAGONAL -> var10000 = "наискось";
            case ASCEND -> var10000 = "подъём  ";
            case DESCEND -> var10000 = "спуск   ";
            case JUMP -> var10000 = "ПРЫЖОК  ";
            case DROP -> var10000 = "СХОД    ";
            case DIG -> var10000 = "ПРОКОПАТЬ";
            case DOOR -> var10000 = "ДВЕРЬ";
            case LADDER -> var10000 = "ЛЕСТНИЦА";
            case SWIM -> var10000 = "ЛИФТ    ";
            case BRIDGE -> var10000 = "МОСТ    ";
            case PILLAR -> var10000 = "СТОЛБ   ";
            case STEP_OUT -> var10000 = "ИЗ ВОДЫ ";
            case DRY_SHAFT -> var10000 = "СУХАЯ ШАХТА";
            default -> throw new MatchException((String)null, (Throwable)null);
         }

         return var10000;
      }

      private static void draw(PlayerEntity player, BlockPos start, BlockPos goal, Route route) {
         if (player instanceof ServerPlayerEntity server) {
            List<BlockPos> steps = route.isEmpty() ? List.of(start) : route.positions();
            List<Integer> kinds = new ArrayList(route.size());

            for(Move move : route.moves()) {
               kinds.add(move.kind().ordinal());
            }

            ServerPlayNetworking.send(server, new RouteReport(player.getId(), steps, kinds, -1, goal, 1, millis, cells));
         }
      }

      private static void clear(PlayerEntity player) {
         if (player instanceof ServerPlayerEntity server) {
            ServerPlayNetworking.send(server, new RouteReport(player.getId(), List.of(), List.of(), -1, (BlockPos)null, 1));
         }

      }

      private static Found plan(PlayerEntity player, BlockPos from, BlockPos to) {
         double far = Math.sqrt(from.getSquaredDistance(to));
         boolean run = WalkerEntity.runsFrom(far);
         Moves.Body body = bodyOf(player, run);
         long began = System.nanoTime();
         Route route = Router.find(player.getWorld(), from, to, body);
         if (!run && !WalkerEntity.walkFits(route, far, body)) {
            Moves.Body faster = bodyOf(player, true);
            Route again = Router.find(player.getWorld(), from, to, faster);
            millis = (float)((double)(System.nanoTime() - began) / (double)1000000.0F);
            cells = again.visited();
            return new Found(again, faster, true);
         } else {
            millis = (float)((double)(System.nanoTime() - began) / (double)1000000.0F);
            cells = route.visited();
            return new Found(route, body, run);
         }
      }

      public static Moves.Body bodyFor(PlayerEntity player, boolean run) {
         return bodyOf(player, run);
      }

      private static Moves.Body bodyOf(PlayerEntity player, boolean run) {
         List<WalkerEntity> walkers = player.getWorld().getNonSpectatingEntities(WalkerEntity.class, player.getBoundingBox().expand((double)256.0F));
         Moves.Digging digs = new Moves.Digging(true, player.getOffHandStack(), Breaking.mining(player), Breaking.haste(player));
         return (walkers.isEmpty() ? WalkerEntity.defaultBody(run) : ((WalkerEntity)walkers.get(0)).body(run)).jumping().honestly().digging(digs);
      }

      private ActionResult send(ItemUsageContext context, PlayerEntity player, BlockPos destination) {
         Box around = player != null ? player.getBoundingBox().expand((double)256.0F) : (new Box(context.getBlockPos())).expand((double)256.0F);
         List<WalkerEntity> walkers = context.getWorld().getNonSpectatingEntities(WalkerEntity.class, around);
         if (walkers.isEmpty()) {
            say(context, "Ходока рядом нет");
            return ActionResult.field_5814;
         } else {
            walkers.sort(Comparator.comparingDouble((walkerx) -> walkerx.squaredDistanceTo((double)destination.getX(), (double)destination.getY(), (double)destination.getZ())));
            WalkerEntity walker = (WalkerEntity)walkers.get(0);
            walker.sendTo(destination, context.getPlayer());
            say(context, "Думаю, как дойти до " + destination.toShortString());
            return ActionResult.field_21466;
         }
      }

      private static void say(ItemUsageContext context, String text) {
         if (context.getPlayer() != null) {
            context.getPlayer().sendMessage(Text.literal("[ходок] " + text), true);
         }

      }

      private static record Plan(BlockPos from, BlockPos to, Item tool, double mining) {
      }

      private static record Found(Route route, Moves.Body body, boolean run) {
      }
   }
}
