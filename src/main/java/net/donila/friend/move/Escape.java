package net.donila.friend.move;

import net.minecraft.block.Blocks;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

public final class Escape {
   private static final int NODES = 800;
   private static final int RADIUS = 10;

   private Escape() {
   }

   public static Route find(BlockView level, BlockPos start, Moves.Body body, Heat heat) {
      return find(level, start, body, heat, 5);
   }

   public static Route find(BlockView level, BlockPos start, Moves.Body body, Hazard heat, int enough) {
      return find(level, start, body, heat, enough, 10, 800);
   }

   public static Route find(BlockView level, BlockPos start, Moves.Body body, Hazard heat, int enough, int радиус, int клеток) {
      return find(level, start, body, heat, enough, радиус, клеток, Set.of());
   }

   public static Route find(BlockView level, BlockPos start, Moves.Body body, Hazard heat, int enough, int радиус, int клеток, Set<Router.Leap> нельзя) {
      Moves.Body light = new Moves.Body(body.walkCost(), body.stepHeight(), body.height(), false, body.width(), body.honest(), body.airKeep(), Moves.Digging.NO, Moves.Laying.NO, false);
      Set<BlockPos> burning = new HashSet();

      for(BlockPos cell : List.of(start, start.up())) {
         if (Terrain.burning(level, cell) || level.getBlockState(cell).isOf(Blocks.field_10036) || level.getBlockState(cell).isOf(Blocks.field_22089) || Terrain.litCampfire(level.getBlockState(cell))) {
            burning.add(cell.toImmutable());
         }
      }

      if (!burning.isEmpty()) {
         for(BlockPos cell : BlockPos.iterate(start.method_10069(-3, -1, -3), start.method_10069(3, 2, 3))) {
            FluidState fluid = level.getFluidState(cell);
            boolean flowing = fluid.isIn(FluidTags.field_15518) && !fluid.isStill();
            if (flowing || level.getBlockState(cell).isOf(Blocks.field_10036) || level.getBlockState(cell).isOf(Blocks.field_22089)) {
               burning.add(cell.toImmutable());
            }
         }

         level = new Carved(level, burning);
      }

      PriorityQueue<Node> open = new PriorityQueue(Comparator.comparingDouble(Node::cost));
      Map<BlockPos, Double> best = new HashMap();
      List<Move> moves = new ArrayList(16);
      Node first = new Node(start, (double)0.0F, (Node)null, (Move)null);
      open.add(first);
      best.put(start, (double)0.0F);
      int startHeat = heat.body(start);
      Node warmer = null;
      int warmerHeat = startHeat;
      int visited = 0;

      while(!open.isEmpty() && visited < клеток) {
         Node node = (Node)open.poll();
         if (!(node.cost() > (Double)best.get(node.pos()))) {
            ++visited;
            int here = heat.body(node.pos());
            if (node != first && here >= enough) {
               return route(node, visited);
            }

            if (node != first && here > warmerHeat) {
               warmer = node;
               warmerHeat = here;
            }

            moves.clear();
            Moves.from(level, node.pos(), light, moves);

            for(Move move : moves) {
               if (move.kind() != Move.Kind.JUMP && move.kind() != Move.Kind.DROP && (нельзя.isEmpty() || !нельзя.contains(new Router.Leap(move.from(), move.to()))) && start.isWithinDistance(move.to(), (double)радиус)) {
                  double cost = node.cost() + move.cost() + heat.toll(move.to(), light.walkCost());
                  Double known = (Double)best.get(move.to());
                  if (known == null || !(known <= cost)) {
                     best.put(move.to(), cost);
                     open.add(new Node(move.to(), cost, node, move));
                  }
               }
            }
         }
      }

      return warmer == null ? Route.NONE : route(warmer, visited);
   }

   private static Route route(Node end, int visited) {
      List<Move> moves = new ArrayList();

      for(Node node = end; node.move() != null; node = node.parent()) {
         moves.add(node.move());
      }

      Collections.reverse(moves);
      return new Route(moves, true, visited, false, 0);
   }

   private static record Node(BlockPos pos, double cost, Node parent, Move move) {
   }
}
