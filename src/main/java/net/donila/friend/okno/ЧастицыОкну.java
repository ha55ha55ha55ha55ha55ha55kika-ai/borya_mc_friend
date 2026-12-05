package net.donila.friend.okno;

import net.minecraft.network.packet.s2c.play.ParticleS2CPacket;
import net.minecraft.network.packet.s2c.play.WorldEventS2CPacket;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import net.donila.friend.entity.BoryaEntity;

public final class ЧастицыОкну {
   static final double У_БОРИ = (double)30.0F;
   static final double ИГРА_ЧАСТИЦЫ = (double)32.0F;
   static final double ИГРА_СОБЫТИЯ = (double)64.0F;

   private ЧастицыОкну() {
   }

   public static <T extends ParticleEffect> void частицы(ServerWorld мир, T что, double x, double y, double z, int сколько, double dx, double dy, double dz, double скорость) {
      for(ServerPlayerEntity игрок : мир.getPlayers()) {
         if (смотрит(игрок, мир, x, y, z, (double)32.0F)) {
            игрок.networkHandler.sendPacket(new ParticleS2CPacket(что, true, x, y, z, (float)dx, (float)dy, (float)dz, (float)скорость, сколько));
         }
      }

   }

   public static void событие(ServerWorld мир, int вид, BlockPos где, int данные) {
      for(ServerPlayerEntity игрок : мир.getPlayers()) {
         if (смотрит(игрок, мир, (double)где.getX() + (double)0.5F, (double)где.getY() + (double)0.5F, (double)где.getZ() + (double)0.5F, (double)64.0F)) {
            игрок.networkHandler.sendPacket(new WorldEventS2CPacket(вид, где, данные, false));
         }
      }

   }

   private static boolean смотрит(ServerPlayerEntity игрок, ServerWorld мир, double x, double y, double z, double играШлёт) {
      ScreenHandler боря = игрок.currentScreenHandler;
      if (боря instanceof ОкноБори окно) {
         BoryaEntity боря = окно.чей();
         if (боря instanceof BoryaEntity && боря.getWorld() == мир) {
            return боря.squaredDistanceTo(x, y, z) <= (double)900.0F && игрок.squaredDistanceTo(x, y, z) > играШлёт * играШлёт && МирВокругБори.видноБоре(боря, x, y, z);
         }
      }

      return false;
   }
}
