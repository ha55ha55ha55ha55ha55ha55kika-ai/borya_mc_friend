package net.donila.friend.home;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;

public record HomeZones(List<Зона> зоны) implements CustomPayload {
   public static final CustomPayload.Id<HomeZones> TYPE = new CustomPayload.Id(McFriend.id("home_zones"));
   public static final PacketCodec<PacketByteBuf, HomeZones> CODEC = CustomPayload.codecOf(HomeZones::write, HomeZones::read);

   public static HomeZones из(List<HomeGuess.Оценка> оценки) {
      return из(оценки, (HomeMemory.Дом)null);
   }

   public static HomeZones из(List<HomeGuess.Оценка> оценки, HomeMemory.Дом дом) {
      List<Зона> зоны = new ArrayList();

      for(HomeGuess.Оценка о : оценки) {
         float[] x = new float[о.зона().x().length];
         float[] z = new float[x.length];

         for(int i = 0; i < x.length; ++i) {
            x[i] = (float)о.зона().x()[i];
            z[i] = (float)о.зона().z()[i];
         }

         зоны.add(new Зона(x, z, о.зона().низ(), о.зона().верх(), (float)о.вероятность(), о.улики(), (float[])о.признаки().доли().clone(), о.признаки().природные(), о.признаки().обжито(), дом != null && HomeGuess.внутри(о.зона(), дом.x(), дом.z()) ? дом.ступень().ordinal() : -1));
      }

      return new HomeZones(зоны);
   }

   public CustomPayload.Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   private void write(PacketByteBuf buf) {
      buf.writeVarInt(this.зоны.size());

      for(Зона з : this.зоны) {
         buf.writeVarInt(з.x().length);

         for(int i = 0; i < з.x().length; ++i) {
            buf.method_52941(з.x()[i]);
            buf.method_52941(з.z()[i]);
         }

         buf.writeVarInt(з.низ());
         buf.writeVarInt(з.верх());
         buf.method_52941(з.вероятность());
         buf.writeVarInt(з.улики());

         for(float доля : з.доли()) {
            buf.method_52941(доля);
         }

         buf.method_52941(з.природные());
         buf.method_52941(з.обжито());
         buf.writeVarInt(з.боря() + 1);
      }

   }

   private static HomeZones read(PacketByteBuf buf) {
      int сколько = buf.readVarInt();
      List<Зона> зоны = new ArrayList(сколько);

      for(int k = 0; k < сколько; ++k) {
         int n = buf.readVarInt();
         float[] x = new float[n];
         float[] z = new float[n];

         for(int i = 0; i < n; ++i) {
            x[i] = buf.readFloat();
            z[i] = buf.readFloat();
         }

         int низ = buf.readVarInt();
         int верх = buf.readVarInt();
         float вероятность = buf.readFloat();
         int улики = buf.readVarInt();
         float[] доли = new float[HomeGuess.Материал.values().length];

         for(int i = 0; i < доли.length; ++i) {
            доли[i] = buf.readFloat();
         }

         float природные = buf.readFloat();
         float обжито = buf.readFloat();
         зоны.add(new Зона(x, z, низ, верх, вероятность, улики, доли, природные, обжито, buf.readVarInt() - 1));
      }

      return new HomeZones(зоны);
   }

   public static record Зона(float[] x, float[] z, int низ, int верх, float вероятность, int улики, float[] доли, float природные, float обжито, int боря) {
   }
}
