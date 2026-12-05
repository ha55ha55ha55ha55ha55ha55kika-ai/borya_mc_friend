package net.donila.friend.move;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

public final class Router {
   private static final int MAX_NODES = 10000;
   private static final int MAX_RADIUS = 512;
   private static final double[] GREED = new double[]{(double)1.5F, (double)2.0F, (double)2.5F, (double)3.0F, (double)4.0F, (double)5.0F, (double)10.0F};
   private static final double MIN_STEP = (double)5.0F;
   public static final int ДАЛЕКО = 200;
   static final double ПО_ЗЕМЛЕ_ДАЛЬШЕ = (double)32.0F;
   public static final int БЛИЗКО = 30;

   private Router() {
   }

   public static Route find(BlockView level, BlockPos start, BlockPos goal, Moves.Body body) {
      return find(level, start, goal, body, (Watcher)null);
   }

   public static Route find(BlockView level, BlockPos start, BlockPos goal, Moves.Body body, Watcher watcher) {
      Search search = begin(level, start, goal, body, watcher);
      search.grind();
      return search.route();
   }

   public static Search begin(BlockView level, BlockPos start, BlockPos goal, Moves.Body body) {
      return begin(level, start, goal, body, (Watcher)null);
   }

   public static Search begin(BlockView level, BlockPos start, BlockPos goal, Moves.Body body, Watcher watcher) {
      return new Search(level, start, goal, body, watcher);
   }

   private static Route build(Map<BlockPos, Move> cameFrom, BlockPos start, BlockPos end, boolean reached, int visited, boolean exhausted, int clipped) {
      if (end.equals(start)) {
         return new Route(List.of(), reached, visited, exhausted, clipped);
      } else {
         List<Move> moves = new ArrayList();

         Move move;
         for(BlockPos at = end; !at.equals(start); at = move.from()) {
            move = (Move)cameFrom.get(at);
            if (move == null) {
               return new Route(List.of(), false, visited, exhausted, clipped);
            }

            moves.add(move);
         }

         Collections.reverse(moves);
         return new Route(moves, reached, visited, exhausted, clipped);
      }
   }

   private static boolean underwater(BlockView level, BlockPos feet) {
      return level.getFluidState(feet.up()).isIn(FluidTags.field_15517);
   }

   private static Boolean открыто(Snapshot снимок, BlockView here, BlockPos pos) {
      int верх = снимок.top(pos.getX(), pos.getZ());
      return верх == Integer.MIN_VALUE ? null : pos.getY() + (here.getFluidState(pos).isEmpty() ? 0 : 1) >= верх;
   }

   private static double heuristic(BlockPos from, BlockPos to, Moves.Body body) {
      return Math.sqrt(from.getSquaredDistance(to)) * body.walkCost();
   }

   public static record Leap(BlockPos from, BlockPos to) {
   }

   public static final class Search {
      private final BlockView level;
      private final BlockPos start;
      private final BlockPos goal;
      private final Moves.Body body;
      private final Watcher watcher;
      private final Map<BlockPos, Double> best = new HashMap();
      private final Map<BlockPos, Move> cameFrom = new HashMap();
      private final Set<BlockPos> done = new HashSet();
      private final Map<BlockPos, Set<BlockPos>> carved = new HashMap();
      private final Map<BlockPos, Set<BlockPos>> laid = new HashMap();
      private final Map<BlockPos, Set<BlockPos>> drained = new HashMap();
      private final PriorityQueue<Step> queue = new PriorityQueue(Comparator.comparingDouble(Step::estimate));
      private final List<Move> moves = new ArrayList(12);
      private final List<BlockPos> cells = new ArrayList(4);
      private BlockPos closest;
      private double closestDistance = Double.MAX_VALUE;
      private final BlockPos[] aim;
      private final double[] aimScore;
      private final BlockPos[] aimAny;
      private final double[] aimAnyScore;
      private BlockPos closestAny;
      private double closestAnyDistance;
      private final boolean поЗемле;
      private int радиусПоверху;
      private int visited;
      private int clipped;
      private int nodes;
      private Set<BlockPos> sticky;
      private double stickyOff;
      private Set<Leap> avoid;
      private final Heat heat;
      private static final double LONG_LEAP = (double)2.5F;
      private boolean reached;
      private boolean over;
      private double pull;
      private Moves.Body spent;

