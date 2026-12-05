package net.donila.friend.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.debug.DebugRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.debug.PathReport;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;

@Environment(EnvType.CLIENT)
public final class PathDebugRenderer {
   private static final RenderLayer LINES = RenderLayer.getDebugLineStrip((double)2.5F);
   private static final Map<Integer, PathReport> REPORTS = new HashMap();
   private static boolean enabled = false;

   private PathDebugRenderer() {
   }

   public static void toggle() {
      enabled = !enabled;
   }

   public static boolean isEnabled() {
      return enabled;
   }

   public static void accept(PathReport report) {
      REPORTS.put(report.entityId(), report);
   }

   public static void forget() {
      REPORTS.clear();
   }

   public static void render(WorldRenderContext context) {
      if (enabled && !REPORTS.isEmpty()) {
         MinecraftClient client = MinecraftClient.getInstance();
         MatrixStack stack = context.matrixStack();
         if (client.world != null && stack != null) {
            Vec3d camera = context.camera().getPos();
            VertexConsumerProvider consumers = context.consumers();

            for(Map.Entry<Integer, PathReport> entry : REPORTS.entrySet()) {
               Entity friend = client.world.getEntityById((Integer)entry.getKey());
               if (friend != null) {
                  PathReport report = (PathReport)entry.getValue();
                  stack.push();
                  labels(stack, consumers, report);
                  stack.pop();
                  stack.push();
                  stack.translate(-camera.x, -camera.y, -camera.z);
                  Vec3d from = friend.getPos().add((double)0.0F, 0.6, (double)0.0F);
                  boxes(stack, consumers, report);
                  route(stack, consumers, report, from);
                  attempt(stack, consumers, report, from);
                  stack.pop();
               }
            }

         }
      }
   }

   private static void boxes(MatrixStack stack, VertexConsumerProvider consumers, PathReport report) {
      for(BlockPos pos : report.rejected()) {
         DebugRenderer.drawBox(stack, consumers, (new Box(pos)).expand(0.004), 1.0F, 0.15F, 0.15F, 0.4F);
      }

      for(BlockPos pos : report.queued()) {
         DebugRenderer.drawBox(stack, consumers, (new Box(pos)).expand(0.004), 1.0F, 0.9F, 0.2F, 0.3F);
      }

      if (report.target() != null) {
         DebugRenderer.drawBox(stack, consumers, (new Box(report.target())).expand(0.02), 0.2F, 1.0F, 0.35F, 0.55F);
      }

   }

   private static void route(MatrixStack stack, VertexConsumerProvider consumers, PathReport report, Vec3d from) {
      List<BlockPos> points = report.route();
      if (points.isEmpty()) {
         if (report.target() != null) {
            strip(stack, consumers, List.of(from, Vec3d.ofCenter(report.target())), 0.2F, 1.0F, 0.35F);
         }

      } else {
         List<Vec3d> line = new ArrayList();
         line.add(from);

         for(BlockPos pos : points) {
            line.add(step(pos));
         }

         strip(stack, consumers, line, 0.2F, 1.0F, 0.35F);

         for(int i = 0; i < points.size(); ++i) {
            boolean passed = i < report.nextNode();
            DebugRenderer.drawBox(stack, consumers, box((BlockPos)points.get(i)), 0.2F, 1.0F, 0.35F, passed ? 0.15F : 0.45F);
         }

      }
   }

   private static void attempt(MatrixStack stack, VertexConsumerProvider consumers, PathReport report, Vec3d from) {
      List<BlockPos> points = report.attempt();
      if (!points.isEmpty()) {
         List<Vec3d> line = new ArrayList();
         line.add(from);

         for(BlockPos pos : points) {
            line.add(step(pos));
         }

         strip(stack, consumers, line, 1.0F, 0.45F, 0.05F);
         DebugRenderer.drawBox(stack, consumers, box((BlockPos)points.get(points.size() - 1)).contract(0.28), 1.0F, 0.25F, 0.05F, 0.85F);
      }
   }

   private static Vec3d step(BlockPos pos) {
      return new Vec3d((double)pos.getX() + (double)0.5F, (double)pos.getY() + 0.15, (double)pos.getZ() + (double)0.5F);
   }

   private static Box box(BlockPos pos) {
      return new Box((double)pos.getX() + (double)0.25F, (double)pos.getY() + 0.02, (double)pos.getZ() + (double)0.25F, (double)pos.getX() + (double)0.75F, (double)pos.getY() + 0.1, (double)pos.getZ() + (double)0.75F);
   }

   private static void strip(MatrixStack stack, VertexConsumerProvider consumers, List<Vec3d> points, float r, float g, float b) {
      if (points.size() >= 2) {
         VertexConsumer lines = consumers.getBuffer(LINES);
         MatrixStack.Entry pose = stack.peek();

         for(int i = 0; i < points.size(); ++i) {
            Vec3d point = (Vec3d)points.get(i);
            Vec3d next = (Vec3d)points.get(Math.min(i + 1, points.size() - 1));
            Vec3d normal = next.subtract(point);
            normal = normal.lengthSquared() < 1.0E-6 ? new Vec3d((double)0.0F, (double)1.0F, (double)0.0F) : normal.normalize();
            lines.vertex(pose, (float)point.x, (float)point.y, (float)point.z).color(r, g, b, 0.9F).normal(pose, (float)normal.x, (float)normal.y, (float)normal.z);
         }

         if (consumers instanceof VertexConsumerProvider.Immediate) {
            VertexConsumerProvider.Immediate source = (VertexConsumerProvider.Immediate)consumers;
            source.draw(LINES);
         }

      }
   }

   private static void labels(MatrixStack stack, VertexConsumerProvider consumers, PathReport report) {
      if (report.target() != null) {
         text(stack, consumers, "ЦЕЛЬ", report.target(), -13369515);
      }

      for(BlockPos pos : report.rejected()) {
         text(stack, consumers, "НЕТ ПУТИ", pos, -48060);
      }

      for(BlockPos pos : report.queued()) {
         text(stack, consumers, "в очереди", pos, -8909);
      }

   }

   private static void text(MatrixStack stack, VertexConsumerProvider consumers, String label, BlockPos pos, int color) {
      DebugRenderer.drawString(stack, consumers, label, (double)pos.getX() + (double)0.5F, (double)pos.getY() + 1.1, (double)pos.getZ() + (double)0.5F, color);
   }
}
