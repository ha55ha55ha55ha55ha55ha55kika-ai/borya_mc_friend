package net.donila.friend.move;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FallingBlock;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction.Type;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.EmptyBlockView;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class Moves {
   public static final double NO_WAY = (double)1000000.0F;
   public static final double MAX_FALL = (double)3.0F;
   public static final int WATER_FALL = 16;
   public static final double JUMP_HEIGHT = (double)1.25F;
   private static final double SHAFT_DOOR = (double)40.0F;
   private static final int SHAFT_DEPTH = 4;
   public static final double PLACE_COST = (double)20.0F;
   public static final double STEP_OUT_COST = (double)3.0F;
   public static volatile boolean ТЕЧЕНИЕ_ВДОЛЬ_ХОДА = true;
   public static volatile double ДОЛЯ_ТЕЧЕНИЯ = 0.3333333333333333;
   public static volatile boolean ВОДА_ЧИНИТЬ = true;
   private static final double SWEEP_SPEED = 0.07;
   private static final double HALF_CELL = (double)0.5F;
   private static final double CLIMB_UP = 8.5034;
   private static final double CLIMB_DOWN = 6.6667;
   private static final double CLIMB_STEP = (double)6.0F;
   private static final int СТОЛБ_ВВЕРХ = 32;
   private static final int СТОЛБ_ВНИЗ = 48;
   private static final int MAX_JUMP = 4;
   private static final double LONGEST_JUMP = 4.8;
   public static final double AIR_WALK = 0.818;
   public static final double AIR_RUN = 1.1385;
   private static final double TAKEOFF_EDGE = 0.7;
   private static final double LAND_EDGE = 0.7;
   private static final int LOOK_DOWN = 3;
   private static final double JUMP_APEX = 1.2521;
   public static final double REACH = 3.2;
   private static final double HEAD_SLACK = (double)0.0F;
   private static final double SHAKY_COST = (double)20.0F;
   private static final double NARROW_LAND = (double)20.0F;
   private static final double NARROW_STEP = (double)8.0F;
   private static final double RISK_LENGTH = (double)3.0F;
   private static final double RISK_DEPTH = (double)5.0F;
   private static final double DEADLY_DEPTH = (double)15.0F;
   private static final double RISK_COST = (double)40.0F;
   private static final double DEADLY_COST = (double)120.0F;
   private static final double FOOTHOLD = 0.1;
   private static final double REACH_SLACK = (double)0.25F;
   private static final double OPEN_COST = (double)6.0F;
   private static final double SWIM_COST = (double)5.0F;
   private static final double WADE_COST = 8.77;
   private static final double CURRENT = 2.23;
   private static final double ACROSS = 2.94;
   private static final double ALONG_ENOUGH = (double)0.5F;
   private static final double FEAR = (double)40.0F;
   public static final double DETOUR = (double)30.0F;
   public static final double ПОД_СЕБЯ_БЫСТРО = (double)30.0F;
   private static volatile double fear = (double)40.0F;
   private static volatile boolean fearOnEntry = true;
   private static volatile double detour = (double)30.0F;
   private static final double SWIM_UP = 8.43;
   private static final double SWIM_DOWN = (double)5.5F;
   private static final double BANK_COST = (double)5.0F;
   private static final double BANK_LIP = 0.2;
   private static final double BANK_TOP = 1.2;
   private static final double ПОД_СТРУЁЙ = (double)10.0F;
   private static final double WILD_TAX = (double)2.0F;
   private static final double MADE_TAX = (double)30.0F;

   private Moves() {
   }

   public static void from(BlockView level, BlockPos at, Body body, List<Move> out) {
      int was = out.size();

      for(Direction side : Type.field_11062) {
         straight(level, at, side, body, out);
      }

      diagonals(level, at, body, out);
      parkour(level, at, body, out);

      for(Direction side : Type.field_11062) {
         climb(level, at, side, body, out);
      }

      ladder(level, at, body, out);
      swim(level, at, body, out);
      laying(level, at, body, out);
      stepOut(level, at, body, out);
      underfoot(level, at, body, out);
      dryShaft(level, at, body, out);
      swept(level, at, out, was);
      подСтруёйБезРаботы(level, at, body, out, was);
      if (body.fearsWater()) {
         dry(level, at, out, was);
      }

   }

   private static void подСтруёйБезРаботы(BlockView level, BlockPos at, Body body, List<Move> out, int was) {
      if (ВОДА_ЧИНИТЬ && out.size() != was && Terrain.wet(level, at) && Terrain.wet(level, at.up()) && Terrain.подСтруёй(level, at, level.getBlockState(at))) {
         List<BlockPos> ломает = new ArrayList();

         for(int i = out.size() - 1; i >= was; --i) {
            Move move = (Move)out.get(i);
            Move.Kind вид = move.kind();
            boolean работа = вид == Move.Kind.DIG || вид == Move.Kind.DRY_SHAFT || placed(move) != null || !move.breaks().isEmpty();
            if (!работа && вид != Move.Kind.JUMP && вид != Move.Kind.DROP) {
               ломает.clear();
               broken(level, move.from(), move.to(), body.height(), body.width(), вид, ломает);
               работа = !ломает.isEmpty();
            }

            if (работа) {
               out.remove(i);
            }
         }

      }
   }

   private static void dryShaft(BlockView level, BlockPos at, Body body, List<Move> out) {
      Digging digs = body.digging();
      if (digs.allowed() && digs.shaft() && wet(level, at)) {
         BlockPos below = at.method_10074();
         if (level.getBlockState(below).isSideSolidFullSquare(level, below, Direction.field_11036)) {
            Set<BlockPos> walls = Set.copyOf(shaftWalls(level, at));
            BlockState dirt = Blocks.field_10566.getDefaultState();
            Set<BlockPos> осушено = Set.of(at.toImmutable(), at.up().toImmutable());
            List<BlockPos> вскопано = new ArrayList(4);
            double cost = (double)walls.size() * (double)20.0F + (double)40.0F;

            for(int depth = 1; depth <= 4; ++depth) {
               BlockPos cell = at.method_10087(depth).toImmutable();
               double dig = price(new Carved(level, Set.copyOf(вскопано), walls, dirt, осушено), cell, digs);
               if (dig >= (double)1000000.0F) {
                  return;
               }

               вскопано.add(cell);
               BlockView dug = new Carved(level, Set.copyOf(вскопано), walls, dirt, осушено);
               if (!Terrain.standable(dug, cell, body.height()) || wet(dug, cell) || lavaBelow(level, cell)) {
                  return;
               }

               cost += dig + (depth > 1 ? body.walkCost() : (double)0.0F);
               if (onward(dug, cell, body)) {
                  out.add((new Move(at, cell, cost, Move.Kind.DRY_SHAFT)).breaking(List.copyOf(вскопано)));
                  return;
               }
            }

         }
      }
   }

   private static boolean lavaBelow(BlockView level, BlockPos cell) {
      for(int down = 1; down <= 2; ++down) {
         for(int dx = -1; dx <= 1; ++dx) {
            for(int dz = -1; dz <= 1; ++dz) {
               if (level.getFluidState(cell.method_10069(dx, -down, dz)).isIn(FluidTags.field_15518)) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   private static boolean onward(BlockView level, BlockPos at, Body body) {
      List<Move> next = new ArrayList();
      from(level, at, body, next);

      for(Move move : next) {
         if (move.to().getY() <= at.getY()) {
            List<BlockPos> cells;
            if (move.kind() != Move.Kind.JUMP && move.kind() != Move.Kind.DROP && move.kind() != Move.Kind.DRY_SHAFT) {
               cells = new ArrayList(3);
               broken(level, move.from(), move.to(), body.height(), body.width(), move.kind(), cells);
            } else {
               cells = move.breaks();
            }

            if (cells.isEmpty() || Terrain.standable(new Carved(level, Set.copyOf(cells)), move.to(), body.height())) {
               return true;
            }
         }
      }

      return false;
   }

   public static List<BlockPos> shaftWalls(BlockView level, BlockPos at) {
      List<BlockPos> walls = new ArrayList(13);

      for(int up = -1; up <= 1; ++up) {
         for(Direction side : Type.field_11062) {
            BlockPos cell = at.up(up).method_10093(side);
            if (!level.getFluidState(cell).isEmpty()) {
               walls.add(cell.toImmutable());
            }
         }
      }

      BlockPos roof = at.up(2);
      if (!level.getFluidState(roof).isEmpty()) {
         walls.add(roof.toImmutable());
      }

      return walls;
   }

   private static void dry(BlockView level, BlockPos at, List<Move> out, int was) {
      if (!wet(level, at)) {
         for(int i = out.size() - 1; i >= was; --i) {
            Move move = (Move)out.get(i);
            if (move.kind() == Move.Kind.SWIM || wet(level, move.to())) {
               if (Terrain.pocket(level, at)) {
                  return;
               }

               out.remove(i);
            }
         }

      }
   }

   private static boolean wet(BlockView level, BlockPos feet) {
      return level.getFluidState(feet).getFluid().matchesType(Fluids.WATER) || level.getFluidState(feet.up()).getFluid().matchesType(Fluids.WATER);
   }

   private static void laying(BlockView level, BlockPos at, Body body, List<Move> out) {
      Laying laying = body.laying();
      if (laying.allowed() && laying.state() != null) {
         if (!canReplace(level, at.method_10074())) {
            for(Direction side : Type.field_11062) {
               BlockPos ahead = at.method_10093(side);
               BlockPos under = ahead.method_10074();
               if (canReplace(level, under) && canReplace(level, ahead)) {
                  BlockView after = new Carved(level, Set.of(), Set.of(under.toImmutable()), laying.state());
                  if (Terrain.standable(after, ahead, body.height()) && headroom(after, at, ahead, body)) {
                     double wet = intoWater(level, at, ahead, body);
                     if (!(wet >= (double)1000000.0F)) {
                        offer(out, new Move(at, ahead, body.walkCost() + (double)20.0F + wet, Move.Kind.BRIDGE));
                     }
                  }
               }
            }

            if (body.canJump() && !Terrain.wet(level, at)) {
               BlockPos up = at.up();
               BlockPos over = up.up();
               if (canReplace(level, at) && canReplace(level, up) && canReplace(level, over)) {
                  BlockView after = new Carved(level, Set.of(), Set.of(at.toImmutable()), laying.state());
                  double wet = intoWater(level, at, up, body);
                  if (Terrain.standable(after, up, body.height()) && wet < (double)1000000.0F) {
                     offer(out, new Move(at, up, body.jumpCost() + (double)20.0F + wet, Move.Kind.PILLAR));
                  }
               }

            }
         }
      }
   }

   private static double intoWater(BlockView level, BlockPos from, BlockPos to, Body body) {
      double wet = wetExtra(level, from, to, body);
      return wet >= (double)1000000.0F ? (double)1000000.0F : wet + entryToll(level, from, to, body);
   }

   private static void stepOut(BlockView level, BlockPos at, Body body, List<Move> out) {
      Laying laying = body.laying();
      if (laying.allowed() && laying.state() != null) {
         if (Terrain.wet(level, at) && !Terrain.wet(level, at.up())) {
            for(Direction side : Type.field_11062) {
               BlockPos cell = at.method_10093(side);
               BlockPos up = cell.up();
               if (Terrain.wet(level, cell) && canReplace(level, cell) && !Terrain.wet(level, up) && leanOn(level, cell, at) != null) {
                  BlockView after = new Carved(level, Set.of(), Set.of(cell.toImmutable()), laying.state());
                  if (Terrain.standable(after, up, body.height()) && Terrain.fits(after, at.up(), body.height()) && headroom(after, at, up, body)) {
                     Move exit = classify(after, at, up, side, body, body.walkCost(), Move.Kind.WALK);
                     if (exit != null) {
                        out.add(new Move(at, up, exit.cost() + (double)3.0F, Move.Kind.STEP_OUT));
                     }
                  }
               }
            }

         }
      }
   }

   public static BlockPos leanOn(BlockView level, BlockPos cell, BlockPos from) {
      BlockPos below = cell.method_10074();
      if (leanable(level, below)) {
         return below;
      } else {
         for(Direction side : Type.field_11062) {
            BlockPos wall = cell.method_10093(side);
            if (!wall.equals(from) && leanable(level, wall)) {
               return wall;
            }
         }

         return null;
      }
   }

   private static boolean leanable(BlockView level, BlockPos cell) {
      BlockState state = level.getBlockState(cell);
      return !state.isReplaceable() && !Terrain.unknown(state);
   }

   private static boolean canReplace(BlockView level, BlockPos cell) {
      return level.getBlockState(cell).isReplaceable();
   }

   public static boolean canLayWith(ItemStack stack) {
      if (!stack.isEmpty()) {
         Item var2 = stack.getItem();
         if (var2 instanceof BlockItem) {
            BlockItem item = (BlockItem)var2;
            Block block = item.getBlock();
            if (block instanceof FallingBlock) {
               return false;
            }

            return Block.isShapeFullCube(block.getDefaultState().getCollisionShape(EmptyBlockView.field_12294, BlockPos.ORIGIN));
         }
      }

      return false;
   }

   public static BlockPos placed(Move move) {
      BlockPos var10000;
      switch (move.kind()) {
         case BRIDGE:
         case STEP_OUT:
            var10000 = move.to().method_10074();
            break;
         case PILLAR:
            var10000 = move.from();
            break;
         default:
            var10000 = null;
      }

      return var10000;
   }

   private static double слабее(double множитель) {
      return ДОЛЯ_ТЕЧЕНИЯ >= (double)1.0F ? множитель : (double)1.0F + (множитель - (double)1.0F) * ДОЛЯ_ТЕЧЕНИЯ;
   }

   private static void swept(BlockView level, BlockPos at, List<Move> out, int was) {
      if (!ТЕЧЕНИЕ_ВДОЛЬ_ХОДА) {
         Vec3d flow = Terrain.sweep(level, at);
         if (!(flow.lengthSquared() < 1.0E-6)) {
            double length = flow.length();

            for(int i = out.size() - 1; i >= was; --i) {
               Move move = (Move)out.get(i);
               if (move.kind() != Move.Kind.SWIM) {
                  double dx = (double)(move.to().getX() - move.from().getX());
                  double dz = (double)(move.to().getZ() - move.from().getZ());
                  double way = Math.sqrt(dx * dx + dz * dz);
                  if (!(way < 1.0E-6)) {
                     double across = Math.abs(dx * flow.z - dz * flow.x) / (way * length);
                     double ticks = swimCost(level, at, move.to()) * way;
                     double aside = 0.07 * Math.min((double)1.0F, ДОЛЯ_ТЕЧЕНИЯ) * ticks * across;
                     if (aside > (double)0.5F) {
                        out.remove(i);
                     }
                  }
               }
            }

         }
      }
   }

   private static void swim(BlockView level, BlockPos at, Body body, List<Move> out) {
      if (!Terrain.wet(level, at)) {
         for(Direction side : Type.field_11062) {
            BlockPos ahead = at.method_10093(side);
            if (Terrain.wet(level, ahead) && !Terrain.surface(level, ahead) && Terrain.fits(level, ahead, body.height()) && headroom(level, at, ahead, body)) {
               out.add(new Move(at, ahead, swimCost(level, at, ahead) + (fearOnEntry ? entryToll(level, at, ahead, body) : fear), Move.Kind.SWIM));
            }
         }

      } else {
         BlockPos up = at.up();
         double scared = fearOnEntry ? (double)0.0F : fear;
         if (Terrain.wet(level, up) && Terrain.fits(level, up, body.height()) && !высоко(level, at, 1, 32)) {
            out.add(new Move(at, up, 8.43 + scared, Move.Kind.SWIM));
         }

         BlockPos down = at.method_10074();
         if (Terrain.wet(level, down) && Terrain.fits(level, down, body.height()) && !высоко(level, at, -1, 48)) {
            out.add(new Move(at, down, (double)5.5F + scared, Move.Kind.SWIM));
         }

      }
   }

   private static boolean высоко(BlockView level, BlockPos at, int шаг, int предел) {
      if (ВОДА_ЧИНИТЬ && !level.getFluidState(at).isStill()) {
         BlockPos.Mutable к = at.mutableCopy();

         for(int i = 0; i <= предел; ++i) {
            к.move(0, шаг, 0);
            if (!Terrain.wet(level, к)) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static void ladder(BlockView level, BlockPos at, Body body, List<Move> out) {
      if (!Terrain.climbSafe(level, at)) {
         BlockPos below = at.method_10074();
         if (Terrain.climbSafe(level, below) && Terrain.fits(level, below, body.height())) {
            out.add(new Move(at, below, 6.6667, Move.Kind.LADDER));
         }

         for(Direction side : Type.field_11062) {
            BlockPos rung = at.method_10093(side).method_10074();
            if (Terrain.climbTop(level, rung) && Terrain.fits(level, rung, body.height()) && Terrain.fits(level, at.method_10093(side), body.height())) {
               out.add(new Move(at, rung, 12.666699999999999, Move.Kind.LADDER));
            }
         }

      } else {
         BlockPos up = at.up();
         if (Terrain.climbSafe(level, up) && Terrain.fits(level, up, body.height())) {
            out.add(new Move(at, up, 8.5034, Move.Kind.LADDER));
         } else if (Terrain.climbSafe(level, up) && body.digging().allowed()) {
            double price = rungClearing(level, at, up, body);
            if (price < (double)1000000.0F) {
               out.add(new Move(at, up, 8.5034 + price, Move.Kind.LADDER));
            }
         }

         if (Terrain.climbTop(level, at) && body.digging().allowed()) {
            clearedExits(level, at, body, out);
         }

         BlockPos down = at.method_10074();
         if ((Terrain.climbSafe(level, down) || Terrain.standable(level, down, body.height())) && Terrain.fits(level, down, body.height())) {
            out.add(new Move(at, down, 6.6667, Move.Kind.LADDER));
         } else if (!Terrain.climbable(level, down)) {
            BlockPos floor = letGo(level, at, body);
            if (floor != null) {
               double wet = Terrain.wet(level, floor) ? intoWater(level, at, floor, body) : (double)0.0F;
               if (wet < (double)1000000.0F) {
                  out.add(new Move(at, floor, 6.6667 * (double)(at.getY() - floor.getY()) + wet, Move.Kind.LADDER));
               }
            }
         }

         if (Terrain.climbTop(level, at)) {
            for(Direction side : Type.field_11062) {
               BlockPos onto = up.method_10093(side);
               if (Terrain.standable(level, onto, body.height()) && !Terrain.climbable(level, onto) && !(Terrain.footHeight(level, onto) > (double)up.getY() + 0.01) && Terrain.fits(level, up, body.height())) {
                  out.add(new Move(at, onto, 14.5034, Move.Kind.LADDER));
               }
            }

         }
      }
   }

   private static void clearedExits(BlockView level, BlockPos at, Body body, List<Move> out) {
      BlockPos up = at.up();

      for(Direction side : Type.field_11062) {
         BlockPos onto = up.method_10093(side);
         if (!Terrain.climbable(level, onto)) {
            List<BlockPos> blocked = new ArrayList(4);
            rungBlocked(level, at, up, onto, body.height(), blocked);
            if (!blocked.isEmpty()) {
               double price = (double)0.0F;

               for(BlockPos cell : blocked) {
                  price += price(level, cell, body.digging());
                  if (price >= (double)1000000.0F) {
                     break;
                  }
               }

               price += fallen(level, blocked, body.digging());
               if (!(price >= (double)1000000.0F)) {
                  BlockView after = new Carved(level, Set.copyOf(blocked), Set.of(), (BlockState)null);
                  if (Terrain.standable(after, onto, body.height()) && !(Terrain.footHeight(after, onto) > (double)up.getY() + 0.01) && Terrain.fits(after, up, body.height())) {
                     out.add(new Move(at, onto, 14.5034 + price, Move.Kind.LADDER));
                  }
               }
            }
         }
      }

   }

   private static double rungClearing(BlockView level, BlockPos at, BlockPos to, Body body) {
      List<BlockPos> blocked = new ArrayList(3);
      rungBlocked(level, at, to, to, body.height(), blocked);
      double price = (double)0.0F;

      for(BlockPos cell : blocked) {
         price += price(level, cell, body.digging());
         if (price >= (double)1000000.0F) {
            return (double)1000000.0F;
         }
      }

      return price + fallen(level, blocked, body.digging());
   }

   static void rungBlocked(BlockView level, BlockPos from, BlockPos through, BlockPos to, double height, List<BlockPos> out) {
      if (to.getY() >= from.getY()) {
         List<BlockPos> found = new ArrayList(4);
         double top = (double)to.getY() + height;
         column(level, to, (double)to.getY(), top, found);
         if (to.getY() > from.getY()) {
            column(level, from, (double)from.getY(), top, found);
            if (!through.equals(to) && !through.equals(from)) {
               column(level, through, (double)through.getY(), top, found);
            }
         }

         for(BlockPos cell : found) {
            if (!Terrain.climbable(level, cell) && !out.contains(cell)) {
               out.add(cell);
            }
         }

      }
   }

   public static double rungFloor(BlockView level, BlockPos to) {
      return !Terrain.climbable(level, to) && !Terrain.wet(level, to) ? Math.max((double)to.getY(), Terrain.footHeight(level, to)) : (double)to.getY();
   }

   private static BlockPos letGo(BlockView level, BlockPos at, Body body) {
      for(int depth = 1; depth <= 3; ++depth) {
         BlockPos feet = at.method_10087(depth);
         if (!Terrain.fits(level, feet, body.height())) {
            return null;
         }

         if (Terrain.standable(level, feet, body.height()) || Terrain.wet(level, feet)) {
            return feet;
         }
      }

      return null;
   }

   public static double jumpTicks(double rise) {
      return riseTicks(1.2521) + fallTicks(1.2521 - rise);
   }

   private static double airSteps(double ticks, double rise) {
      return rise > (double)0.0F ? ticks : Math.ceil(ticks);
   }

   public static double riseTicks(double blocks) {
      if (blocks <= (double)0.0F) {
         return (double)0.0F;
      } else {
         double left = blocks;

         for(int ticks = 1; ticks <= 20; ++ticks) {
            double perTick = -3.92 + 4.34 * Math.pow(0.98, (double)(ticks - 1));
            if (perTick <= (double)0.0F) {
               return (double)(ticks - 1);
            }

            if (left <= perTick) {
               return (double)(ticks - 1) + left / perTick;
            }

            left -= perTick;
         }

         return (double)20.0F;
      }
   }

   private static void parkour(BlockView level, BlockPos at, Body body, List<Move> out) {
      if (body.canJump()) {
         boolean открыто = openAllAround(level, at, body);
         if (!открыто || body.hops()) {
            if (!Terrain.climbable(level, at)) {
               if (!Terrain.wet(level, at)) {
                  if (!Terrain.slippery(level, at)) {
                     double takeoff = Terrain.footHeight(level, at);
                     List<BlockPos> blocked = new ArrayList(4);

                     for(int dx = -4; dx <= 4; ++dx) {
                        for(int dz = -4; dz <= 4; ++dz) {
                           if (Math.max(Math.abs(dx), Math.abs(dz)) >= 2 && !(Math.sqrt((double)(dx * dx + dz * dz)) > 4.8)) {
                              BlockPos column = at.method_10069(dx, 0, dz);
                              int было = out.size();
                              land(level, at, column, takeoff, body, blocked, out);
                              if (открыто) {
                                 for(int i = out.size() - 1; i >= было; --i) {
                                    Move скачок = (Move)out.get(i);
                                    if (скачок.kind() != Move.Kind.JUMP || Math.abs(Terrain.footHeight(level, скачок.to()) - takeoff) > 0.001) {
                                       out.remove(i);
                                    }
                                 }
                              }
                           }
                        }
                     }

                  }
               }
            }
         }
      }
   }

   private static boolean openAllAround(BlockView level, BlockPos at, Body body) {
      for(Direction side : Type.field_11062) {
         if (!Terrain.standable(level, at.method_10093(side), body.height())) {
            return false;
         }
      }

      return true;
   }

   private static boolean reachable(BlockPos at, BlockPos cell, Body body) {
      double dx = (double)(cell.getX() - at.getX());
      double dz = (double)(cell.getZ() - at.getZ());
      double dy = (double)cell.getY() + (double)0.5F - ((double)at.getY() + body.height() * 0.9);
      return dx * dx + dy * dy + dz * dz <= 10.240000000000002;
   }

   public static void corridor(BlockView level, BlockPos at, BlockPos landing, double height, double width, List<BlockPos> out) {
      sweep(level, at, landing, height, width, true, out);
   }

   public static void slide(BlockView level, BlockPos at, BlockPos landing, double height, double width, List<BlockPos> out) {
      sweep(level, at, landing, height, width, false, out);
   }

   private static void sweep(BlockView level, BlockPos at, BlockPos landing, double height, double width, boolean rising, List<BlockPos> out) {
      double low = Terrain.footHeight(level, at);
      double halfWidth = width / (double)2.0F;
      double fromX = (double)at.getX() + (double)0.5F;
      double fromZ = (double)at.getZ() + (double)0.5F;
      double dx = (double)landing.getX() + (double)0.5F - fromX;
      double dz = (double)landing.getZ() + (double)0.5F - fromZ;
      double length = Math.sqrt(dx * dx + dz * dz);
      int steps = Math.max(1, (int)Math.ceil(length / (double)0.25F));
      double landFloor = Terrain.footHeight(level, landing);
      double totalDrop = Math.max((double)0.0F, low - landFloor);
      double totalTicks = rising ? (double)0.0F : fallTicks(totalDrop);
      long[] seen = new long[64];
      double[] lows = new double[64];
      double[] firsts = new double[64];
      double[] highs = new double[64];
      int seenCount = 0;
      double[] arcs = new double[64];
      boolean hazards = rising && landFloor < low - 0.01;
      double jumpTotal = hazards ? Math.ceil(jumpTicks(landFloor - low)) : (double)0.0F;
      double jumpUp = hazards ? riseTicks(1.2521) : (double)0.0F;
      BlockPos.Mutable probe = new BlockPos.Mutable();

      for(int i = 0; i <= steps; ++i) {
         double part = (double)i / (double)steps;
         double cx = fromX + dx * part;
         double cz = fromZ + dz * part;
         double hereFloor = totalTicks <= (double)0.0F ? low : low - fallAfter(part * totalTicks);
         double top = hereFloor + height + (rising ? 1.2521 : (double)0.0F);
         int fromCellX = (int)Math.floor(cx - halfWidth);
         int toCellX = (int)Math.floor(cx + halfWidth);
         int fromCellZ = (int)Math.floor(cz - halfWidth);
         int toCellZ = (int)Math.floor(cz + halfWidth);

         for(int x = fromCellX; x <= toCellX; ++x) {
            for(int z = fromCellZ; z <= toCellZ; ++z) {
               long key = (long)x << 32 ^ (long)z & 4294967295L;
               int known = -1;

               for(int k = 0; k < seenCount; ++k) {
                  if (seen[k] == key) {
                     known = k;
                     break;
                  }
               }

               boolean overLanding = x == landing.getX() && z == landing.getZ();
               double bottom = overLanding ? landFloor : hereFloor;
               double ceiling = overLanding && !rising ? low + height : top;
               double arc = bottom;
               if (hazards && !overLanding) {
                  double ticks = Math.min((double)1.0F, part + (double)1.0F / (double)steps) * jumpTotal;
                  if (ticks > jumpUp) {
                     arc = Math.min(bottom, Math.max(landFloor, low + 1.2521 - fallAfter(ticks - jumpUp)));
                  }
               }

               if (known >= 0) {
                  lows[known] = Math.min(lows[known], bottom);
                  arcs[known] = Math.min(arcs[known], arc);
               } else if (seenCount < seen.length) {
                  seen[seenCount] = key;
                  lows[seenCount] = bottom;
                  firsts[seenCount] = bottom;
                  highs[seenCount] = ceiling;
                  arcs[seenCount] = arc;
                  ++seenCount;
               } else {
                  intruders(level, x, z, bottom, bottom, ceiling, low, probe, out);
               }
            }
         }
      }

      for(int k = 0; k < seenCount; ++k) {
         intruders(level, (int)(seen[k] >> 32), (int)(seen[k] & 4294967295L), lows[k], firsts[k], highs[k], low, probe, out);
         if (hazards && arcs[k] < lows[k] - 0.01) {
            int x = (int)(seen[k] >> 32);
            int z = (int)(seen[k] & 4294967295L);

            for(int y = (int)Math.floor(arcs[k]); y < (int)Math.floor(lows[k]); ++y) {
               probe.set(x, y, z);
               if (Terrain.ранит(level, probe) && (Terrain.top(level, probe) <= (double)0.0F || (double)y + Terrain.top(level, probe) > arcs[k] + 0.01)) {
                  out.add(probe.toImmutable());
               }
            }
         }
      }

   }

   private static void intruders(BlockView level, int x, int z, double bottom, double first, double ceiling, double low, BlockPos.Mutable probe, List<BlockPos> out) {
      for(int y = (int)Math.floor(bottom); y <= (int)Math.floor(ceiling); ++y) {
         probe.set(x, y, z);
         if (Terrain.intrudes(level, probe, first, ceiling)) {
            out.add(probe.toImmutable());
         } else if (bottom < first && Terrain.intrudes(level, probe, bottom, ceiling) && (double)y + Terrain.top(level, probe) < low - 0.01) {
            out.add(probe.toImmutable());
         }
      }

   }

   public static double clearing(BlockView level, BlockPos at, BlockPos landing, Body body) {
      return clearing(level, at, landing, body, true);
   }

   public static double clearing(BlockView level, BlockPos at, BlockPos landing, Body body, boolean rising) {
      return clearing(level, at, landing, body, rising, new ArrayList(4));
   }

   public static double clearing(BlockView level, BlockPos at, BlockPos landing, Body body, boolean rising, List<BlockPos> blocked) {
      blocked.clear();
      if (rising) {
         corridor(level, at, landing, body.height(), body.width(), blocked);
      } else {
         slide(level, at, landing, body.height(), body.width(), blocked);
      }

      if (blocked.isEmpty()) {
         return (double)0.0F;
      } else {
         Digging digs = body.digging();
         if (!digs.allowed()) {
            return (double)1000000.0F;
         } else {
            double price = (double)0.0F;

            for(BlockPos cell : blocked) {
               if (!reachable(at, cell, body)) {
                  return (double)1000000.0F;
               }

               double ticks = price(level, cell, digs);
               if (ticks >= (double)1000000.0F) {
                  return (double)1000000.0F;
               }

               price += ticks;
            }

            return price + fallen(level, blocked, digs);
         }
      }
   }

   private static void land(BlockView level, BlockPos at, BlockPos column, double takeoff, Body body, List<BlockPos> blocked, List<Move> out) {
      Move leap = null;
      boolean needLeap = true;
      boolean needSlip = true;
      int known = 0;

      for(int dy = 1; dy >= -3 && (needLeap || needSlip); --dy) {
         BlockPos cell = new BlockPos(column.getX(), column.getY() + dy, column.getZ());
         if (Terrain.standable(level, cell, body.height())) {
            known |= 1 << 1 - dy;
            if (!Terrain.door(level, cell) && !Terrain.shutGate(level, cell) && !Terrain.climbable(level, cell)) {
               double rise = Terrain.footHeight(level, cell) - takeoff;
               if (needLeap) {
                  leap = flight(level, at, cell, takeoff, rise, body, true, blocked);
                  if (leap != null) {
                     out.add(leap);
                     needLeap = false;
                  }
               }

               if (needSlip && -rise > body.stepHeight()) {
                  Move slip = flight(level, at, cell, takeoff, rise, body, false, blocked);
                  if (slip != null) {
                     if (leap == null || !slip.to().equals(leap.to()) || slip.cost() < leap.cost()) {
                        out.add(slip);
                     }

                     needSlip = false;
                  }
               }
            }
         }
      }

      if ((needLeap || needSlip) && body.digging().allowed()) {
         carved(level, at, column, takeoff, body, needLeap, needSlip, known, out);
      }

   }

   private static void carved(BlockView level, BlockPos at, BlockPos column, double takeoff, Body body, boolean needLeap, boolean needSlip, int known, List<Move> out) {
      for(int dy = 1; dy >= -3; --dy) {
         BlockPos cell = new BlockPos(column.getX(), column.getY() + dy, column.getZ());
         if ((known & 1 << 1 - dy) != 0) {
            return;
         }

         if (Terrain.supported(level, cell)) {
            if (!Terrain.door(level, cell) && !Terrain.shutGate(level, cell) && !Terrain.climbable(level, cell)) {
               List<BlockPos> lift = new ArrayList(3);
               column(level, cell, (double)cell.getY(), (double)cell.getY() + body.height(), lift);
               if (lift.isEmpty()) {
                  return;
               }

               double toll = (double)0.0F;

               for(BlockPos each : lift) {
                  if (!reachable(at, each, body)) {
                     return;
                  }

                  double ticks = price(level, each, body.digging());
                  if (ticks >= (double)1000000.0F) {
                     return;
                  }

                  toll += ticks;
               }

               toll += fallen(level, lift, body.digging());
               if (toll >= (double)1000000.0F) {
                  return;
               }

               BlockView after = new Carved(level, Set.copyOf(lift));
               if (!Terrain.standable(after, cell, body.height())) {
                  return;
               }

               double rise = Terrain.footHeight(after, cell) - takeoff;
               if (needLeap) {
                  dug(out, flight(after, at, cell, takeoff, rise, body, true, new ArrayList(4)), toll, lift);
               }

               if (needSlip && -rise > body.stepHeight()) {
                  dug(out, flight(after, at, cell, takeoff, rise, body, false, new ArrayList(4)), toll, lift);
               }

               return;
            }

            return;
         }
      }

   }

   private static void dug(List<Move> out, Move move, double toll, List<BlockPos> lift) {
      if (move != null) {
         List<BlockPos> all = new ArrayList(move.breaks());
         all.addAll(lift);
         out.add((new Move(move.from(), move.to(), move.cost() + toll, move.kind())).breaking(all));
      }
   }

   private static Move flight(BlockView level, BlockPos at, BlockPos cell, double takeoff, double rise, Body body, boolean rising, List<BlockPos> blocked) {
      if (rising && Terrain.slippery(level, cell)) {
         return null;
      } else {
         double aside = (double)(cell.getX() - at.getX());
         double ahead = (double)(cell.getZ() - at.getZ());
         double travel = Math.sqrt(aside * aside + ahead * ahead);
         double air = rising ? jumpTicks(rise) : fallTicks(-rise);
         double speed = rising ? airSpeed(body) : (double)1.0F / body.walkCost();
         double reach = rising ? (body.honest() ? honestReach(level, at, cell, rise, travel, body) : maxReach(rise, body)) : speed * air + 0.7 + 0.7;
         if (travel > reach) {
            return null;
         } else if (Terrain.wet(level, cell) && travel > (double)1.5F) {
            return null;
         } else if (!Terrain.wet(level, cell) && -rise + (rising ? (double)1.25F : (double)0.0F) > (double)3.0F) {
            return null;
         } else {
            double overhead = clearing(level, at, cell, body, rising, blocked);
            if (overhead >= (double)1000000.0F) {
               return null;
            } else {
               double ground = Math.max((double)0.0F, travel - speed * air);
               double entry = entryToll(level, at, cell, body);
               return (new Move(at, cell, air + ground * body.walkCost() + overhead + risky(level, at, cell, travel, takeoff) + shaky(level, cell) + entry, rising ? Move.Kind.JUMP : Move.Kind.DROP)).breaking(blocked);
            }
         }
      }
   }

   private static double shaky(BlockView level, BlockPos landing) {
      BlockPos under = Terrain.support(level, landing);
      if (!Terrain.uneven(level, under) && !Terrain.uneven(level, landing)) {
         return !Terrain.narrow(level, under) && !Terrain.narrow(level, landing) ? (double)0.0F : (double)20.0F;
      } else {
         return (double)20.0F;
      }
   }

   private static double perch(BlockView level, BlockPos to) {
      BlockPos under = Terrain.support(level, to);
      return !Terrain.narrow(level, under) && !Terrain.narrow(level, to) ? (double)0.0F : (double)8.0F;
   }

   private static double risky(BlockView level, BlockPos at, BlockPos landing, double travel, double takeoff) {
      if (travel < (double)3.0F) {
         return (double)0.0F;
      } else {
         double fromX = (double)at.getX() + (double)0.5F;
         double fromZ = (double)at.getZ() + (double)0.5F;
         double dx = (double)landing.getX() + (double)0.5F - fromX;
         double dz = (double)landing.getZ() + (double)0.5F - fromZ;
         double worst = (double)0.0F;
         int steps = Math.max(2, (int)Math.ceil(travel * (double)2.0F));
         int wasX = Integer.MIN_VALUE;
         int wasZ = Integer.MIN_VALUE;

         for(int i = 1; i < steps; ++i) {
            double part = (double)i / (double)steps;
            BlockPos column = new BlockPos((int)Math.floor(fromX + dx * part), at.getY(), (int)Math.floor(fromZ + dz * part));
            if (column.getX() != wasX || column.getZ() != wasZ) {
               wasX = column.getX();
               wasZ = column.getZ();
               if ((column.getX() != at.getX() || column.getZ() != at.getZ()) && (column.getX() != landing.getX() || column.getZ() != landing.getZ())) {
                  worst = Math.max(worst, depth(level, column, takeoff));
               }
            }
         }

         if (worst >= (double)15.0F) {
            return (double)120.0F;
         } else {
            return worst >= (double)5.0F ? (double)40.0F : (double)0.0F;
         }
      }
   }

   private static double depth(BlockView level, BlockPos column, double from) {
      for(int drop = 0; drop <= 16; ++drop) {
         BlockPos cell = new BlockPos(column.getX(), (int)Math.floor(from) - drop, column.getZ());
         if (!Terrain.passable(level, cell)) {
            return Math.max((double)0.0F, from - ((double)cell.getY() + (double)1.0F));
         }
      }

      return (double)15.0F;
   }

   private static double maxReach(double rise, Body body) {
      return rise > (double)1.25F ? (double)0.0F : airSpeed(body) * airSteps(jumpTicks(rise), rise) + 0.7 + 0.7 - (double)0.25F;
   }

   public static double airSpeed(Body body) {
      return body.airKeep() / body.walkCost();
   }

   private static double honestReach(BlockView level, BlockPos at, BlockPos cell, double rise, double travel, Body body) {
      if (rise > (double)1.25F) {
         return (double)0.0F;
      } else {
         double half = body.width() / (double)2.0F;
         double ux = (double)(cell.getX() - at.getX()) / travel;
         double uz = (double)(cell.getZ() - at.getZ()) / travel;
         double takeoff = Terrain.footingReach(level, at, ux, uz);
         double landing = Terrain.footingReach(level, cell, -ux, -uz);
         return airSpeed(body) * airSteps(jumpTicks(rise), rise) + Math.max((double)0.0F, takeoff + half - 0.1) + Math.max((double)0.0F, landing + half - 0.1) - (double)0.25F;
      }
   }

   private static void straight(BlockView level, BlockPos at, Direction side, Body body, List<Move> out) {
      BlockPos ahead = at.method_10093(side);
      if (!Terrain.climbSafe(level, at) && !Terrain.climbSafe(level, ahead)) {
         if (!Terrain.door(level, ahead) && !Terrain.door(level, at) && !Terrain.shutGate(level, ahead) && !Terrain.shutGate(level, at)) {
            if (Terrain.standable(level, ahead, body.height()) && headroom(level, at, ahead, body)) {
               offer(out, classify(level, at, ahead, side, body, body.walkCost(), Move.Kind.WALK));
               stair(level, at, ahead, side, body, out);
            } else {
               BlockPos up = ahead.up();
               if (Terrain.standable(level, up, body.height()) && Terrain.fits(level, at.up(), body.height())) {
                  if (Terrain.door(level, up) || Terrain.shutGate(level, up)) {
                     door(level, at, up, side, body, out);
                     return;
                  }

                  Move step = headroom(level, at, up, body) ? classify(level, at, up, side, body, body.walkCost(), Move.Kind.WALK) : null;
                  if (step != null) {
                     out.add(step);
                  }
               }

               if (Terrain.fits(level, ahead, body.height())) {
                  descend(level, at, ahead, side, body, out);
               } else {
                  dig(level, at, ahead, side, body, out);
                  stair(level, at, ahead, side, body, out);
               }
            }
         } else {
            if (!door(level, at, ahead, side, body, out)) {
               descend(level, at, ahead, side, body, out);
               dig(level, at, ahead, side, body, out);
               stair(level, at, ahead, side, body, out);
            }

         }
      } else {
         rungStep(level, at, ahead, side, body, out);
      }
   }

   private static boolean door(BlockView level, BlockPos at, BlockPos ahead, Direction side, Body body, List<Move> out) {
      boolean mechAhead = Terrain.mechNear(level, ahead);
      boolean mechAt = Terrain.mechNear(level, at);
      double toll = doorToll(level, at, at.method_10093(side.getOpposite()), side, false, body.width()) + doorToll(level, ahead, at, side, true, body.width());
      if (toll >= (double)1000000.0F) {
         return false;
      } else {
         BlockView room = level;
         if (mechAhead || mechAt) {
            Set<BlockPos> off = new HashSet(4);
            if (mechAhead) {
               off.add(ahead);
               off.add(ahead.up());
            }

            if (mechAt) {
               off.add(at);
               off.add(at.up());
            }

            room = new Carved(level, off);
         }

         if (Terrain.standable(room, ahead, body.height()) && headroom(room, at, ahead, body)) {
            double bank = bankToll(level, at, ahead);
            if (bank >= (double)1000000.0F) {
               return false;
            } else if (bank == (double)0.0F && Math.abs(rise(level, at, ahead)) > body.stepHeight()) {
               return false;
            } else {
               out.add(new Move(at, ahead, body.walkCost() + toll + bank, Move.Kind.DOOR));
               return true;
            }
         } else {
            return false;
         }
      }
   }

   private static double doorToll(BlockView level, BlockPos cell, BlockPos from, Direction side, boolean entering, double width) {
      if (Terrain.shutGate(level, cell)) {
         return entering ? (double)6.0F : (double)0.0F;
      } else if (!Terrain.door(level, cell)) {
         return (double)0.0F;
      } else if (!Terrain.doorBars(level, cell, side, entering, width)) {
         return (double)0.0F;
      } else {
         BlockPos mech = Terrain.mechPos(level, cell, from);
         if (mech != null) {
            return Terrain.plate(level.getBlockState(mech)) ? (double)0.0F : (double)6.0F;
         } else {
            BlockState state = level.getBlockState(cell);
            return Terrain.openableDoor(state) && Terrain.shut(state) ? (double)6.0F : (double)1000000.0F;
         }
      }
   }

   public static void setFear(double ticks) {
      fear = ticks;
   }

   public static void setFearOnEntry(boolean once) {
      fearOnEntry = once;
   }

   public static void setDetour(double blocks) {
      detour = blocks;
   }

   public static void resetFear() {
      fear = (double)40.0F;
      fearOnEntry = true;
      detour = (double)30.0F;
   }

   private static double entryToll(BlockView level, BlockPos from, BlockPos to, Body body) {
      return fearOnEntry && !Terrain.wet(level, from) && Terrain.wet(level, to) ? detour * body.walkCost() : (double)0.0F;
   }

   private static double swimCost(BlockView level, BlockPos from, BlockPos to) {
      if (ТЕЧЕНИЕ_ВДОЛЬ_ХОДА) {
         boolean глубоко = Terrain.wet(level, to.method_10074());
         double своя = глубоко ? (double)5.0F : 8.77;
         Vec3d ток = Terrain.sweep(level, from).add(Terrain.sweep(level, to));
         double ddx = (double)(to.getX() - from.getX());
         double ddz = (double)(to.getZ() - from.getZ());
         double путь = Math.sqrt(ddx * ddx + ddz * ddz);
         if (!(ток.lengthSquared() < 1.0E-6) && !(путь < 1.0E-6)) {
            double вдоль = (ddx * ток.x + ddz * ток.z) / (путь * ток.length());
            double k = ДОЛЯ_ТЕЧЕНИЯ * 0.014 / (глубоко ? 0.02 : 0.0114);
            return своя / Math.max(0.2, (double)1.0F + k * вдоль);
         } else {
            return своя;
         }
      } else {
         Vec3d flow = Terrain.sweep(level, to);
         if (flow.lengthSquared() < 1.0E-6) {
            return Terrain.wet(level, to.method_10074()) ? (double)5.0F : 8.77;
         } else {
            double dx = (double)(to.getX() - from.getX());
            double dz = (double)(to.getZ() - from.getZ());
            double way = Math.sqrt(dx * dx + dz * dz);
            if (way < 1.0E-6) {
               return (double)5.0F * слабее(2.23);
            } else {
               double cos = (dx * flow.x + dz * flow.z) / (way * flow.length());
               return (double)5.0F * слабее(Math.abs(cos) >= (double)0.5F ? 2.23 : 2.94);
            }
         }
      }
   }

   private static double wetExtra(BlockView level, BlockPos from, BlockPos to, Body body) {
      boolean here = Terrain.wet(level, from);
      boolean there = Terrain.wet(level, to);
      if (!here && !there) {
         return (double)0.0F;
      } else if (fearOnEntry) {
         double honest = swimCost(level, from, to) - body.walkCost();
         return honest >= (double)1000000.0F ? (double)1000000.0F : (here && there ? honest : honest / (double)2.0F) + подСтрую(level, to);
      } else {
         double dearer = swimCost(level, from, to) + fear - body.walkCost();
         if (dearer >= (double)1000000.0F) {
            return (double)1000000.0F;
         } else {
            return here && there ? dearer + подСтрую(level, to) : dearer / (double)2.0F + подСтрую(level, to);
         }
      }
   }

   private static double подСтрую(BlockView level, BlockPos to) {
      return ВОДА_ЧИНИТЬ && Terrain.wet(level, to) && Terrain.wet(level, to.up()) && !Terrain.wet(level, to.method_10074()) ? (double)10.0F : (double)0.0F;
   }

   private static double bankToll(BlockView level, BlockPos from, BlockPos to) {
      if (Terrain.wet(level, from) && !Terrain.wet(level, to)) {
         double rise = Terrain.footHeight(level, to) - Terrain.footHeight(level, from);
         if (rise <= 0.2) {
            return (double)5.0F;
         } else {
            return rise <= 1.2 ? (double)5.0F : (double)1000000.0F;
         }
      } else {
         return (double)0.0F;
      }
   }

   private static boolean trapped(BlockView level, BlockPos from, BlockPos to) {
      return bankToll(level, from, to) >= (double)1000000.0F;
   }

   private static void rungStep(BlockView level, BlockPos at, BlockPos ahead, Direction side, Body body, List<Move> out) {
      if (!Terrain.climbSafe(level, at) || Terrain.climbTop(level, at) || Terrain.climbFoot(level, at)) {
         if (Terrain.standable(level, ahead, body.height()) && headroom(level, at, ahead, body)) {
            if (!(Math.abs(rise(level, at, ahead)) > body.stepHeight())) {
               out.add(new Move(at, ahead, body.walkCost() + (double)6.0F + perch(level, ahead), Move.Kind.LADDER));
            }
         }
      }
   }

   private static void descend(BlockView level, BlockPos at, BlockPos ahead, Direction side, Body body, List<Move> out) {
      for(int depth = 1; depth <= 16; ++depth) {
         BlockPos below = ahead.method_10087(depth);
         BlockState state = level.getBlockState(below);
         if (Terrain.standable(level, below, body.height(), state)) {
            if ((double)depth > (double)3.0F && !Terrain.wet(state)) {
               return;
            }

            if (headroom(level, at, below, body)) {
               offer(out, classify(level, at, below, side, body, body.walkCost(), Move.Kind.WALK));
            }

            return;
         }

         if (!Terrain.passable(level, below, state)) {
            return;
         }
      }

   }

   private static void column(BlockView level, BlockPos at, double low, double high, List<BlockPos> out) {
      for(int y = (int)Math.floor(low); y <= (int)Math.floor(high); ++y) {
         BlockPos cell = new BlockPos(at.getX(), y, at.getZ());
         if (Terrain.intrudes(level, cell, low, high)) {
            out.add(cell);
         }
      }

      twins(level, out);
   }

   private static void twins(BlockView level, List<BlockPos> out) {
      for(int i = out.size() - 1; i >= 0; --i) {
         BlockPos twin = Terrain.doorTwin(level, (BlockPos)out.get(i));
         if (twin != null && !out.contains(twin)) {
            out.add(twin);
         }
      }

   }

   private static double clearing(BlockView level, BlockPos at, double low, double high, Digging digs) {
      List<BlockPos> blocked = new ArrayList(3);
      column(level, at, low, high, blocked);
      double price = (double)0.0F;

      for(BlockPos cell : blocked) {
         BlockPos twin = Terrain.doorTwin(level, cell);
         if (twin == null || blocked.indexOf(twin) >= blocked.indexOf(cell)) {
            double ticks = price(level, cell, digs);
            if (ticks >= (double)1000000.0F) {
               return (double)1000000.0F;
            }

            price += ticks;
         }
      }

      return price + fallen(level, blocked, digs);
   }

   private static double price(BlockView level, BlockPos cell, Digging digs) {
      BlockState state = level.getBlockState(cell);
      if (Terrain.leaky(level, cell, state)) {
         return (double)1000000.0F;
      } else if (!digs.lets(cell, state)) {
         return (double)1000000.0F;
      } else {
         double ticks = Breaking.ticks(level, cell, state, digs.kit().best(state), digs.mining(), digs.haste(), true);
         return ticks >= (double)1000000.0F ? ticks : ticks + tax(state);
      }
   }

   private static double fallen(BlockView level, List<BlockPos> cells, Digging digs) {
      double price = (double)0.0F;

      for(BlockPos cell : cells) {
         BlockPos up = cell.up();
         if (!cells.contains(up)) {
            for(int i = 0; i < 32; ++i) {
               BlockState state = level.getBlockState(up);
               if (!(state.getBlock() instanceof FallingBlock)) {
                  break;
               }

               if (!digs.lets(up, state)) {
                  return (double)1000000.0F;
               }

               double ticks = Breaking.ticks(level, up, state, digs.kit().best(state), digs.mining(), digs.haste(), true);
               if (ticks >= (double)1000000.0F) {
                  return (double)1000000.0F;
               }

               price += ticks + tax(state);
               up = up.up();
            }
         }
      }

      return price;
   }

   private static double tax(BlockState state) {
      if (!state.isIn(BlockTags.field_25806) && !state.isIn(BlockTags.field_25807) && !state.isIn(BlockTags.field_28992) && !state.isIn(BlockTags.field_28993) && !state.isIn(BlockTags.field_29822) && !state.isIn(BlockTags.field_15466) && !state.isIn(BlockTags.field_29823) && !state.isIn(BlockTags.field_36265) && !state.isIn(BlockTags.field_15503) && !state.isOf(Blocks.field_10255)) {
         return !state.isIn(BlockTags.field_29193) && !state.isIn(BlockTags.field_28988) && !state.isIn(BlockTags.field_29195) && !state.isIn(BlockTags.field_23062) && !state.isIn(BlockTags.field_28990) && !state.isIn(BlockTags.field_28991) && !state.isIn(BlockTags.field_28989) && !state.isIn(BlockTags.field_29194) ? (double)30.0F : (double)2.0F;
      } else {
         return (double)2.0F;
      }
   }

   public static void broken(BlockView level, BlockPos from, BlockPos to, double height, List<BlockPos> out) {
      broken(level, from, to, height, 0.6, Move.Kind.WALK, out);
   }

   public static void broken(BlockView level, BlockPos from, BlockPos to, double height, double width, Move.Kind kind, List<BlockPos> out) {
      if (kind != Move.Kind.DRY_SHAFT) {
         if (kind != Move.Kind.DOOR) {
            if (kind == Move.Kind.LADDER) {
               rungBlocked(level, from, from, to, height, out);
            } else if (kind != Move.Kind.JUMP && kind != Move.Kind.DROP) {
               if (to.getY() < from.getY()) {
                  column(level, to, Terrain.footHeight(level, to), Terrain.footHeight(level, from) + height, out);
               } else {
                  double floor = Terrain.footHeight(level, to);
                  column(level, to, floor, floor + height, out);
                  if (to.getY() > from.getY()) {
                     column(level, from, floor, floor + height, out);
                  }

               }
            } else {
               if (kind == Move.Kind.JUMP) {
                  corridor(level, from, to, height, width, out);
               } else {
                  slide(level, from, to, height, width, out);
               }

               landing(level, to, height, out);
            }
         }
      } else {
         if (level.getBlockState(from).isAir() && level.getBlockState(from.up()).isAir()) {
            for(BlockPos cell = from.method_10074(); cell.getY() >= to.getY(); cell = cell.method_10074()) {
               if (!level.getBlockState(cell).getCollisionShape(level, cell).isEmpty()) {
                  out.add(cell);
                  break;
               }
            }
         }

      }
   }

   private static void landing(BlockView level, BlockPos to, double height, List<BlockPos> out) {
      if (!Terrain.door(level, to) && !Terrain.shutGate(level, to) && !Terrain.climbable(level, to)) {
         BlockView after = (BlockView)(out.isEmpty() ? level : new Carved(level, Set.copyOf(out)));
         if (!Terrain.standable(after, to, height)) {
            List<BlockPos> lift = new ArrayList(3);
            column(after, to, (double)to.getY(), (double)to.getY() + height, lift);

            for(BlockPos each : lift) {
               if (!out.contains(each)) {
                  out.add(each);
               }
            }

         }
      }
   }

   private static void climb(BlockView level, BlockPos at, Direction side, Body body, List<Move> out) {
      Digging digs = body.digging();
      if (digs.allowed()) {
         if (!Terrain.climbable(level, at)) {
            BlockPos ahead = at.method_10093(side);
            BlockPos up = ahead.up();
            if (Terrain.supported(level, up)) {
               double floor = Terrain.footHeight(level, up);
               double head = floor + body.height();
               double price = clearing(level, at, floor, head, digs);
               if (!(price >= (double)1000000.0F)) {
                  double there = clearing(level, up, floor, head, digs);
                  if (!(there >= (double)1000000.0F)) {
                     price += there;
                     if (!(price <= (double)0.0F)) {
                        double rise = floor - Terrain.footHeight(level, at);
                        if (!(rise > (double)1.25F)) {
                           double cost = body.walkCost() + price + (rise > body.stepHeight() ? body.jumpCost() : (double)0.0F);
                           out.add(new Move(at, up, cost, Move.Kind.ASCEND));
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void dig(BlockView level, BlockPos at, BlockPos ahead, Direction side, Body body, List<Move> out) {
      Digging digs = body.digging();
      if (digs.allowed()) {
         if (Terrain.supported(level, ahead)) {
            double floor = Terrain.footHeight(level, ahead);
            double price = clearing(level, ahead, floor, floor + body.height(), digs);
            if (!(price >= (double)1000000.0F) && !(price <= (double)0.0F)) {
               double rise = floor - Terrain.footHeight(level, at);
               if (!(rise > (double)1.25F)) {
                  double wet = intoWater(level, at, ahead, body);
                  if (!(wet >= (double)1000000.0F)) {
                     double cost = body.walkCost() + price + wet + (rise > body.stepHeight() ? body.jumpCost() : (double)0.0F);
                     out.add(new Move(at, ahead, cost, Move.Kind.DIG));
                  }
               }
            }
         } else {
            for(int depth = 1; depth <= 3; ++depth) {
               BlockPos below = ahead.method_10087(depth);
               if (!Terrain.passable(level, below)) {
                  return;
               }

               if (Terrain.supported(level, below)) {
                  double price = clearing(level, below, Terrain.footHeight(level, below), Terrain.footHeight(level, at) + body.height(), digs);
                  if (!(price >= (double)1000000.0F) && !(price <= (double)0.0F)) {
                     offer(out, digging(classify(level, at, below, side, body, body.walkCost() + price, Move.Kind.WALK)));
                     return;
                  }

                  return;
               }
            }

         }
      }
   }

   private static void stair(BlockView level, BlockPos at, BlockPos ahead, Direction side, Body body, List<Move> out) {
      Digging digs = body.digging();
      if (digs.allowed()) {
         BlockPos step = ahead.method_10074();
         if (!Terrain.passable(level, step)) {
            if (Terrain.supported(level, step)) {
               List<BlockPos> lift = new ArrayList(3);
               column(level, step, (double)step.getY(), Terrain.footHeight(level, at) + body.height(), lift);
               if (!lift.isEmpty()) {
                  double price = (double)0.0F;

                  for(BlockPos cell : lift) {
                     if (!reachable(at, cell, body)) {
                        return;
                     }

                     double ticks = price(level, cell, digs);
                     if (ticks >= (double)1000000.0F) {
                        return;
                     }

                     price += ticks;
                  }

                  price += fallen(level, lift, digs);
                  if (!(price >= (double)1000000.0F)) {
                     BlockView after = new Carved(level, Set.copyOf(lift));
                     if (Terrain.standable(after, step, body.height())) {
                        Move made = classify(after, at, step, side, body, body.walkCost() + price, Move.Kind.WALK);
                        if (made != null) {
                           out.add(digging(made).breaking(lift));
                        }

                     }
                  }
               }
            }
         }
      }
   }

   private static void underfoot(BlockView level, BlockPos at, Body body, List<Move> out) {
      Digging digs = body.digging();
      if (digs.underfoot()) {
         BlockPos floor = at.method_10074();
         if (!Terrain.passable(level, floor)) {
            double ticks = price(level, floor, digs);
            if (!(ticks >= (double)1000000.0F)) {
               if (digs.allowed() || !(ticks > (double)30.0F) || digs.own().contains(floor)) {
                  if (digs.allowed() || digs.own().contains(floor) || простор(level, floor)) {
                     if (Terrain.standable(new Carved(level, Set.of(floor)), floor, body.height())) {
                        out.add((new Move(at, floor, body.walkCost() + ticks + (double)30.0F * body.walkCost(), Move.Kind.DIG)).breaking(List.of(floor)));
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean простор(BlockView level, BlockPos cell) {
      for(Direction side : Type.field_11062) {
         BlockPos рядом = cell.method_10093(side);
         if (Terrain.passable(level, рядом) || level.getBlockState(рядом).isIn(BlockTags.field_15503)) {
            return true;
         }
      }

      return false;
   }

   private static Move digging(Move move) {
      return move == null ? null : new Move(move.from(), move.to(), move.cost(), Move.Kind.DIG);
   }

   private static void diagonals(BlockView level, BlockPos at, Body body, List<Move> out) {
      for(Direction first : Type.field_11062) {
         Direction second = first.rotateYClockwise();
         BlockPos corner = at.method_10093(first).method_10093(second);
         if (!Terrain.door(level, corner) && !Terrain.door(level, at) && !Terrain.door(level, at.method_10093(first)) && !Terrain.door(level, at.method_10093(second)) && !Terrain.shutGate(level, corner) && !Terrain.shutGate(level, at.method_10093(first)) && !Terrain.shutGate(level, at.method_10093(second)) && !Terrain.climbable(level, corner) && !Terrain.climbable(level, at) && !trapped(level, at, corner) && Terrain.standable(level, corner, body.height()) && Terrain.fits(level, at.method_10093(first), body.height()) && Terrain.fits(level, at.method_10093(second), body.height()) && !(Math.abs(rise(level, at, corner)) > body.stepHeight()) && headroom(level, at, corner, body)) {
            out.add(new Move(at, corner, body.diagonalCost() + wetExtra(level, at, corner, body) * 1.4142 + entryToll(level, at, corner, body), Move.Kind.DIAGONAL));
         }
      }

   }

   private static void offer(List<Move> out, Move move) {
      if (move != null) {
         out.add(move);
      }

   }

   private static double rise(BlockView level, BlockPos from, BlockPos to) {
      return Terrain.footHeight(level, to) - Terrain.footHeight(level, from);
   }

   private static boolean headroom(BlockView level, BlockPos from, BlockPos to, Body body) {
      return Terrain.enters(level, to, Terrain.footHeight(level, from) + body.height()) && Terrain.enters(level, from, Terrain.footHeight(level, to) + body.height());
   }

   private static Move classify(BlockView level, BlockPos from, BlockPos to, Direction side, Body body, double base, Move.Kind flat) {
      if (trapped(level, from, to)) {
         return null;
      } else {
         double narrow = perch(level, to) + wetExtra(level, from, to, body) + entryToll(level, from, to, body);
         double rise = rise(level, from, to);
         double bank = bankToll(level, from, to);
         if (bank > (double)0.0F) {
            return new Move(from, to, base + narrow + bank, flat);
         } else if (rise > body.stepHeight()) {
            BlockPos support = Terrain.support(level, to);
            double lip = (double)support.getY() + Terrain.edgeHeight(level, support, side.getOpposite());
            double climb = lip - Terrain.footHeight(level, from);
            if (climb <= body.stepHeight()) {
               return new Move(from, to, base + narrow, flat);
            } else {
               return climb > (double)1.25F ? null : new Move(from, to, base + body.jumpCost() + narrow, Move.Kind.ASCEND);
            }
         } else if (rise < -body.stepHeight()) {
            return -rise > (double)3.0F && !Terrain.wet(level, to) ? null : new Move(from, to, Math.max(base, fallTicks(-rise)) + narrow, Move.Kind.DESCEND);
         } else {
            return new Move(from, to, base + narrow, flat);
         }
      }
   }

   public static double fallAfter(double ticks) {
      double sum = (double)0.0F;
      int whole = (int)Math.floor(ticks);

      for(int t = 1; t <= whole && t < 200; ++t) {
         sum += (Math.pow(0.98, (double)t) - (double)1.0F) * -3.92;
      }

      double rest = ticks - (double)whole;
      if (rest > (double)0.0F && whole < 200) {
         sum += rest * (Math.pow(0.98, (double)(whole + 1)) - (double)1.0F) * -3.92;
      }

      return sum;
   }

   public static double fallTicks(double blocks) {
      if (blocks <= (double)0.0F) {
         return (double)0.0F;
      } else {
         double left = blocks;

         int ticks;
         double perTick;
         for(ticks = 0; ticks < 200; left -= perTick) {
            ++ticks;
            perTick = (Math.pow(0.98, (double)ticks) - (double)1.0F) * -3.92;
            if (left <= perTick) {
               return (double)(ticks - 1) + left / perTick;
            }
         }

         return (double)ticks;
      }
   }

   public static record Digging(boolean allowed, ItemStack tool, double mining, double haste, Tools kit, Only only, boolean underfoot, boolean shaft, Set<BlockPos> own, Set<BlockPos> чужое) {
      public static final Digging NO;

      public Digging(boolean allowed, ItemStack tool, double mining, double haste, Tools kit, Only only, boolean underfoot, boolean shaft, Set<BlockPos> own) {
         this(allowed, tool, mining, haste, kit, only, underfoot, shaft, own, Set.of());
      }

      public Digging(boolean allowed, ItemStack tool, double mining, double haste, Tools kit, Only only, boolean underfoot, boolean shaft) {
         this(allowed, tool, mining, haste, kit, only, underfoot, shaft, Set.of());
      }

      public Digging(boolean allowed, ItemStack tool, double mining, double haste, Tools kit, Only only, boolean underfoot) {
         this(allowed, tool, mining, haste, kit, only, underfoot, false);
      }

      public Digging(boolean allowed, ItemStack tool, double mining, double haste, Tools kit, Only only) {
         this(allowed, tool, mining, haste, kit, only, false);
      }

      public Digging(boolean allowed, ItemStack tool, double mining, double haste, Tools kit) {
         this(allowed, tool, mining, haste, kit, Moves.Only.ANY);
      }

      public Digging(boolean allowed, ItemStack tool, double mining, double haste) {
         this(allowed, tool, mining, haste, tool.isEmpty() ? Tools.BARE : Tools.of(List.of(tool), mining));
      }

      public Digging withShaft() {
         return new Digging(this.allowed, this.tool, this.mining, this.haste, this.kit, this.only, this.underfoot, true, this.own, this.чужое);
      }

      public Digging underfootOnly() {
         return new Digging(false, this.tool, this.mining, this.haste, this.kit, this.only, true, this.shaft, this.own, this.чужое);
      }

      public Digging lastResort() {
         return new Digging(this.allowed, this.tool, this.mining, this.haste, this.kit, this.only, true, this.shaft, this.own, this.чужое);
      }

      public Digging only(Only what) {
         return new Digging(this.allowed, this.tool, this.mining, this.haste, this.kit, what, this.underfoot, this.shaft, this.own, this.чужое);
      }

      public Digging own(Collection<BlockPos> cells) {
         return new Digging(this.allowed, this.tool, this.mining, this.haste, this.kit, this.only, this.underfoot, this.shaft, Set.copyOf(cells), this.чужое);
      }

      public Digging чужое(Collection<BlockPos> cells) {
         return new Digging(this.allowed, this.tool, this.mining, this.haste, this.kit, this.only, this.underfoot, this.shaft, this.own, Set.copyOf(cells));
      }

      public boolean lets(BlockPos cell, BlockState state) {
         return !this.чужое.contains(cell) && (this.only.lets(state) || this.own.contains(cell));
      }

      static {
         NO = new Digging(false, ItemStack.EMPTY, (double)0.0F, (double)1.0F);
      }
   }

   public static enum Only {
      ANY,
      NATURE,
      МЯГКОЕ;

      public boolean lets(BlockState state) {
         boolean var10000;
         switch (this.ordinal()) {
            case 0 -> var10000 = true;
            case 1 -> var10000 = Terrain.natural(state);
            case 2 -> var10000 = state.isIn(BlockTags.field_29822) || state.isIn(BlockTags.field_15466) || state.isOf(Blocks.field_10255) || state.isOf(Blocks.field_43227) || state.isOf(Blocks.field_10460);
            default -> throw new MatchException((String)null, (Throwable)null);
         }

         return var10000;
      }

      // $FF: synthetic method
      private static Only[] $values() {
         return new Only[]{ANY, NATURE, МЯГКОЕ};
      }
   }

   public static record Laying(boolean allowed, ItemStack brick, BlockState state, int stock, boolean careful) {
      public static final Laying NO;

      public Laying(boolean allowed, ItemStack brick, BlockState state, int stock) {
         this(allowed, brick, state, stock, false);
      }

      public Laying(boolean allowed, ItemStack brick, BlockState state) {
         this(allowed, brick, state, Integer.MAX_VALUE);
      }

      public Laying cautious() {
         return new Laying(this.allowed, this.brick, this.state, this.stock, true);
      }

      static {
         NO = new Laying(false, ItemStack.EMPTY, (BlockState)null, 0);
      }
   }

   public static record Body(double walkCost, double stepHeight, double height, boolean canJump, double width, boolean honest, double airKeep, Digging digging, Laying laying, boolean fearsWater, boolean hops, Danger danger) {
      public Body(double walkCost, double stepHeight, double height, boolean canJump, double width, boolean honest, double airKeep, Digging digging, Laying laying, boolean fearsWater, boolean hops) {
         this(walkCost, stepHeight, height, canJump, width, honest, airKeep, digging, laying, fearsWater, hops, Danger.NONE);
      }

      public Body(double walkCost, double stepHeight, double height, boolean canJump, double width, boolean honest, double airKeep, Digging digging, Laying laying) {
         this(walkCost, stepHeight, height, canJump, width, honest, airKeep, digging, laying, false);
      }

      public Body(double walkCost, double stepHeight, double height, boolean canJump, double width, boolean honest, double airKeep, Digging digging, Laying laying, boolean fearsWater) {
         this(walkCost, stepHeight, height, canJump, width, honest, airKeep, digging, laying, fearsWater, false);
      }

      public Body(double walkCost, double stepHeight, double height, boolean canJump, double width) {
         this(walkCost, stepHeight, height, canJump, width, false, 0.818, Moves.Digging.NO, Moves.Laying.NO);
      }

      public Body(double walkCost, double stepHeight, double height, boolean canJump, double width, double airKeep) {
         this(walkCost, stepHeight, height, canJump, width, false, airKeep, Moves.Digging.NO, Moves.Laying.NO);
      }

      public Body(double walkCost, double stepHeight, double height, boolean canJump, double width, boolean honest, double airKeep, Digging digging) {
         this(walkCost, stepHeight, height, canJump, width, honest, airKeep, digging, Moves.Laying.NO);
      }

      public Body danger(Danger with) {
         return new Body(this.walkCost, this.stepHeight, this.height, this.canJump, this.width, this.honest, this.airKeep, this.digging, this.laying, this.fearsWater, this.hops, with);
      }

      public Body digging(Digging with) {
         return new Body(this.walkCost, this.stepHeight, this.height, this.canJump, this.width, this.honest, this.airKeep, with, this.laying, this.fearsWater, this.hops, this.danger);
      }

      public Body laying(Laying with) {
         return new Body(this.walkCost, this.stepHeight, this.height, this.canJump, this.width, this.honest, this.airKeep, this.digging, with, this.fearsWater, this.hops, this.danger);
      }

      public Body jumping() {
         return new Body(this.walkCost, this.stepHeight, this.height, true, this.width, this.honest, this.airKeep, this.digging, this.laying, this.fearsWater, this.hops, this.danger);
      }

      public Body afraidOfWater() {
         return new Body(this.walkCost, this.stepHeight, this.height, this.canJump, this.width, this.honest, this.airKeep, this.digging, this.laying, true, this.hops, this.danger);
      }

      public Body hopping() {
         return new Body(this.walkCost, this.stepHeight, this.height, this.canJump, this.width, this.honest, this.airKeep, this.digging, this.laying, this.fearsWater, true, this.danger);
      }

      public Body honestly() {
         return new Body(this.walkCost, this.stepHeight, this.height, this.canJump, this.width, true, this.airKeep, this.digging, this.laying, this.fearsWater, this.hops, this.danger);
      }

      public double jumpCost() {
         return (double)3.0F;
      }

      public double diagonalCost() {
         return this.walkCost * 1.4142;
      }
   }
}