      private boolean deepGap(BlockView here, Move move) {
         BlockPos from = move.from();
         BlockPos to = move.to();
         double dx = (double)(to.getX() - from.getX());
         double dz = (double)(to.getZ() - from.getZ());
         if (Math.sqrt(dx * dx + dz * dz) < (double)2.5F) {
            return false;
         } else {
            int steps = (int)Math.ceil(Math.sqrt(dx * dx + dz * dz) * (double)2.0F);
            int y = Math.max(from.getY(), to.getY());

            for(int i = 1; i < steps; ++i) {
               double t = (double)i / (double)steps;
               BlockPos cell = BlockPos.ofFloored((double)from.getX() + (double)0.5F + dx * t, (double)y, (double)from.getZ() + (double)0.5F + dz * t);
               if ((cell.getX() != from.getX() || cell.getZ() != from.getZ()) && (cell.getX() != to.getX() || cell.getZ() != to.getZ())) {
                  boolean дно = false;

                  for(int d = 1; d <= 4 && !дно; ++d) {
                     BlockPos под = cell.method_10087(d);
                     дно = !here.getBlockState(под).getCollisionShape(here, под).isEmpty() || Terrain.wet(here, под);
                  }

                  if (!дно) {
                     return true;
                  }
               }
            }

            return false;
         }
      }

      private double overHeat(Move move) {
         if (move.kind() != Move.Kind.JUMP && move.kind() != Move.Kind.DROP) {
            return (double)0.0F;
         } else {
            BlockPos from = move.from();
            BlockPos to = move.to();
            double dx = (double)(to.getX() - from.getX());
            double dz = (double)(to.getZ() - from.getZ());
            int steps = (int)Math.ceil(Math.sqrt(dx * dx + dz * dz) * (double)2.0F);
            int y = Math.max(from.getY(), to.getY());
            BlockPos last = from;
            double sum = (double)0.0F;

            for(int i = 1; i < steps; ++i) {
               double t = (double)i / (double)steps;
               BlockPos cell = BlockPos.ofFloored((double)from.getX() + (double)0.5F + dx * t, (double)y, (double)from.getZ() + (double)0.5F + dz * t);
               if (!cell.equals(last) && !cell.equals(to) && (cell.getX() != from.getX() || cell.getZ() != from.getZ())) {
                  last = cell;
                  sum += this.heat.toll(cell, this.body.walkCost());
               }
            }

            return sum;
         }
      }

      Search(BlockView level, BlockPos start, BlockPos goal, Moves.Body body, Watcher watcher) {
         this.aim = new BlockPos[Router.GREED.length];
         this.aimScore = new double[Router.GREED.length];
         this.aimAny = new BlockPos[Router.GREED.length];
         this.aimAnyScore = new double[Router.GREED.length];
         this.closestAnyDistance = Double.MAX_VALUE;
         this.радиусПоверху = -2;
         this.nodes = 10000;
         this.sticky = Set.of();
         this.stickyOff = (double)1.0F;
         this.avoid = Set.of();
         this.pull = (double)1.0F;
         this.level = level;
         this.start = start;
         this.goal = goal;
         this.body = body;
         this.watcher = watcher;
         this.closest = start;
         this.closestAny = start;
         this.поЗемле = Math.hypot((double)(goal.getX() - start.getX()), (double)(goal.getZ() - start.getZ())) > (double)32.0F;
         this.heat = Heat.of(level);
         if (start.equals(goal)) {
            this.over = true;
         } else {
            this.best.put(start, (double)0.0F);
            this.carved.put(start, Set.of());
            this.laid.put(start, Set.of());
            this.drained.put(start, Set.of());
            this.queue.add(new Step(start, Router.heuristic(start, goal, body)));
            Arrays.fill(this.aimScore, Double.MAX_VALUE);
            Arrays.fill(this.aimAnyScore, Double.MAX_VALUE);
         }
      }

      public Search avoid(Set<Leap> banned) {
         this.avoid = banned;
         return this;
      }

      public Search sticky(Set<BlockPos> cells, double off) {
         this.sticky = cells;
         this.stickyOff = off;
         return this;
      }

      public Search cap(int limit) {
         this.nodes = limit;
         return this;
      }

      public Search pull(double weight) {
         this.pull = weight;
         return this;
      }

      public boolean done() {
         return this.over;
      }

      public boolean reached() {
         return this.reached;
      }

      public int visited() {
         return this.visited;
      }

      public boolean grind() {
         return this.run(false, 0L);
      }

      public boolean think(double millis) {
         return this.run(true, System.nanoTime() + (long)(millis * (double)1000000.0F));
      }

      public boolean thinkUpTo(int cells) {
         if (this.over) {
            return true;
         } else {
            while(!this.queue.isEmpty() && this.visited < this.nodes && this.visited < cells) {
               if (this.open()) {
                  this.over = true;
                  this.reached = true;
                  return true;
               }
            }

            if (!this.queue.isEmpty() && this.visited < this.nodes) {
               return false;
            } else {
               this.over = true;
               return true;
            }
         }
      }

      private boolean run(boolean timed, long until) {
         if (this.over) {
            return true;
         } else {
            while(!this.queue.isEmpty() && this.visited < this.nodes) {
               if (timed && System.nanoTime() >= until) {
                  return false;
               }

               if (this.open()) {
                  this.over = true;
                  this.reached = true;
                  return true;
               }
            }

            this.over = true;
            return true;
         }
      }

      private boolean open() {
         Step step = (Step)this.queue.poll();
         if (!this.done.add(step.pos())) {
            return false;
         } else {
            ++this.visited;
            if (this.watcher != null) {
               Double paidHere = (Double)this.best.get(step.pos());
               this.watcher.opened(step.pos(), paidHere == null ? (double)0.0F : paidHere);
            }

            if (step.pos().equals(this.goal)) {
               return true;
            } else {
               double distance = Math.sqrt(step.pos().getSquaredDistance(this.goal));
               Set<BlockPos> gone = (Set)this.carved.get(step.pos());
               Set<BlockPos> put = (Set)this.laid.get(step.pos());
               Set<BlockPos> dry = (Set)this.drained.get(step.pos());
               BlockView here = this.view(gone, put, dry);
               if (!Terrain.climbable(this.level, step.pos()) && !Router.underwater(here, step.pos())) {
                  Double стоит = this.поЗемле ? (Double)this.best.get(step.pos()) : null;
                  double ближе = this.поЗемле ? Math.hypot((double)(step.pos().getX() - this.goal.getX()), (double)(step.pos().getZ() - this.goal.getZ())) + 1.0E-6 * (стоит == null ? (double)0.0F : стоит) : distance;
                  if (this.поверху(here, step.pos())) {
                     if (ближе < this.closestDistance) {
                        this.closestDistance = ближе;
                        this.closest = step.pos();
                     }

                     this.aimAt(step.pos(), distance, this.aim, this.aimScore);
                  }

                  if (ближе < this.closestAnyDistance) {
                     this.closestAnyDistance = ближе;
                     this.closestAny = step.pos();
                  }

                  this.aimAt(step.pos(), distance, this.aimAny, this.aimAnyScore);
               }

               if (!this.start.isWithinDistance(step.pos(), (double)512.0F)) {
                  ++this.clipped;
                  return false;
               } else {
                  Moves.Body body = put.size() >= this.body.laying().stock() ? this.spent() : this.body;
                  this.moves.clear();
                  Moves.from(here, step.pos(), body, this.moves);
                  double paid = (Double)this.best.get(step.pos());

                  for(Move move : this.moves) {
                     this.relax(here, gone, put, dry, move, paid);
                  }

                  return false;
               }
            }
         }
      }

      private Moves.Body spent() {
         if (this.spent == null) {
            this.spent = this.body.laying(Moves.Laying.NO);
         }

         return this.spent;
      }

      public void pending(Set<BlockPos> gone, Set<BlockPos> put) {
         this.pending(gone, put, Set.of());
      }

      public void pending(Set<BlockPos> gone, Set<BlockPos> put, Set<BlockPos> dry) {
         this.carved.put(this.start, Set.copyOf(gone));
         this.laid.put(this.start, Set.copyOf(put));
         this.drained.put(this.start, Set.copyOf(dry));
      }

      private BlockView view(Set<BlockPos> gone, Set<BlockPos> put, Set<BlockPos> dry) {
         if (gone.isEmpty() && put.isEmpty() && dry.isEmpty()) {
            return this.level;
         } else {
            BlockState brick = this.body.laying().state();
            return new Carved(this.level, gone, put, brick != null ? brick : Blocks.field_10566.getDefaultState(), dry);
         }
      }

      private void relax(BlockView here, Set<BlockPos> gone, Set<BlockPos> put, Set<BlockPos> dry, Move move, double paid) {
         if (!this.done.contains(move.to())) {
            if (!this.body.laying().careful() || Moves.placed(move) == null || this.heat.body(move.to()) > 3) {
               if (!this.body.laying().careful() || move.kind() != Move.Kind.JUMP && move.kind() != Move.Kind.DROP || put == null || !put.contains(move.from().method_10074())) {
                  if (!this.body.laying().careful() || move.kind() != Move.Kind.JUMP || !this.deepGap(here, move)) {
                     if (this.avoid.isEmpty() || !this.avoid.contains(new Leap(move.from(), move.to()))) {
                        double cost = paid + move.cost() * (this.sticky.contains(move.to()) ? this.stickyOff : (double)1.0F) + this.heat.toll(move.to(), this.body.walkCost()) + this.body.danger().toll(move.to(), this.body.walkCost()) + this.overHeat(move);
                        Double known = (Double)this.best.get(move.to());
                        if (known == null || !(known <= cost)) {
                           Set<BlockPos> after = gone;
                           List<BlockPos> broken;
                           if (move.kind() != Move.Kind.JUMP && move.kind() != Move.Kind.DROP && move.kind() != Move.Kind.DRY_SHAFT) {
                              this.cells.clear();
                              Moves.broken(here, move.from(), move.to(), this.body.height(), this.body.width(), move.kind(), this.cells);
                              broken = this.cells;
                           } else {
                              broken = move.breaks();
                           }

                           if (!broken.isEmpty()) {
                              Set<BlockPos> bigger = new HashSet(gone);

                              for(BlockPos cell : broken) {
                                 bigger.add(cell.toImmutable());
                              }

                              after = bigger;
                           }

                           Set<BlockPos> afterLaid = put;
                           BlockPos brick = Moves.placed(move);
                           if (brick != null) {
                              Set<BlockPos> bigger = new HashSet(put);
                              bigger.add(brick.toImmutable());
                              afterLaid = bigger;
                           }

                           Set<BlockPos> afterDry = dry;
                           if (move.kind() == Move.Kind.DRY_SHAFT) {
                              Set<BlockPos> bigger = new HashSet(afterLaid);
                              bigger.addAll(Moves.shaftWalls(here, move.from()));
                              afterLaid = bigger;
                              Set<BlockPos> drier = new HashSet(dry);
                              drier.add(move.from().toImmutable());
                              drier.add(move.from().up().toImmutable());
                              afterDry = drier;
                           }

                           if (after.isEmpty() && afterLaid.isEmpty() && afterDry.isEmpty() || Terrain.standable(this.view(after, afterLaid, afterDry), move.to(), this.body.height())) {
                              this.best.put(move.to(), cost);
                              this.cameFrom.put(move.to(), move);
                              this.carved.put(move.to(), after);
                              this.laid.put(move.to(), afterLaid);
                              this.drained.put(move.to(), afterDry);
                              this.queue.add(new Step(move.to(), cost + Router.heuristic(move.to(), this.goal, this.body) * this.pull));
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      public String candidates() {
         StringBuilder said = new StringBuilder();

         for(int i = 0; i < Router.GREED.length; ++i) {
            if (this.aim[i] != null) {
               if (said.length() > 0) {
                  said.append(" · ");
               }

               said.append(String.format(Locale.ROOT, "%.1f→%s %.0f", Router.GREED[i], this.aim[i].toShortString(), this.aimScore[i]));
            }
         }

         return said.length() == 0 ? "нет" : said.toString();
      }

      private void aimAt(BlockPos pos, double distance, BlockPos[] aim, double[] aimScore) {
         double paid = (Double)this.best.get(pos);
         double left = distance * this.body.walkCost();

         for(int i = 0; i < Router.GREED.length; ++i) {
            double score = paid + Router.GREED[i] * left;
            if (score < aimScore[i]) {
               aimScore[i] = score;
               aim[i] = pos;
            }
         }

      }

      private boolean поверху(BlockView here, BlockPos pos) {
         BlockView var4 = this.level;
         if (!(var4 instanceof Snapshot снимок)) {
            return true;
         } else {
            if (this.радиусПоверху == -2) {
               this.радиусПоверху = Router.открыто(снимок, this.level, this.goal) == Boolean.FALSE ? 30 : 200;
            }

            long dx = (long)(pos.getX() - this.goal.getX());
            long dz = (long)(pos.getZ() - this.goal.getZ());
            if (dx * dx + dz * dz <= (long)this.радиусПоверху * (long)this.радиусПоверху) {
               return true;
            } else {
               Boolean открыто = Router.открыто(снимок, here, pos);
               return открыто == null || открыто;
            }
         }
      }

      public Route aiming() {
         if (this.reached) {
            return this.route();
         } else {
            for(BlockPos[] концы : new BlockPos[][]{this.aim, this.aimAny}) {
               for(int i = 0; i < Router.GREED.length; ++i) {
                  if (концы[i] != null && !(Math.sqrt(концы[i].getSquaredDistance(this.start)) <= (double)5.0F)) {
                     return Router.build(this.cameFrom, this.start, концы[i], false, this.visited, this.queue.isEmpty(), this.clipped);
                  }
               }
            }

            return new Route(List.of(), false, this.visited, this.queue.isEmpty(), this.clipped);
         }
      }

      public Route route() {
         if (this.start.equals(this.goal)) {
            return Route.NONE;
         } else {
            BlockPos end = this.reached ? this.goal : (this.closest.equals(this.start) ? this.closestAny : this.closest);
            return Router.build(this.cameFrom, this.start, end, this.reached, this.visited, this.queue.isEmpty(), this.clipped);
         }
      }
   }

   private static record Step(BlockPos pos, double estimate) {
   }

   public interface Watcher {
      void opened(BlockPos var1, double var2);
   }
}
