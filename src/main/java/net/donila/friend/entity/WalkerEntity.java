package net.donila.friend.entity;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ButtonBlock;
import net.minecraft.block.CobwebBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.LeverBlock;
import net.minecraft.block.PowderSnowBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.SweetBerryBushBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.control.MoveControl;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction.Axis;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.debug.TickMeter;
import net.donila.friend.diary.Where;
import net.donila.friend.drop.Drops;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.mind.Settings;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Campfires;
import net.donila.friend.move.Danger;
import net.donila.friend.move.Escape;
import net.donila.friend.move.Flood;
import net.donila.friend.move.Hazard;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Route;
import net.donila.friend.move.Router;
import net.donila.friend.move.Snapshot;
import net.donila.friend.move.Surface;
import net.donila.friend.move.Terrain;
import net.donila.friend.move.Thinker;
import net.donila.friend.move.Tools;
import net.donila.friend.task.Кирка;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import org.slf4j.Logger;

public class WalkerEntity extends PathAwareEntity {
   private static final double SPEED_FACTOR = 2.158;
   public static final double SPRINT_FACTOR = 1.3;
   public static final double RUN_SPEED = 0.3606;
   public static final double DEFAULT_SPEED = 0.27738461538461534;
   public static final double WALK_SPEED = 0.3163;
   private boolean running;
   private static final double ARRIVED = 0.45;
   private static final int STUCK_TICKS = 40;
   private static final double BRAKE_FROM = 0.9;
   private static final double MIN_APPROACH = (double)0.5F;
   private static final double ASCEND_REACH = 1.4;
   private static final double STILL_BELOW = 0.3;
   private static final int SEARCH_COOLDOWN = 10;
   private static final int MAX_FRUITLESS = 3;
   private static final int MAX_FRUITLESS_AIMED = 12;
   private BlockPos goal;
   private BlockPos выходНаверх;
   private boolean выходИщу;
   private boolean наверхПоход;
   private boolean наверхЗаказ;
   private boolean выходаНет;
   private Route route;
   private int step;
   private int stuck;
   private BlockPos opened;
   private boolean закрыватьЗаСобой;
   private boolean дверьДела;
   private BlockPos toPress;
   private int turning;
   private static final int TURN_TICKS = 6;
   private double closest;
   private int fruitless;
   private int sinceSearch;
   private static final double SUNK = 0.3;
   private static final float TILT_EASE = 0.25F;
   public static boolean tracing;
   private int traced;
   private BlockPos digging;
   private double digProgress;
   private int sinceSwing;
   private final List<BlockPos> breaking;
   private int sinceReport;
   public static final double STEP_HEIGHT = 0.6;
   private final SimpleInventory bag;
   private static final int BAG_SLOTS = 27;
   private boolean held;
   private Mode mode;
   private boolean кЦелиЗаказ;
   private boolean наверхКЦели;
   private boolean точно;
   private int ногиВелиТик;
   private final Счёт счёт;
   private int копалДеломВ;
   private static final double RUN_FROM = (double)10.0F;
   private static final double DETOUR_LIMIT = (double)2.0F;
   private long ближеТик;
   private boolean обычныйПусто;
   protected static final long ДОЛГО_НЕ_БЛИЖЕ = 3600L;
   private boolean обычныйИсчерпан;
   private boolean стартОтНог;
   private boolean наверхПотом;
   public static volatile boolean ПОСЛЕ_ПЕРЕНОСА_ИДЁТ = true;
   private BlockPos standInSaid;
   private int задержкаПоиска;
   private int ответНеРаньше;
   private int rejoinAt;
   private Move missed;
   private final Map<Router.Leap, Tally> failures;
   private static final int FAILS_TO_BAN = 3;
   private static final long BAN_TICKS = 1200L;
   private static final double REJOIN_REACH = (double)8.0F;
   private static final int СДВИНУЛО_ХОДОВ = 8;
   private Thinker thinking;
   private boolean thinkingRun;
   private String thinkingWhy;
   private boolean thinkingTrial;
   private boolean thinkingKeep;
   private BlockPos thinkingFrom;
   private BlockPos thinkingGoal;
   private Route next;
   private static final double AIM_MS = (double)300.0F;
   private static final int AIM_TICKS = 2;
   private static final int REFRESH_LOG_EVERY = 20;
   private int quietRefresh;
   private static final double AHEAD_MS = (double)2000.0F;
   private UUID orderedBy;
   private float searchMillis;
   private int searchCells;
   private int searchesTotal;
   private double searchMillisTotal;
   private int ждуЗапасС;
   private static final int ЖДУ_ЗАПАС = 10;
   private int грёбТик;
   private static final int SWIM_DEPTH = 2;
   private boolean wasAfloat;
   private float swimPitch;
   private BlockPos закрытьИз;
   private int отходитТиков;
   private Vec3d отходитКуда;
   private static final int ОТХОДИТЬ = 20;
   private static final double ОТОШЁЛ = 1.3;
   private static final double ДВЕРЬ_ЗАБЫТЬ = (double)8.0F;
   private String ярлык;
   private int выбираюсь;
   private int полегку;
   private BlockPos выход;
   private long некудаКогда;
   private int пережидаю;
   private static final int ПЕРЕЖДАТЬ = 40;
   private static final int ПОЛЕГКУ = 30;
   private static final int ПОЛЕГКУ_ВЯЗКО = 100;
   private static final int SWING_TICKS = 6;
   private static final double REACH = 3.2;
   private boolean laying;
   private int layRest;
   private static final double ТОНКО = 0.3;
   private static final double СНЕСЛО = 1.3;
   private static final double МЕЛКО_ГАЗ = 0.57;
   private static final double DUCK_ROOM = 0.05;
   private static final double DUCK_SPEED = 0.08;
   public static final Map<UUID, Predicate<Move>> постоятьНаСтенде = new ConcurrentHashMap();
   private boolean стоитСейчас;
   private int стоялТиков;
   private static final double SLIPPERY = 0.61;
   private static final int GLIDE_LOOK = 8;
   private static final double GLIDE_REACH = (double)5.0F;
   private static final double SHARP_TURN = (double)60.0F;
   private static final double SOFT_TURN = (double)25.0F;
   private static final double SHARP_SPEED = 0.03;
   private static final double SOFT_SPEED = 0.1;
   private static final int HEAT_EVERY = 4;
   private static final int HEAT_AHEAD = 6;
   private static final int HEAT_REPLAN = 20;
   private Heat heat;
   private int heatAge;
   private boolean fleeing;
   private BlockPos resumeGoal;
   private UUID resumeOwner;
   private long heatReplanAt;
   private BlockPos heatReplanCell;
   private boolean heatSameSaid;
   private static final int HEAT_SAME = 200;
   public static int обходовОгня;
   private long nowhereAt;
   private Flood flood;
   private int floodAge;
   private static final int БЕРЕГ_БЛОКОВ = 40;
   private static final int БЕРЕГ_КЛЕТОК = 6000;
   private long берегИскатьВ;
   private static final double ИЗ_ВОДЫ_ОТ_ЗЛЫХ = (double)8.0F;
   public static volatile int СПОСОБ_ЗЛЫЕ = 6;
   private static final double ТРЕВОГА = (double)10.0F;
   private static final double ОТБЕГ_БЛИЖЕ = (double)10.0F;
   private static final double ВПЛОТНУЮ_6 = (double)6.0F;
   private static final int ЗАПАС_ХОДОВ = 3;
   private static final double РЕЗАТЬ_НЕ_БЛИЖЕ = (double)14.0F;
   private double злойДо;
   private int злойДоТик;
   private static final int УГРОЗА_КАЖДЫЕ = 5;
   private static final double КРУГ_ВЫХОД = (double)20.0F;
   private static final double ВПЛОТНУЮ = (double)8.0F;
   private static final int ОТБЕГ_ДО = 22;
   private static final int ОТБЕГ_БЛОКОВ = 26;
   private static final int ОТБЕГ_КЛЕТОК = 2500;
   private static final int ОБЪЕЗД_НЕ_ЧАЩЕ = 10;
   private static final int ОБЪЕЗД_У_ЦЕЛИ_НЕ_ЧАЩЕ = 60;
   private static final int ОТБЕГ_НЕ_ЧАЩЕ = 20;
   private boolean объездИдёт;
   private boolean объездДоСвоей;
   private List<Move> объездХвост;
   private boolean объездДошёлБы;
   private long объездВ;
   private long отбегВ;
   private boolean сменаНаХоду;
   private List<Move> своя;
   private boolean свояДошла;
   private boolean ждуСвою;
   public int объездов;
   public int отбегов;
   private static final double JUMP_VELOCITY = 0.42;
   private static final double STRAIGHT_ON = 0.7;
   private static final double MIN_LEAP = 0.15;
   private static final int MAX_AIR = 40;
   private static final double ALIGN = 0.15;
   private static final double CENTER_PULL = (double)0.5F;
   private static final double CENTER_PACE = 0.2;
   private static final double FOOTHOLD = 0.1;
   private static final double LEAP_MARGIN = 0.9;
   private boolean leaping;
   private int airTicks;
   private boolean leftGround;
   private boolean crashed;
   private double launchSpeed;
   private boolean braking;
   private double leapX;
   private double leapZ;
   private BlockPos пузырь;
   private static final int ВОЗДУХ_ДОЛЯ = 3;
   private static final double ВНИЗ_ЗА_ТИК = 0.19;
   private static final double ВВЕРХ_ЗА_ТИК = 0.15;
   private static final int МАРШРУТ_ВПЕРЁД = 40;
   private static final int ХОД_ТИКОВ = 10;
   private static final int ВОЗДУХ_ЗАПАС = 30;
   private static final int ВОЗДУХ_ПОЛОСА = 20;
   private static final int ВОДА_ДАЛЬ = 64;
   private static final int НЕ_ДОПЛЫТЬ = 1000000;
   private static final int УПЁРСЯ_ТИКОВ = 20;
   private static final int УПЁРСЯ_ЖДАТЬ = 200;
   private boolean ныряю;
   private static final double ГЛАЗА_ПОД_ДВЕРЬЮ = 1.9;
   private int пузырьМокро;
   private static final int ПУЗЫРЬ_МОКРО = 20;
   private boolean доПолного;
   private double всплылY;
   private int всплылТиков;
   private long вверхЗакрыто;
   private final ArrayDeque<BlockPos> своиДвери;
   private BlockPos шахтаГде;
   private int шахтаШаг;
   private int шахтаПауза;

   public static double ticksPerBlock(double attribute) {
      return attribute < 1.0E-6 ? Double.MAX_VALUE : (double)1.0F / (2.158 * attribute * attribute);
   }

   public void закрыватьЗаСобой(boolean надо) {
      this.закрыватьЗаСобой = надо;
   }

   public WalkerEntity(EntityType<? extends WalkerEntity> type, World level) {
      super(type, level);
      this.route = Route.NONE;
      this.breaking = new ArrayList(4);
      this.bag = (SimpleInventory)(this instanceof BoryaEntity ? new МешокБори() : new SimpleInventory(27));
      this.mode = WalkerEntity.Mode.FULL;
      this.ногиВелиТик = Integer.MIN_VALUE;
      this.счёт = new Счёт();
      this.копалДеломВ = -100;
      this.rejoinAt = -1;
      this.failures = new HashMap();
      this.thinkingWhy = "";
      this.next = Route.NONE;
      this.ждуЗапасС = -1;
      this.грёбТик = -1000;
      this.ярлык = "";
      this.некудаКогда = -1000L;
      this.пережидаю = -1;
      this.heat = Heat.NONE;
      this.heatAge = 4;
      this.heatReplanAt = -1000000L;
      this.nowhereAt = -1000000L;
      this.flood = Flood.NONE;
      this.floodAge = 4;
      this.злойДо = Double.MAX_VALUE;
      this.злойДоТик = -1000000;
      this.объездХвост = List.of();
      this.объездВ = -1000000L;
      this.отбегВ = -1000000L;
      this.своя = List.of();
      this.своиДвери = new ArrayDeque();
      this.moveControl = new Steering(this);
      this.jumpControl = new Hop(this);
   }

   public static DefaultAttributeContainer.Builder createAttributes() {
      return PathAwareEntity.createMobAttributes().add(EntityAttributes.field_23716, (double)20.0F).add(EntityAttributes.field_23719, 0.27738461538461534).add(EntityAttributes.field_47761, 0.6).add(EntityAttributes.field_51581).add(EntityAttributes.field_49076);
   }

   protected void initGoals() {
      this.getNavigation().setCanSwim(true);
   }

   public void readCustomDataFromNbt(NbtCompound tag) {
      super.readCustomDataFromNbt(tag);
      this.applyDefaultSpeed();
      this.readBag(tag);
      if (tag.contains("Режим")) {
         this.mode = tag.getBoolean("Режим") ? WalkerEntity.Mode.DIRECTION : WalkerEntity.Mode.FULL;
      }

   }

   public void writeCustomDataToNbt(NbtCompound tag) {
      super.writeCustomDataToNbt(tag);
      this.writeBag(tag);
      tag.putBoolean("Режим", this.mode == WalkerEntity.Mode.DIRECTION);
   }

   public Inventory bag() {
      return this.bag;
   }

   public int howMany(Item what) {
      int found = this.getMainHandStack().isOf(what) ? this.getMainHandStack().getCount() : 0;

      for(int slot = 0; slot < this.bag.size(); ++slot) {
         ItemStack stack = this.bag.getStack(slot);
         if (stack.isOf(what)) {
            found += stack.getCount();
         }
      }

      return found;
   }

   public ItemStack stow(ItemStack stack) {
      return this.bag.addStack(stack);
   }

   private void writeBag(NbtCompound tag) {
      NbtList list = new NbtList();

      for(int slot = 0; slot < this.bag.size(); ++slot) {
         ItemStack stack = this.bag.getStack(slot);
         if (!stack.isEmpty()) {
            NbtCompound one = new NbtCompound();
            one.putByte("Место", (byte)slot);
            list.add(stack.encode(this.getRegistryManager(), one));
         }
      }

      tag.put("Мешок", list);
   }

   private void readBag(NbtCompound tag) {
      this.bag.clear();
      NbtList list = tag.getList("Мешок", 10);

      for(int i = 0; i < list.size(); ++i) {
         NbtCompound one = list.getCompound(i);
         int slot = one.getByte("Место") & 255;
         if (slot < this.bag.size()) {
            ItemStack.fromNbt(this.getRegistryManager(), one).ifPresent((stack) -> this.bag.setStack(slot, stack));
         }
      }

   }

   private void openBag(PlayerEntity player) {
      if (player instanceof ServerPlayerEntity) {
         player.openHandledScreen(new NamedScreenHandlerFactory() {
            public Text getDisplayName() {
               return Text.literal("Мешок Ходока");
            }

            public ScreenHandler createMenu(int id, PlayerInventory theirs, PlayerEntity who) {
               return new GenericContainerScreenHandler(ScreenHandlerType.field_17326, id, theirs, WalkerEntity.this.bag, 3) {
                  // $FF: synthetic field
                  final <undefinedtype> this$1;

                  {
                     super(arg0, arg1, arg2, arg3, arg4);
                     this.this$1 = this$1;
                  }

                  public void onClosed(PlayerEntity who) {
                     super.onClosed(who);
                     if (this.this$1.this$0.goal != null) {
                        McFriend.LOGGER.info(this.this$1.this$0.ярлык() + "Ходок: в мешке что-то поменяли — пересчитываю");
                        this.this$1.this$0.replan();
                     }

                  }
               };
            }
         });
      }
   }

   protected boolean тихоИдёт() {
      return false;
   }

   public void applyDefaultSpeed() {
      this.applySpeed(true);
   }

   private void applySpeed(boolean loud) {
      boolean run = this.running && !this.held && !this.тихоИдёт();
      this.setSprinting(run);
      double base = run ? 0.27738461538461534 : 0.3163;
      EntityAttributeInstance attribute = this.getAttributeInstance(EntityAttributes.field_23719);
      if (attribute != null) {
         if (!(Math.abs(attribute.getBaseValue() - base) < 1.0E-6)) {
            double effective = run ? 0.3606 : 0.3163;
            if (loud) {
               Logger var10000 = McFriend.LOGGER;
               String var10001 = this.ярлык();
               var10000.info(var10001 + "Ходок: {} — база {}, действует {}, {} бл/тик, {} тиков на блок", new Object[]{run ? "БЕГОМ" : "ШАГОМ", String.format("%.4f", base), String.format("%.4f", effective), String.format("%.4f", (double)1.0F / ticksPerBlock(effective)), String.format("%.2f", ticksPerBlock(effective))});
            }

            attribute.setBaseValue(base);
         }
      }
   }

   private void hold(Move move) {
      Move next = this.step + 1 < this.route.size() ? this.route.move(this.step + 1) : null;
      boolean runUp = leaps(move) || leaps(next);
      this.hold(!runUp && (tricky(move) || tricky(next) || this.icy(move) || this.icy(next)));
   }

   private boolean icy(Move move) {
      return move != null && (this.slippery(move.from()) || this.slippery(move.to()));
   }

   private boolean slippery(BlockPos feet) {
      return Terrain.slippery(this.getWorld(), feet);
   }

   private void hold(boolean want) {
      if (this.held != want) {
         this.held = want;
         this.applySpeed(false);
      }
   }

   private static boolean tricky(Move move) {
      if (move == null) {
         return false;
      } else {
         boolean var10000;
         switch (move.kind()) {
            case JUMP:
            case DROP:
               var10000 = false;
               break;
            case ASCEND:
            case DIG:
            case BRIDGE:
            case PILLAR:
            case STEP_OUT:
            case DRY_SHAFT:
               var10000 = true;
               break;
            default:
               var10000 = !move.breaks().isEmpty();
         }

         return var10000;
      }
   }

   private static boolean leaps(Move move) {
      return move != null && (move.kind() == Move.Kind.JUMP || move.kind() == Move.Kind.DROP);
   }

   public boolean canImmediatelyDespawn(double distance) {
      return false;
   }

   public Mode mode() {
      return this.mode;
   }

   public Mode flipMode() {
      this.mode = this.mode == WalkerEntity.Mode.FULL ? WalkerEntity.Mode.DIRECTION : WalkerEntity.Mode.FULL;
      if (this.goal != null) {
         this.replan();
      }

      return this.mode;
   }

   public boolean sendTo(BlockPos destination) {
      return this.sendTo(destination, (PlayerEntity)null);
   }

   public boolean sendTo(BlockPos destination, PlayerEntity owner) {
      if (!this.getWorld().isClient && !this.точно) {
         destination = Terrain.footing(this.getWorld(), destination, this.body().height());
      }

      if (owner == null && !this.getWorld().isClient) {
         destination = this.cooler(destination);
      }

      this.goal = destination;
      this.выходНаверх = null;
      this.выходаНет = false;
      this.наверхПоход = this.наверхЗаказ;
      this.наверхКЦели = this.кЦелиЗаказ;
      this.closest = Double.MAX_VALUE;
      this.fruitless = 0;
      this.ближеТик = this.getWorld().getTime();
      this.обычныйПусто = false;
      this.sinceSearch = 10;
      this.orderedBy = owner == null ? null : owner.getUuid();
      return this.replan();
   }

   public boolean выбратьсяНаверх() {
      BlockPos тут = this.getBlockPos();
      World level = this.getWorld();
      BlockPos верх = new BlockPos(тут.getX(), level.getTopY(net.minecraft.world.Heightmap.Type.field_13203, тут.getX(), тут.getZ()), тут.getZ());
      this.наверхЗаказ = true;

      boolean var12;
      try {
         if (подЗемлёй(level, тут) || выбрался(level, тут)) {
            boolean var11 = this.sendTo(верх);
            return var11;
         }

         int край = Integer.MAX_VALUE;

         for(Direction d : net.minecraft.util.math.Direction.Type.field_11062) {
            BlockPos к = тут.method_10093(d);
            край = Math.min(край, level.getTopY(net.minecraft.world.Heightmap.Type.field_13203, к.getX(), к.getZ()));
         }

         var12 = this.sendToExact(new BlockPos(тут.getX(), край, тут.getZ()));
      } finally {
         this.наверхЗаказ = false;
      }

      return var12;
   }

   public boolean выбратьсяНаверх(BlockPos край) {
      this.наверхЗаказ = true;
      this.кЦелиЗаказ = true;

      boolean var2;
      try {
         var2 = this.sendTo(край);
      } finally {
         this.наверхЗаказ = false;
         this.кЦелиЗаказ = false;
      }

      return var2;
   }

   public boolean перецелиться(BlockPos destination, boolean точно) {
      if (!this.getWorld().isClient && this.goal != null && this.выбираюсь <= 0 && !this.fleeing && !this.наверхПоход) {
         BlockPos куда = точно ? destination : Terrain.footing(this.getWorld(), destination, this.body().height());
         куда = this.cooler(куда);
         BlockPos тут = this.getBlockPos();
         long dx = (long)(тут.getX() - куда.getX());
         long dz = (long)(тут.getZ() - куда.getZ());
         if (this.выходНаверх != null && dx * dx + dz * dz > 40000L && this.подЗемлёй(тут)) {
            this.goal = куда;
            return true;
         } else if (this.thinking == null || !this.route.isEmpty() && this.step < this.route.size()) {
            if (!this.route.isEmpty() && this.step < this.route.size()) {
               if (!this.route.reached() && !this.route.exhausted()) {
                  this.goal = куда;
                  this.closest = Double.MAX_VALUE;
                  this.fruitless = 0;
                  this.ближеТик = this.getWorld().getTime();
                  return true;
               } else {
                  this.goal = куда;
                  this.выходНаверх = null;
                  this.выходаНет = false;
                  this.closest = Double.MAX_VALUE;
                  this.fruitless = 0;
                  this.ближеТик = this.getWorld().getTime();
                  this.next = Route.NONE;
                  int по = this.step + 1;
                  this.route = new Route(List.copyOf(this.route.moves().subList(0, Math.min(по, this.route.size()))), false, this.route.visited(), false, this.route.clipped());
                  McFriend.LOGGER.info(this.ярлык() + "Ходок: перецелился на ходу — {}, доделываю ход {} из {}, новую дорогу считаю от {}", new Object[]{куда.toShortString(), this.step + 1, this.route.size(), this.route.target(this.route.size() - 1).toShortString()});
                  this.begin(this.runsNow(), "перецелился", false, true);
                  return true;
               }
            } else {
               return false;
            }
         } else {
            this.goal = куда;
            this.closest = Double.MAX_VALUE;
            this.fruitless = 0;
            this.ближеТик = this.getWorld().getTime();
            return true;
         }
      } else {
         return false;
      }
   }

   public boolean sendToExact(BlockPos destination) {
      this.точно = true;

      boolean var2;
      try {
         var2 = this.sendTo(destination, (PlayerEntity)null);
      } finally {
         this.точно = false;
      }

      return var2;
   }

   public void ходом(float вперёд, float вбок, double скорость) {
      MoveControl var6 = this.moveControl;
      if (var6 instanceof Steering руль) {
         руль.ходом(вперёд, вбок, скорость);
      }

   }

   public void stop() {
      this.goal = null;
      this.выходНаверх = null;
      this.наверхПоход = false;
      this.наверхКЦели = false;
      this.leaping = false;
      this.stopDigging();
      if (this.thinking != null) {
         this.thinking.drop();
         this.thinking = null;
      }

      this.rejoinAt = -1;
      this.сменуДорогиСбросить();
      this.next = Route.NONE;
      this.ждуЗапасС = -1;
      this.route = Route.NONE;
      this.step = 0;
      this.getNavigation().stop();
      this.running = false;
      this.applyDefaultSpeed();
   }

   public Route getRoute() {
      return this.route;
   }

   public boolean ищетДорогу() {
      return this.thinking != null;
   }

   public BlockPos цельХода() {
      return this.goal;
   }

   public boolean вПрыжке() {
      return this.leaping;
   }

   public int тиковВВоздухе() {
      return this.airTicks;
   }

   public int ходМаршрута() {
      return this.step;
   }

   public boolean бегом() {
      return this.running;
   }

   public boolean ногиВедутТело() {
      return this.ногиВелиТик >= this.age - 1;
   }

   protected void дорогиНет(BlockPos куда) {
   }

   public Счёт счёт() {
      return this.счёт;
   }

   public boolean копаетСейчас() {
      return !this.breaking.isEmpty() || this.age - this.копалДеломВ <= 1;
   }

   public void копаетДелом() {
      this.копалДеломВ = this.age;
   }

   public boolean кладётСейчас() {
      return this.laying;
   }

   public int getStep() {
      return this.step;
   }

   public static Moves.Body defaultBody() {
      return defaultBody(false);
   }

   public static Moves.Body defaultBody(boolean run) {
      double attribute = run ? 0.3606 : 0.3163;
      EntityDimensions size = ModEntities.WALKER.getDimensions();
      Moves.Body тело = (new Moves.Body(ticksPerBlock(attribute), 0.6, (double)size.comp_2186(), false, (double)size.comp_2185(), run ? 1.1385 : 0.818)).honestly();
      return run ? тело.hopping() : тело;
   }

   public Moves.Body body(boolean run) {
      return this.body(run ? 0.3606 : 0.3163, run);
   }

   private Moves.Body body(double attribute, boolean run) {
      Moves.Body тело = (new Moves.Body(ticksPerBlock(attribute), this.getAttributeValue(EntityAttributes.field_47761), (double)this.getHeight(), true, (double)this.getWidth(), run ? 1.1385 : 0.818)).honestly().digging(this.digs()).laying(this.bricks());
      return run ? тело.hopping() : тело;
   }

   private Moves.Laying bricks() {
      if (!this.стелитьВообще()) {
         return Moves.Laying.NO;
      } else {
         ItemStack found = this.brick();
         return found.isEmpty() ? Moves.Laying.NO : new Moves.Laying(true, found, ((BlockItem)found.getItem()).getBlock().getDefaultState(), this.кирпичей(found));
      }
   }

   protected boolean стелитьВообще() {
      return Settings.get().lay;
   }

   protected boolean кирпич(ItemStack stack) {
      return Moves.canLayWith(stack);
   }

   protected int кирпичей(ItemStack found) {
      return this.howMany(found.getItem());
   }

   protected void положил(BlockPos cell) {
   }

   public void инструментДля(BlockState state) {
      this.takeBestFor(state);
   }

   public void подобрать(BlockPos cell) {
      this.pickUp(cell);
   }

   private ItemStack brick() {
      if (this.кирпич(this.getMainHandStack())) {
         return this.getMainHandStack();
      } else {
         МешокБори мешок;
         label51: {
            SimpleInventory var3 = this.bag;
            if (var3 instanceof МешокБори) {
               мешок = (МешокБори)var3;
               if (!(this instanceof BoryaEntity)) {
                  break label51;
               }

               BoryaEntity боря = (BoryaEntity)this;
               if (!боря.ordered()) {
                  break label51;
               }
            }

            for(int slot = 0; slot < this.bag.size(); ++slot) {
               ItemStack stack = this.bag.getStack(slot);
               if (this.кирпич(stack)) {
                  return stack;
               }
            }

            return ItemStack.EMPTY;
         }

         мешок.дополнитьБлоки();

         for(int slot : МешокБори.БЛОКИ) {
            if (this.кирпич(this.bag.getStack(slot))) {
               return this.bag.getStack(slot);
            }
         }

         return ItemStack.EMPTY;
      }
   }

   private Moves.Digging digs() {
      double efficiency = Breaking.mining(this);
      ItemStack hand = this.getMainHandStack();
      return new Moves.Digging(true, hand, efficiency, Breaking.haste(this), Tools.of(hand, this.bag, efficiency, (s) -> !this.неПоСилам(s)));
   }

   private boolean неПоСилам(ItemStack s) {
      if (!(this instanceof BoryaEntity боря)) {
         return false;
      } else {
         return МешокБори.лопатаНеПоСилам(s) || КиркаХозяйки.спрятана(s) || s.isIn(ItemTags.field_42614) && (!МешокБори.поСилам(s) || !КиркаХозяйки.она(s) && Кирка.хозяйкинаВДеле(боря));
      }
   }

   private void takeBestFor(BlockState state) {
      double efficiency = Breaking.mining(this);
      ItemStack held = this.getMainHandStack();
      boolean heldBanned = this.неПоСилам(held);
      double cheapest = Breaking.perHardness(state, heldBanned ? ItemStack.EMPTY : held, efficiency, (double)1.0F, true);
      boolean добыча = Breaking.сДобычей(state, heldBanned ? ItemStack.EMPTY : held);
      int take = -1;

      for(int slot = 0; slot < this.bag.size(); ++slot) {
         ItemStack stack = this.bag.getStack(slot);
         if (!stack.isEmpty() && !this.неПоСилам(stack)) {
            double price = Breaking.perHardness(state, stack, efficiency, (double)1.0F, true);
            boolean сДобычей = Breaking.сДобычей(state, stack);
            if (Breaking.лучшеДляДобычи(сДобычей, price, добыча, cheapest)) {
               cheapest = price;
               take = slot;
               добыча = сДобычей;
            }
         }
      }

      if (take < 0) {
         if (heldBanned) {
            this.setStackInHand(Hand.field_5808, this.bag.addStack(held));
         }

      } else {
         ItemStack tool = this.bag.getStack(take);
         this.bag.setStack(take, held);
         this.setStackInHand(Hand.field_5808, tool);
         this.setEquipmentDropChance(EquipmentSlot.field_6173, 2.0F);
         McFriend.LOGGER.info(this.ярлык() + "Ходок: беру {} под {}", tool.getName().getString(), state.getBlock().getName().getString());
      }
   }

   protected void dropEquipment(ServerWorld level, DamageSource cause, boolean playerKill) {
      super.dropEquipment(level, cause, playerKill);

      for(int slot = 0; slot < this.bag.size(); ++slot) {
         ItemStack stack = this.bag.getStack(slot);
         if (!stack.isEmpty()) {
            this.dropStack(stack);
         }
      }

      this.bag.clear();
   }

   private void pickUp(BlockPos cell) {
      Drops.gather(this, (new Box(cell)).expand((double)0.5F), this::stow, (лежит) -> !(лежит.getOwner() instanceof PlayerEntity));
   }

   protected ActionResult interactMob(PlayerEntity player, Hand hand) {
      if (this.getWorld().isClient) {
         return ActionResult.field_5812;
      } else if (player.isSneaking()) {
         this.openBag(player);
         return ActionResult.field_5812;
      } else {
         ItemStack offered = player.getStackInHand(hand);
         ItemStack held = this.getMainHandStack();
         if (offered.isEmpty() && held.isEmpty()) {
            return ActionResult.field_5811;
         } else {
            this.setStackInHand(Hand.field_5808, offered.isEmpty() ? ItemStack.EMPTY : offered.split(1));
            this.setEquipmentDropChance(EquipmentSlot.field_6173, 2.0F);
            if (!held.isEmpty()) {
               player.getInventory().offerOrDrop(held);
            }

            ItemStack now = this.getMainHandStack();
            String var10001 = now.isEmpty() ? "ничего" : now.getName().getString();
            player.sendMessage(Text.literal("[Ходок взял: " + var10001 + "]"), true);
            if (!now.isEmpty()) {
               this.given(player, now);
            }

            if (this.goal != null) {
               this.replan();
            }

            return ActionResult.field_5812;
         }
      }
   }

   protected void given(PlayerEntity who, ItemStack what) {
   }

   public Moves.Body body() {
      return this.body(this.getAttributeValue(EntityAttributes.field_23719), this.isSprinting());
   }

   public static boolean runsFrom(double straight) {
      return straight > (double)10.0F;
   }

   protected boolean runsNow() {
      return runsFrom(this.away());
   }

   protected boolean tryHarder(String why) {
      return false;
   }

   protected boolean послеПоследней() {
      return false;
   }

   protected boolean давноНеБлиже() {
      return this.getWorld().getTime() - this.ближеТик > 3600L;
   }

   protected boolean обычныйПусто() {
      return this.обычныйПусто;
   }

   protected boolean обычныйИсчерпан() {
      return this.обычныйИсчерпан;
   }

   protected long ближеТик() {
      return this.ближеТик;
   }

   protected boolean mayRunInstead() {
      return true;
   }

   protected final void наШаг(String why) {
      if (this.running && this.goal != null && !this.fleeing && !this.leaping && !this.laying && this.breaking.isEmpty() && this.isOnGround() && this.rejoinAt < 0) {
         McFriend.LOGGER.info(this.ярлык() + "Ходок: НА ШАГ — {}", why);
         this.begin(false, why, false);
      }
   }

   protected boolean mustReach() {
      return false;
   }

   public static boolean walkFits(Route route, double straight, Moves.Body walking) {
      return route != null && route.reached() && route.cost() <= straight * walking.walkCost() * (double)2.0F;
   }

   private boolean replan() {
      if (this.goal == null) {
         return false;
      } else {
         if (this.runsNow()) {
            this.begin(true, "далеко", false);
         } else {
            this.begin(false, "близко", true);
         }

         return true;
      }
   }

   private void begin(boolean run, String why, boolean trial) {
      this.begin(run, why, trial, false);
   }

   private void begin(boolean run, String why, boolean trial, boolean keep) {
      this.begin(run, why, trial, keep, keep ? this.route.target(this.route.size() - 1) : this.standingCell());
   }

   private BlockPos клеткаОпоры() {
      Box коробка = this.getBoundingBox();
      double рост = this.body().height();
      int y = MathHelper.floor(this.getY() + 0.01);
      BlockPos лучшая = null;
      double ближе = Double.MAX_VALUE;

      for(int x = MathHelper.floor(коробка.minX + 0.001); x <= MathHelper.floor(коробка.maxX - 0.001); ++x) {
         for(int z = MathHelper.floor(коробка.minZ + 0.001); z <= MathHelper.floor(коробка.maxZ - 0.001); ++z) {
            for(int dy = 0; dy >= -1; --dy) {
               BlockPos клетка = new BlockPos(x, y + dy, z);
               if (Terrain.standable(this.getWorld(), клетка, рост) && !(Math.abs(Terrain.footHeight(this.getWorld(), клетка) - this.getY()) > 0.05)) {
                  double dx = (double)x + (double)0.5F - this.getX();
                  double dz = (double)z + (double)0.5F - this.getZ();
                  if (dx * dx + dz * dz < ближе) {
                     ближе = dx * dx + dz * dz;
                     лучшая = клетка;
                  }
               }
            }
         }
      }

      return лучшая;
   }

   private BlockPos standingCell() {
      if (this.стартОтНог) {
         this.стартОтНог = false;
         return this.getBlockPos();
      } else {
         return this.гдеСтоит();
      }
   }

   public BlockPos гдеСтоит() {
      BlockPos feet = this.getBlockPos();
      double height = this.body().height();
      if (!Terrain.standable(this.getWorld(), feet, height) && Terrain.standable(this.getWorld(), feet.up(), height)) {
         return feet.up();
      } else {
         if (this.isOnGround() && !this.isTouchingWater() && !Terrain.standable(this.getWorld(), feet, height)) {
            BlockPos опора = this.клеткаОпоры();
            if (опора != null) {
               return опора;
            }
         }

         return feet;
      }
   }

   private void begin(boolean run, String why, boolean trial, boolean keep, BlockPos from) {
      BlockPos target = this.standIn(this.goal);
      if (!keep && target != this.goal && from.equals(target)) {
         McFriend.LOGGER.info(this.ярлык() + "Ходок: в клетке цели {} не встать, стою у края в {} — дошёл", this.goal.toShortString(), target.toShortString());
         this.stop();
      } else if (this.сначалаНаружу(from)) {
         this.begin(run, why, trial, keep, from, this.выходНаверх != null ? this.выходНаверх : target);
      }
   }

   private boolean сначалаНаружу(BlockPos from) {
      World var3 = this.getWorld();
      if (var3 instanceof ServerWorld server) {
         if (this.goal != null) {
            if (this.выходНаверх != null && !this.подЗемлёй(from)) {
               McFriend.LOGGER.info(this.ярлык() + "Ходок: уже наверху ({}) — к цели {}", from.toShortString(), this.goal.toShortString());
               this.выходНаверх = null;
               this.closest = Double.MAX_VALUE;
               this.fruitless = 0;
            }

            if (this.выходНаверх == null && !this.выходаНет) {
               if (this.наверхКЦели) {
                  return true;
               }

               long dx = (long)(from.getX() - this.goal.getX());
               long dz = (long)(from.getZ() - this.goal.getZ());
               if ((dx * dx + dz * dz > 40000L || this.наверхПоход) && this.подЗемлёй(from)) {
                  BlockPos кудаШёл = this.goal;
                  if (this.наверхБезКирки(from)) {
                     if (ПОСЛЕ_ПЕРЕНОСА_ИДЁТ && this.goal == null) {
                        this.goal = кудаШёл;
                     }

                     this.наверхПотом = true;
                     return false;
                  }

                  if (this.выходИщу) {
                     return false;
                  }

                  Surface.Exit близкий = Surface.near(server, from);
                  if (близкий != null) {
                     this.наВыход(близкий, from);
                     return true;
                  }

                  this.выходИщу = true;
                  BlockPos цель = this.goal;
                  McFriend.LOGGER.info(this.ярлык() + "Ходок: под землёй, цель далеко — ищу выход наверх по карте мира");
                  Surface.farLater(server, from).thenAcceptAsync((дальний) -> {
                     this.выходИщу = false;
                     if (this.goal != null && this.goal.equals(цель)) {
                        if (дальний == null) {
                           McFriend.LOGGER.info(this.ярлык() + "Ходок: выхода наверх нет и по карте — иду к цели как есть");
                           this.выходаНет = true;
                        } else {
                           this.наВыход(дальний, this.getBlockPos());
                        }

                        this.replan();
                     }
                  }, server.getServer());
                  return false;
               }

               return true;
            }

            return true;
         }
      }

      return true;
   }

   protected boolean наверхБезКирки(BlockPos from) {
      return false;
   }

   protected boolean выбираетсяНаружу() {
      return this.выходНаверх != null || this.наверхПоход;
   }

   private void наВыход(Surface.Exit выход, BlockPos from) {
      this.выходНаверх = выход.feet();
      this.closest = Double.MAX_VALUE;
      this.fruitless = 0;
      McFriend.LOGGER.info(this.ярлык() + "Ходок: под землёй ({}), цель {} далеко — сперва наружу: {}, {}", new Object[]{from.toShortString(), this.goal.toShortString(), выход.how(), выход.feet().toShortString()});
   }

   private boolean подЗемлёй(BlockPos feet) {
      return подЗемлёй(this.getWorld(), feet);
   }

   public static boolean выбрался(World level, BlockPos feet) {
      return !подЗемлёй(level, feet) && !вКолодце(level, feet);
   }

   static boolean вКолодце(World level, BlockPos feet) {
      if (level.getTopY(net.minecraft.world.Heightmap.Type.field_13203, feet.getX(), feet.getZ()) > feet.getY() + 2) {
         return false;
      } else {
         for(Direction d : net.minecraft.util.math.Direction.Type.field_11062) {
            BlockPos к = feet.method_10093(d);
            boolean выше = пусто(level, к.up()) && пусто(level, к.up(2));
            if (пусто(level, к) && пусто(level, к.up()) && !подЗемлёй(level, к) || выше && !подЗемлёй(level, к.up())) {
               return false;
            }
         }

         return true;
      }
   }

   private static boolean пусто(World level, BlockPos клетка) {
      BlockState блок = level.getBlockState(клетка);
      return блок.isIn(BlockTags.field_15503) || !блок.blocksMovement() && блок.getFluidState().isEmpty();
   }

   public static boolean подЗемлёй(World level, BlockPos feet) {
      int верх = level.getTopY(net.minecraft.world.Heightmap.Type.field_13203, feet.getX(), feet.getZ());

      for(int y = feet.getY() + 2; y < верх; ++y) {
         BlockState над = level.getBlockState(new BlockPos(feet.getX(), y, feet.getZ()));
         if (Terrain.natural(над) && !над.isIn(BlockTags.field_15503)) {
            boolean var10000;
            if (level instanceof ServerWorld) {
               ServerWorld мир = (ServerWorld)level;
               if (y >= Where.рельеф(мир, feet.getX(), feet.getZ(), net.minecraft.world.Heightmap.Type.field_13195)) {
                  var10000 = false;
                  return var10000;
               }
            }

            var10000 = true;
            return var10000;
         }
      }

      return false;
   }

   private BlockPos standIn(BlockPos goal) {
      if (goal != null && this.getWorld().canSetBlock(goal)) {
         Moves.Body body = this.body();
         if (Terrain.standable(this.getWorld(), goal, body.height())) {
            return goal;
         } else {
            boolean flooded = !this.getWorld().getFluidState(goal).isEmpty() || !this.getWorld().getFluidState(goal.up()).isEmpty();
            if (!flooded && !this.walledOff(goal, body)) {
               return goal;
            } else {
               BlockPos best = null;
               double bestGap = Double.MAX_VALUE;

               for(BlockPos cell : BlockPos.iterate(goal.method_10069(-2, -3, -2), goal.method_10069(2, 2, 2))) {
                  if (Terrain.standable(this.getWorld(), cell, body.height()) && (!body.fearsWater() || !Terrain.wet(this.getWorld(), cell))) {
                     double gap = cell.getSquaredDistance(goal);
                     if (gap < bestGap || gap == bestGap && cell.getY() < best.getY()) {
                        best = cell.toImmutable();
                        bestGap = gap;
                     }
                  }
               }

               if (best == null) {
                  return goal;
               } else {
                  if (!best.equals(this.standInSaid)) {
                     this.standInSaid = best;
                     McFriend.LOGGER.info(this.ярлык() + "Ходок: в клетке цели {} не встать — иду к ближайшей рядом, {}", goal.toShortString(), best.toShortString());
                  }

                  return best;
               }
            }
         }
      } else {
         return goal;
      }
   }

   private boolean walledOff(BlockPos goal, Moves.Body body) {
      Moves.Digging digs = body.digging();

      for(BlockPos cell : new BlockPos[]{goal, goal.up()}) {
         BlockState state = this.getWorld().getBlockState(cell);
         if (!state.getCollisionShape(this.getWorld(), cell).isEmpty() && (!digs.allowed() || !Breaking.breakable(this.getWorld(), cell, state) || !digs.lets(cell, state))) {
            return true;
         }
      }

      return false;
   }

   private void begin(boolean run, String why, boolean trial, boolean keep, BlockPos from, BlockPos where) {
      if (this.running != run) {
         this.running = run;
         this.applyDefaultSpeed();
      }

      if (this.thinking != null) {
         this.thinking.drop();
      }

      boolean короткий = !trial && !keep && this.mode == WalkerEntity.Mode.FULL && where != null && this.короткийПервый(from, where);
      boolean aiming = (this.mode == WalkerEntity.Mode.DIRECTION || короткий) && !trial;
      double cap = aiming ? (keep ? (double)2000.0F : (double)300.0F) : (double)0.0F;
      if (короткий) {
         McFriend.LOGGER.info(this.ярлык() + "Ходок: цель далеко ({} бл), не у дома — первый кусок коротко, остальное на бегу", String.format("%.0f", Math.sqrt(from.getSquaredDistance(where))));
      }

      long snapped = System.nanoTime();
      Set<BlockPos> gone = new HashSet();
      Set<BlockPos> put = new HashSet();
      Set<BlockPos> dry = new HashSet();
      if (keep) {
         this.unfinished(gone, put, dry);
      }

      this.thinking = Thinker.start(this.getWorld(), from, where, this.body(), cap, aiming, this.stickyCells(), this.banned(), gone, put, dry);
      this.ответНеРаньше = this.age + this.задержкаПоиска;
      TickMeter.searched((double)(System.nanoTime() - snapped) / (double)1000000.0F);
      this.thinkingRun = run;
      this.thinkingWhy = короткий ? why + ", первый кусок коротко" : why;
      this.thinkingTrial = trial;
      this.thinkingKeep = keep;
      this.thinkingFrom = from;
      this.thinkingGoal = this.goal;
      if (!keep) {
         this.route = Route.NONE;
         this.next = Route.NONE;
         this.ждуЗапасС = -1;
         this.step = 0;
         this.stuck = 0;
         this.sinceSearch = 0;
         this.сменуДорогиСбросить();
         this.traced = 0;
      }
   }

   private void ponder() {
      if (this.thinking != null && this.thinking.ready() && this.age >= this.ответНеРаньше) {
         this.take();
      }
   }

   public void задержкаПоиска(int тиков) {
      this.задержкаПоиска = Math.max(0, тиков);
   }

   private boolean rejoin() {
      if (this.thinking == null && !this.route.isEmpty()) {
         BlockPos here = this.getBlockPos();
         int best = -1;
         double closest = Double.MAX_VALUE;

         for(int i = this.step; i < this.route.size(); ++i) {
            double away = Math.sqrt(this.route.target(i).getSquaredDistance(here));
            if (away < closest) {
               closest = away;
               best = i;
            }
         }

         if (best >= 0 && !(closest > (double)8.0F)) {
            Set<Router.Leap> ban = this.banned();
            if (!ban.isEmpty()) {
               for(int i = best + 1; i < this.route.size(); ++i) {
                  if (ban.contains(new Router.Leap(this.route.move(i).from(), this.route.move(i).to()))) {
                     return false;
                  }
               }
            }

            if (closest < (double)0.5F) {
               int resume = best + 1;
               if (resume < this.route.size() && this.missed != null && this.route.move(resume).from().equals(this.missed.from()) && this.route.move(resume).to().equals(this.missed.to())) {
                  McFriend.LOGGER.info(this.ярлык() + "Ходок: этот ход уже не вышел — не повторяю, считаю заново");
                  return false;
               } else {
                  this.step = resume;
                  this.stuck = 0;
                  McFriend.LOGGER.info(this.ярлык() + "Ходок: сорвался, но стою на своём маршруте — иду с хода {}", this.step);
                  if (this.step >= this.route.size()) {
                     this.arrived();
                  }

                  return true;
               }
            } else {
               McFriend.LOGGER.info(this.ярлык() + "Ходок: сорвался — возвращаюсь на маршрут, до хода {} из {} ({} бл)", new Object[]{best, this.route.size(), String.format("%.1f", closest)});
               this.rejoinAt = best;
               this.begin(this.running, "возврат на маршрут", false, true, here, this.route.target(best));
               return true;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private void blame(Move move, String why) {
      if (move != null) {
         Router.Leap leap = new Router.Leap(move.from(), move.to());
         long now = this.getWorld().getTime();
         Tally was = (Tally)this.failures.get(leap);
         int times = was == null ? 1 : was.times() + 1;
         if (times < 3) {
            this.failures.put(leap, new Tally(times, 0L));
         } else {
            this.failures.put(leap, new Tally(times, now + 1200L));
            McFriend.LOGGER.info(this.ярлык() + "Ходок: ХОД ЗАПРЕЩЁН на минуту — {} {} -> {} ({}, попыток {})", new Object[]{move.kind(), move.from().toShortString(), move.to().toShortString(), why, times});
         }
      }
   }

   private Set<Router.Leap> banned() {
      if (this.failures.isEmpty()) {
         return Set.of();
      } else {
         long now = this.getWorld().getTime();
         Set<Router.Leap> live = new HashSet();
         this.failures.entrySet().removeIf((seen) -> {
            Tally tally = (Tally)seen.getValue();
            if (tally.until() > 0L && tally.until() <= now) {
               return true;
            } else {
               if (tally.until() > now) {
                  live.add((Router.Leap)seen.getKey());
               }

               return false;
            }
         });
         return live;
      }
   }

   private Set<BlockPos> stickyCells() {
      if (!this.route.isEmpty() && this.step < this.route.size()) {
         Set<BlockPos> cells = new HashSet();

         for(int i = this.step; i < this.route.size(); ++i) {
            cells.add(this.route.target(i));
         }

         return cells;
      } else {
         return Set.of();
      }
   }

   private int сКлеткиПодНогами(Route дорога) {
      BlockPos ноги = this.getBlockPos();
      if (ноги.equals(this.thinkingFrom)) {
         return 0;
      } else {
         int отсюда = 0;

         for(int i = 0; i < Math.min(дорога.size(), 8); ++i) {
            Move ход = дорога.move(i);
            if (ход.kind() != Move.Kind.WALK && ход.kind() != Move.Kind.DIAGONAL || !ход.breaks().isEmpty()) {
               break;
            }

            BlockPos клетка = дорога.target(i);
            if (клетка.getY() == ноги.getY() && Math.abs(клетка.getX() - ноги.getX()) + Math.abs(клетка.getZ() - ноги.getZ()) <= 1) {
               отсюда = i;
            }
         }

         if (отсюда > 0) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: сдвинуло, пока думал — иду с хода {} из {}, а не с начала", отсюда, дорога.size());
         }

         return отсюда;
      }
   }

   private static Route безПодСебя(Route found) {
      for(int i = 0; i < found.size(); ++i) {
         Move ход = found.move(i);
         if (ход.kind() == Move.Kind.DIG && ход.to().equals(ход.from().method_10074())) {
            return new Route(List.copyOf(found.moves().subList(0, i)), false, found.visited(), true, found.clipped());
         }
      }

      return found;
   }

   private static Route безСтройки(Route found) {
      for(int i = 0; i < found.size(); ++i) {
         if (Moves.placed(found.move(i)) != null) {
            return new Route(List.copyOf(found.moves().subList(0, i)), false, found.visited(), true, found.clipped());
         }
      }

      return found;
   }

   private void take() {
      Route found = this.thinking.answer();
      double spent = this.thinking.spent();
      int chunks = this.thinking.chunks();
      boolean edged = this.thinking.edged();
      boolean trial = this.thinkingTrial;
      boolean keep = this.thinkingKeep;
      this.thinking = null;
      this.searchMillis = (float)spent;
      this.searchCells = found.visited();
      ++this.searchesTotal;
      this.searchMillisTotal += spent;
      Logger var10000 = McFriend.LOGGER;
      String var10001 = this.ярлык();
      var10000.info(var10001 + "Ходок: {} {} ({}) — кусок {}, {} ходов, до цели {} бл, {} | клеток {}, {} мс В СТОРОНЕ, кусков мира {}{}", new Object[]{this.mode == WalkerEntity.Mode.DIRECTION ? "[направление]" : "[полный]", this.thinkingRun ? "БЕГОМ" : "ШАГОМ", this.thinkingWhy, found.isEmpty() ? "нет" : "до " + found.target(found.size() - 1).toShortString(), found.size(), String.format("%.0f", this.away()), found.why(), found.visited(), String.format("%.0f", spent), chunks, (keep ? " (в запас)" : "") + (edged ? " · упёрся в край мира" : "")});
      if (this.rejoinAt >= 0) {
         int back = this.rejoinAt;
         this.rejoinAt = -1;
         if (found.isEmpty()) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: вернуться на маршрут не вышло — считаю заново");
            this.carryOn("возврат на маршрут не нашёлся");
         } else {
            this.route = found.splice(this.route, back + 1);
            this.step = 0;
            this.stuck = 0;
            this.traced = 0;
            McFriend.LOGGER.info(this.ярлык() + "Ходок: вернулся на маршрут — {} ходов дорожки, всего {}", found.size(), this.route.size());
         }
      } else {
         if (!keep && !this.mustReach()) {
            this.обычныйПусто = found.isEmpty();
            this.обычныйИсчерпан = !found.reached() && found.exhausted();
         }

         if (!found.isEmpty() && !found.reached() && this.mustReach()) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: кусок в {} ходов до цели не доводит — в последней попытке такой не беру", found.size());
            found = Route.NONE;
         }

         if (!found.reached() && found.exhausted() && this.body().laying().careful()) {
            found = безСтройки(found);
         }

         if (!found.reached() && found.exhausted()) {
            found = безПодСебя(found);
         }

         if (found.reached() && this.goal != null && this.thinkingGoal != null && !this.thinkingGoal.equals(this.goal) && this.выходНаверх == null) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: досчитал к прежней цели {}, а цель уже {} — дойду и пойду дальше", this.thinkingGoal.toShortString(), this.goal.toShortString());
            found = new Route(found.moves(), false, found.visited(), found.exhausted(), found.clipped());
         }

         if (this.ждуСвою) {
            this.ждуСвою = false;
            if (!found.isEmpty() && this.goal != null) {
               this.своя = found.moves();
               this.свояДошла = found.reached();
               McFriend.LOGGER.info(this.ярлык() + "Ходок: дорога к цели досчитана, пока отбегал ({} ходов), — возвращаюсь на неё", found.size());
               if (this.вернуться()) {
                  return;
               }

               this.begin(true, "от злого", false, true);
               return;
            }
         }

         if (!keep) {
            this.route = found;
            this.step = this.сКлеткиПодНогами(found);
            this.stuck = 0;
            this.traced = 0;
            if (trial && this.mayRunInstead() && !walkFits(this.route, this.away(), this.body())) {
               this.begin(true, "пешком не годится", false);
            } else if (this.route.isEmpty()) {
               if (this.tryHarder("дороги нет")) {
                  this.begin(this.thinkingRun, "вторая попытка", false);
               } else if (this.послеПоследней()) {
                  this.replan();
               } else {
                  McFriend.LOGGER.info(this.ярлык() + "Ходок: продолжения нет, стою");
                  this.tell("Отсюда туда дороги нет");
                  this.дорогиНет(this.goal);
                  this.stop();
               }
            } else {
               this.tell(this.mode == WalkerEntity.Mode.DIRECTION ? "Иду в сторону " + this.goal.toShortString() : "Иду в " + this.goal.toShortString());
            }
         } else {
            if (this.объездИдёт) {
               this.объездИдёт = false;
               if (this.объездДоСвоей && found.reached() && !found.isEmpty()) {
                  List<Move> вместе = new ArrayList(found.moves());
                  вместе.addAll(this.объездХвост);
                  found = new Route(List.copyOf(вместе), this.объездДошёлБы, found.visited(), false, found.clipped());
               } else if (this.объездДоСвоей && found.reached()) {
                  found = new Route(this.объездХвост, this.объездДошёлБы, found.visited(), false, found.clipped());
               } else if (this.объездДоСвоей) {
                  found = new Route(found.moves(), false, found.visited(), found.exhausted(), found.clipped());
               }

               this.объездХвост = List.of();
            }

            this.next = found;
         }
      }
   }

   private void tell(String text) {
      if (this.orderedBy != null) {
         World var3 = this.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld server = (ServerWorld)var3;
            PlayerEntity player = server.getPlayerByUuid(this.orderedBy);
            if (player != null) {
               player.sendMessage(Text.literal("[ходок] " + text), true);
            }

            return;
         }
      }

   }

   protected boolean короткийПервый(BlockPos from, BlockPos where) {
      return false;
   }

   public int searchesTotal() {
      return this.searchesTotal;
   }

   public double searchMillisTotal() {
      return this.searchMillisTotal;
   }

   public Route plan() {
      return this.route;
   }

   public int planStep() {
      return this.step;
   }

   public boolean pondering() {
      return this.thinking != null;
   }

   private double away() {
      BlockPos куда = this.выходНаверх != null ? this.выходНаверх : this.goal;
      return куда == null ? (double)0.0F : Math.sqrt(this.getBlockPos().getSquaredDistance(куда));
   }

   private String ктоРядом() {
      List<MobEntity> мобы = this.getWorld().getEntitiesByClass(MobEntity.class, this.getBoundingBox().expand((double)3.0F), (мx) -> мx != this && мx.isAlive());
      if (мобы.isEmpty()) {
         return "никого";
      } else {
         StringBuilder с = new StringBuilder();

         for(MobEntity м : мобы) {
            LivingEntity на = м.getTarget();
            с.append(с.length() == 0 ? "" : "; ").append(м.getType().getName().getString()).append(String.format(Locale.ROOT, " %.1f %.1f %.1f (%.1f бл)", м.getX(), м.getY(), м.getZ(), м.distanceTo(this))).append(на == null ? ", ни на кого" : ", идёт на " + на.getName().getString());
         }

         return с.toString();
      }
   }

   private void carryOn(String why) {
      this.счёт.пересчётов.merge(why, 1, Integer::sum);
      McFriend.LOGGER.info(this.ярлык() + "Ходок: БРОСАЮ МАРШРУТ — {} | пройдено {} из {}, до цели {} бл", new Object[]{why, this.step, this.route.size(), String.format("%.0f", this.away())});
      McFriend.LOGGER.info(this.ярлык() + "Ходок: рядом — {}", this.ктоРядом());
      double now = this.away();
      if (this.next.isEmpty() && this.thinking != null) {
         McFriend.LOGGER.info(this.ярлык() + "Ходок: кусок кончился, продолжение ЕЩЁ СЧИТАЕТСЯ — стою");
      }

      int patience = this.mode == WalkerEntity.Mode.DIRECTION ? 12 : 3;
      if (now < this.closest - (double)0.5F) {
         this.closest = now;
         this.fruitless = 0;
         this.ближеТик = this.getWorld().getTime();
      } else if (++this.fruitless > patience) {
         if (this.tryHarder("ближе не подобраться")) {
            this.fruitless = 0;
            this.begin(false, "вторая попытка", false);
            return;
         }

         if (this.послеПоследней()) {
            this.fruitless = 0;
            this.replan();
            return;
         }

         McFriend.LOGGER.info(this.ярлык() + "Ходок: ближе {} блоков не подобраться, стою", String.format("%.0f", now));
         this.stop();
         return;
      }

      this.запасИлиПоиск(true);
   }

   private boolean ещёСкользит() {
      return !this.isOnGround() || this.getVelocity().horizontalLength() > 0.05;
   }

   private void запасИлиПоиск(boolean можноЖдать) {
      if (this.next.isEmpty() && this.thinking != null && (this.thinkingKeep || this.ждуСвою) && СПОСОБ_ЗЛЫЕ >= 3 && this.сменаНаХоду) {
         this.ждуЗапасС = this.age;
      } else {
         if (!this.next.isEmpty()) {
            Route ready = this.next;
            boolean fits = ((Move)ready.moves().get(0)).from().equals(this.getBlockPos());
            if (!fits && можноЖдать && this.ещёСкользит()) {
               this.ждуЗапасС = this.age;
               McFriend.LOGGER.info(this.ярлык() + "Ходок: кусок кончился, запас от {}, стою в {} — ещё скольжу, жду, пока встану", ((Move)ready.moves().get(0)).from().toShortString(), this.getBlockPos().toShortString());
               return;
            }

            this.next = Route.NONE;
            Logger var10000 = McFriend.LOGGER;
            String var10001 = this.ярлык();
            var10000.info(var10001 + "Ходок: кусок кончился, запас {} (запас от {}, стою в {})", new Object[]{fits ? "ГОДЕН — иду дальше" : "не годится, считаю заново", ((Move)ready.moves().get(0)).from().toShortString(), this.getBlockPos().toShortString()});
            if (fits) {
               this.route = ready;
               this.step = 0;
               this.stuck = 0;
               this.traced = 0;
               return;
            }

            if (СПОСОБ_ЗЛЫЕ >= 5 && this.сменаНаХоду) {
               this.своя = ready.moves();
               this.свояДошла = ready.reached();
               if (this.вернуться()) {
                  return;
               }
            }
         }

         if (!this.replan()) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: продолжения нет, стою");
            this.stop();
         }

      }
   }

   public void tick() {
      if (this.наверхПотом && !this.getWorld().isClient()) {
         this.наверхПотом = false;
         this.replan();
      }

      super.tick();
      this.swimLook();
      if (this.handSwinging) {
         ++this.handSwingTicks;
         if (this.handSwingTicks >= 6) {
            this.handSwingTicks = 0;
            this.handSwinging = false;
         }
      } else {
         this.handSwingTicks = 0;
      }

      this.handSwingProgress = (float)this.handSwingTicks / 6.0F;
   }

   protected boolean присесть() {
      return false;
   }

   private void swimLook() {
      if (!this.getWorld().isClient && !this.isSleeping() && !this.безСознания()) {
         boolean afloat = this.deepWater() && this.гребёт();
         if (afloat != this.isSwimming()) {
            this.setSwimming(afloat);
         }

         EntityPose want = afloat ? EntityPose.field_18079 : (this.присесть() ? EntityPose.field_18081 : EntityPose.field_18076);
         if (this.getPose() != want) {
            this.setPose(want);
         }

         this.swimTilt(afloat);
      }
   }

   private boolean гребёт() {
      if (!this.route.isEmpty() && this.step < this.route.size() || this.thinking != null || this.getVelocity().horizontalLengthSquared() > 9.0E-4) {
         this.грёбТик = this.age;
      }

      return this.age - this.грёбТик <= 20;
   }

   private boolean deepWater() {
      if (!this.isTouchingWater()) {
         return false;
      } else {
         BlockPos at = this.getBlockPos();
         if (!Terrain.wet(this.getWorld(), at)) {
            at = at.method_10074();
         }

         int deep;
         for(deep = 0; deep < 2 && Terrain.wet(this.getWorld(), at.method_10087(deep)); ++deep) {
         }

         return deep >= 2;
      }
   }

   private void swimTilt(boolean afloat) {
      if (!afloat) {
         if (this.wasAfloat) {
            this.setPitch(0.0F);
            this.wasAfloat = false;
         }

      } else {
         if (!this.wasAfloat) {
            this.swimPitch = 0.0F;
         }

         this.wasAfloat = true;
         float want = 0.0F;
         if (!this.route.isEmpty() && this.step < this.route.size()) {
            want = this.swimWant((Move)this.route.moves().get(this.step));
         }

         this.swimPitch += (want - this.swimPitch) * 0.25F;
         this.setPitch(this.swimPitch);
      }
   }

   private float swimWant(Move move) {
      double dx = (double)(move.to().getX() - move.from().getX());
      double dy = (double)(move.to().getY() - move.from().getY());
      double dz = (double)(move.to().getZ() - move.from().getZ());
      double flat = Math.sqrt(dx * dx + dz * dz);
      return flat < 0.01 && Math.abs(dy) < 0.01 ? this.swimPitch : (float)(-Math.toDegrees(Math.atan2(dy, flat)));
   }

   protected void mobTick() {
      super.mobTick();
      if (this.безСознания()) {
         this.getNavigation().stop();
         Vec3d v = this.getVelocity();
         this.setVelocity((double)0.0F, v.y, (double)0.0F);
      } else {
         ++this.sinceSearch;
         if (this.выбраться()) {
            this.report();
         } else if (this.отдышаться()) {
            this.report();
         } else {
            this.instinct();
            this.угроза();
            this.ponder();
            this.walk();
            this.report();
         }
      }
   }

   private void walk() {
      this.стоитСейчас = false;
      this.забытьДальнююДверь();
      if (this.rejoinAt >= 0) {
         this.наПлаву();
      } else if (!this.pressUp() && !this.отходит() && !this.closeUp() && !this.порогЗакрыть()) {
         if (!this.route.isEmpty() && this.step < this.route.size()) {
            Move move = this.route.move(this.step);
            if (!this.leaping && this.isOnGround() && !this.isTouchingWater() && this.getY() < Terrain.footHeight(this.getWorld(), move.from()) - (double)0.5F && this.getY() < Terrain.footHeight(this.getWorld(), move.to()) - (double)0.5F) {
               McFriend.LOGGER.info(this.ярлык() + "Ходок: ход {} начинается в {}, а я стою ниже ({}) — пересчитываю от себя", new Object[]{move.kind(), move.from().toShortString(), String.format(Locale.ROOT, "%.2f", this.getY())});
               this.стартОтНог = true;
               this.carryOn("план не там, где тело");
            } else if (Moves.ВОДА_ЧИНИТЬ && !this.leaping && this.isTouchingWater() && (move.kind() == Move.Kind.WALK || move.kind() == Move.Kind.DIAGONAL || move.kind() == Move.Kind.ASCEND || move.kind() == Move.Kind.DESCEND) && this.мимоХода(move) > 1.3) {
               McFriend.LOGGER.info(this.ярлык() + "Ходок: в воде снесло с хода {} {} -> {} на {} бл — пересчитываю от себя", new Object[]{move.kind(), move.from().toShortString(), move.to().toShortString(), String.format(Locale.ROOT, "%.1f", this.мимоХода(move))});
               this.carryOn("снесло с хода в воде");
            } else {
               this.hold(move);
               this.створкуСДороги(move);
               if (!this.leaping && !this.fleeing && !this.злойБлизко() && this.постоять(move)) {
                  if (this.стоялТиков++ == 0) {
                     McFriend.LOGGER.info(this.ярлык() + "Ходок: СТОЮ перед ходом {} {} -> {}", new Object[]{move.kind(), move.from().toShortString(), move.to().toShortString()});
                  }

                  this.стоять(move);
               } else {
                  if (this.стоялТиков > 0) {
                     McFriend.LOGGER.info(this.ярлык() + "Ходок: постоял {} тиков, иду дальше", this.стоялТиков);
                     this.стоялТиков = 0;
                  }

                  if (move.kind() != Move.Kind.DRY_SHAFT || !this.dryShaft(move)) {
                     if (this.leaping || !this.lay(move)) {
                        if (this.leaping || !this.mine(move)) {
                           if (!this.leaping && move.kind() != Move.Kind.JUMP && move.kind() != Move.Kind.DROP) {
                              if (this.reached(this.route.target(this.step)) && this.rungDone(move) && (!спускПешком(move) || this.isOnGround() || this.isTouchingWater() || this.isClimbing() || !this.спускТормозит())) {
                                 ++this.step;
                                 this.stuck = 0;
                                 if (this.opened != null && this.route.move(this.step - 1).from().equals(this.opened)) {
                                    this.закрытьИз = this.route.move(this.step - 1).to().toImmutable();
                                 }

                                 if (this.порогЗакрыть()) {
                                    return;
                                 }

                                 if (this.step >= this.route.size()) {
                                    if (this.opened != null && this.закрытьИз != null) {
                                       this.отойтиОтДвери();
                                       return;
                                    }

                                    this.arrived();
                                    return;
                                 }

                                 this.lookAhead();
                                 if (this.route.isEmpty() || this.step >= this.route.size()) {
                                    return;
                                 }

                                 move = this.route.move(this.step);
                                 this.hold(move);
                                 if (this.lay(move)) {
                                    return;
                                 }

                                 if (this.mine(move)) {
                                    return;
                                 }

                                 if (move.kind() == Move.Kind.JUMP) {
                                    this.leap(move);
                                    return;
                                 }
                              }

                              this.open(move);
                              this.drive(move);
                           } else {
                              this.leap(move);
                           }
                        }
                     }
                  }
               }
            }
         } else {
            this.hold(false);
            this.наПлаву();
            if (this.ждуЗапасС >= 0 && (!this.ещёСкользит() || this.age - this.ждуЗапасС >= 10)) {
               this.ждуЗапасС = -1;
               this.запасИлиПоиск(false);
            }

         }
      }
   }

   private void open(Move move) {
      int dx = move.to().getX() - move.from().getX();
      int dz = move.to().getZ() - move.from().getZ();
      if (dx == 0 != (dz == 0)) {
         Direction side = dx != 0 ? (dx > 0 ? Direction.field_11034 : Direction.field_11039) : (dz > 0 ? Direction.field_11035 : Direction.field_11043);
         this.open(move.from(), side);
         this.open(move.to(), side);
      }
   }

   private void open(BlockPos at, Direction side) {
      if (!(this.squaredDistanceTo(Vec3d.ofCenter(at)) > (double)9.0F)) {
         BlockState state = this.getWorld().getBlockState(at);
         if (Terrain.shut(state) || Terrain.shutGate(this.getWorld(), at)) {
            BlockPos mech = Terrain.mechPos(this.getWorld(), at, this.getBlockPos());
            if (mech != null && !Terrain.plate(this.getWorld().getBlockState(mech))) {
               this.toPress = mech;
               this.turning = 6;
               return;
            }
         }

         if (Terrain.shutGate(this.getWorld(), at)) {
            this.swingHand(Hand.field_5808);
            this.getWorld().setBlockState(at, (BlockState)state.with(FenceGateBlock.OPEN, true), 10);
            this.getWorld().playSound((PlayerEntity)null, at, SoundEvents.field_14766, SoundCategory.field_15245, 1.0F, 1.0F);
            this.opened = at.toImmutable();
         } else if (this.закрыватьЗаСобой && this.opened == null && Terrain.openableDoor(state) && !Terrain.shut(state)) {
            this.opened = at.toImmutable();
         } else if (Terrain.openableDoor(state) && Terrain.shut(state)) {
            if (Terrain.doorBars(this.getWorld(), at, side, true, (double)this.getWidth()) || Terrain.doorBars(this.getWorld(), at, side, false, (double)this.getWidth())) {
               this.swingHand(Hand.field_5808);
               ((DoorBlock)state.getBlock()).setOpen(this, this.getWorld(), state, at, true);
               this.opened = at.toImmutable();
            }
         }
      }
   }

   private boolean pressUp() {
      if (this.toPress != null && this.turning > 0) {
         if (this.turnTo(this.toPress)) {
            return true;
         } else {
            BlockState state = this.getWorld().getBlockState(this.toPress);
            this.swingHand(Hand.field_5808);
            Block var4 = state.getBlock();
            if (var4 instanceof ButtonBlock) {
               ButtonBlock button = (ButtonBlock)var4;
               button.powerOn(state, this.getWorld(), this.toPress, (PlayerEntity)null);
               McFriend.LOGGER.info(this.ярлык() + "Ходок: нажал кнопку {}", this.toPress.toShortString());
            } else {
               var4 = state.getBlock();
               if (var4 instanceof LeverBlock) {
                  LeverBlock lever = (LeverBlock)var4;
                  lever.togglePower(state, this.getWorld(), this.toPress, (PlayerEntity)null);
                  McFriend.LOGGER.info(this.ярлык() + "Ходок: дёрнул рычаг {}", this.toPress.toShortString());
               }
            }

            this.toPress = null;
            return true;
         }
      } else {
         return false;
      }
   }

   private boolean turnTo(BlockPos cell) {
      this.setVelocity((double)0.0F, this.getVelocity().y, (double)0.0F);
      this.getMoveControl().moveTo(this.getX(), this.getY(), this.getZ(), (double)1.0F);
      this.stuck = 0;
      Vec3d точка = Vec3d.ofCenter(cell);
      double dx = точка.x - this.getX();
      double dz = точка.z - this.getZ();
      double flat = Math.sqrt(dx * dx + dz * dz);
      float target = (float)(MathHelper.atan2(dz, dx) * (180D / Math.PI)) - 90.0F;
      float yaw = this.getYaw() + MathHelper.wrapDegrees(target - this.getYaw()) / (float)this.turning;
      this.setYaw(yaw);
      this.setBodyYaw(yaw);
      if (!this.глядетьГлазами(точка, true)) {
         this.headYaw = yaw;
      }

      double lift = точка.y + (double)0.5F - this.getEyeY();
      this.setPitch((float)(-(MathHelper.atan2(lift, flat) * (180D / Math.PI))));
      --this.turning;
      return this.turning > 0;
   }

   private boolean порогЗакрыть() {
      if (this.opened != null && this.закрытьИз != null && !this.leaping && this.step > 0 && this.step <= this.route.size() && this.route.move(this.step - 1).from().equals(this.закрытьИз)) {
         if (this.getBlockPos().equals(this.opened)) {
            this.закрытьИз = null;
            return false;
         } else {
            this.закрытьИз = null;
            this.turning = 6;
            return true;
         }
      } else {
         return false;
      }
   }

   private void забытьДальнююДверь() {
      if (this.opened != null && this.getPos().squaredDistanceTo(Vec3d.ofCenter(this.opened)) > (double)64.0F) {
         this.неЗакрывать(this.opened);
      }

   }

   private void отойтиОтДвери() {
      Vec3d дверь = Vec3d.ofBottomCenter(this.opened);
      Vec3d рядом = Vec3d.ofBottomCenter(this.закрытьИз);
      this.отходитКуда = рядом.add(рядом.subtract(дверь));
      this.отходитТиков = 20;
      this.закрытьИз = null;
   }

   public void закрытьДверь(BlockPos дверь, BlockPos рядом) {
      this.opened = дверь.toImmutable();
      this.закрытьИз = рядом.toImmutable();
      this.дверьДела = true;
      this.отойтиОтДвери();
   }

   public boolean закроетЗаСобой() {
      return this.opened != null;
   }

   public boolean закрываетДверь() {
      return this.opened != null && (this.отходитТиков > 0 || this.turning > 0 && this.toPress == null);
   }

   public void неЗакрывать(BlockPos дверь) {
      if (дверь != null && дверь.equals(this.opened)) {
         this.opened = null;
         this.закрытьИз = null;
         this.отходитТиков = 0;
         this.отходитКуда = null;
         this.дверьДела = false;
         if (this.toPress == null) {
            this.turning = 0;
         }

      }
   }

   private boolean отходит() {
      if (this.отходитТиков <= 0) {
         return false;
      } else {
         boolean отошёл = this.opened == null || this.getPos().subtract(Vec3d.ofBottomCenter(this.opened)).horizontalLength() >= 1.3;
         if (!отошёл && --this.отходитТиков > 0) {
            this.getMoveControl().moveTo(this.отходитКуда.x, this.отходитКуда.y, this.отходитКуда.z, (double)1.0F);
            return true;
         } else {
            this.отходитТиков = 0;
            this.отходитКуда = null;
            if (this.opened != null) {
               this.turning = 6;
            } else if (!this.route.isEmpty() && this.step >= this.route.size()) {
               this.arrived();
               return true;
            }

            return false;
         }
      }
   }

   private boolean closeUp() {
      if (this.opened != null && this.turning > 0) {
         if (this.turnTo(this.opened)) {
            return true;
         } else {
            BlockState state = this.getWorld().getBlockState(this.opened);
            if (Terrain.openableDoor(state) && !Terrain.shut(state)) {
               this.swingHand(Hand.field_5808);
               ((DoorBlock)state.getBlock()).setOpen(this, this.getWorld(), state, this.opened, false);
               McFriend.LOGGER.info(this.ярлык() + "Ходок: закрыл за собой дверь {}", this.opened.toShortString());
               BlockPos вторая = !this.закрыватьЗаСобой && !this.дверьДела ? null : вторая(this.getWorld(), this.opened, state);
               if (вторая != null) {
                  McFriend.LOGGER.info(this.ярлык() + "Ходок: двойная — закрываю и вторую створку {}", вторая.toShortString());
                  this.opened = вторая;
                  this.turning = 6;
                  return true;
               }
            } else if (Terrain.openableGate(state) && !Terrain.shutGate(this.getWorld(), this.opened)) {
               this.swingHand(Hand.field_5808);
               this.getWorld().setBlockState(this.opened, (BlockState)state.with(FenceGateBlock.OPEN, false), 10);
               this.getWorld().playSound((PlayerEntity)null, this.opened, SoundEvents.field_14861, SoundCategory.field_15245, 1.0F, 1.0F);
               McFriend.LOGGER.info(this.ярлык() + "Ходок: закрыл за собой калитку {}", this.opened.toShortString());
            }

            this.opened = null;
            this.дверьДела = false;
            if (!this.route.isEmpty() && this.step >= this.route.size()) {
               this.arrived();
            }

            return true;
         }
      } else {
         return false;
      }
   }

   private static BlockPos вторая(World мир, BlockPos дверь, BlockState эта) {
      if (!(эта.getBlock() instanceof DoorBlock)) {
         return null;
      } else {
         Direction лицо = (Direction)эта.get(DoorBlock.FACING);
         BlockPos низ = эта.get(DoorBlock.HALF) == DoubleBlockHalf.field_12609 ? дверь.method_10074() : дверь;

         for(Direction вбок : new Direction[]{лицо.rotateYClockwise(), лицо.rotateYCounterclockwise()}) {
            BlockPos там = низ.method_10093(вбок);
            BlockState та = мир.getBlockState(там);
            if (Terrain.openableDoor(та) && !Terrain.shut(та) && та.get(DoorBlock.FACING) == лицо && та.get(DoorBlock.HALF) == DoubleBlockHalf.field_12607) {
               Box проём = (new Box(там)).stretch((double)0.0F, (double)1.0F, (double)0.0F);
               if (мир.getEntitiesByClass(MobEntity.class, проём, (м) -> м.isAlive() && м instanceof Monster).isEmpty()) {
                  return там.toImmutable();
               }
            }
         }

         return null;
      }
   }

   private boolean rungDone(Move move) {
      if (move.kind() != Move.Kind.LADDER && move.kind() != Move.Kind.SWIM) {
         return true;
      } else {
         int dy = move.to().getY() - move.from().getY();
         if (dy > 0) {
            return this.getY() >= (double)move.to().getY() - 0.05;
         } else if (dy < 0) {
            return this.getY() <= Moves.rungFloor(this.getWorld(), move.to()) + 0.05;
         } else {
            return true;
         }
      }
   }

   private void rungDrive(Move move) {
      int dy = move.to().getY() - move.from().getY();
      BlockPos column = dy > 0 ? move.from() : move.to();
      Vec3d axis = Vec3d.ofBottomCenter(column);
      double sideX = (double)(move.to().getX() - column.getX());
      double sideZ = (double)(move.to().getZ() - column.getZ());
      double aside = Math.sqrt(sideX * sideX + sideZ * sideZ);
      if (aside > 1.0E-4) {
         axis = axis.add(sideX / aside * 0.45, (double)0.0F, sideZ / aside * 0.45);
      }

      if (dy > 0) {
         this.getJumpControl().setActive();
      }

      this.getMoveControl().moveTo(this.getX(), this.getY(), this.getZ(), (double)1.0F);
      if (!this.глядетьГлазами(new Vec3d(axis.x, this.getY() + (double)this.getStandingEyeHeight(), axis.z), true)) {
         this.getLookControl().lookAt(axis.x, this.getY() + (double)this.getStandingEyeHeight(), axis.z);
      }

      Vec3d speed = this.getVelocity();
      this.setVelocity(MathHelper.clamp(axis.x - this.getX(), -0.1, 0.1), speed.y, MathHelper.clamp(axis.z - this.getZ(), -0.1, 0.1));
      if (++this.stuck > 120) {
         this.jammed(move);
         this.blame(move, "застрял на ходу");
         this.carryOn("застрял на ходу");
      }

   }

   private boolean reached(BlockPos cell) {
      Vec3d centre = Vec3d.ofBottomCenter(cell);
      double dx = this.getX() - centre.x;
      double dz = this.getZ() - centre.z;
      return dx * dx + dz * dz < 0.2025 && Math.abs(this.getY() - centre.y) < (double)1.0F;
   }

   public void ярлык(String какой) {
      this.ярлык = какой != null && !какой.isEmpty() ? "[" + какой + "] " : "";
   }

   private String ярлык() {
      return this.ярлык;
   }

   private boolean выбраться() {
      List<BlockPos> мешают = this.вБлоках();
      boolean вязнет = this.movementMultiplier.lengthSquared() > 1.0E-7;
      BlockPos наНельзя = мешают.isEmpty() && !вязнет ? this.стоитНаНельзя() : null;
      if (мешают.isEmpty() && !вязнет && наНельзя == null) {
         if (this.выбираюсь > 0) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: выбрался за {} тиков, стою в {}", this.выбираюсь, this.getBlockPos().toShortString());
            this.выбираюсь = 0;
            this.полегку = 0;
            this.выход = null;
            this.stopDigging();
            this.пережидаю = this.goal != null && !this.fleeing ? 0 : -1;
         }

         if (this.пережидаю >= 0) {
            if (this.goal != null && !this.fleeing && this.route.isEmpty() && this.thinking == null) {
               if (this.пережидаю < 40 && this.неУлеглось()) {
                  ++this.пережидаю;
               } else {
                  McFriend.LOGGER.info(this.ярлык() + "Ходок: вокруг улеглось за {} тиков — считаю путь", this.пережидаю);
                  this.пережидаю = -1;
                  this.replan();
               }
            } else {
               this.пережидаю = -1;
            }
         }

         return false;
      } else {
         if (this.выбираюсь++ == 0) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: ЗАСТРЯЛ в {} — {}", this.getBlockPos().toShortString(), наНельзя != null ? "стою на " + this.getWorld().getBlockState(наНельзя).getBlock().getName().getString() + ", поиску тут стоять нельзя — схожу" : (мешают.isEmpty() ? "вязну" : "в блоке " + this.getWorld().getBlockState((BlockPos)мешают.get(0)).getBlock().getName().getString() + (мешают.size() > 1 ? " и ещё " + (мешают.size() - 1) : "")));
            if (this.thinking != null) {
               this.thinking.drop();
               this.thinking = null;
            }

            this.route = Route.NONE;
            this.next = Route.NONE;
            this.step = 0;
            this.stuck = 0;
            this.leaping = false;
         }

         boolean толькоВязнет = мешают.isEmpty() && наНельзя == null;
         int полегкуДо = толькоВязнет && !this.быстроЛомается(this.вязкие()) ? 100 : 30;
         if (this.полегку < полегкуДо) {
            ++this.полегку;
            if (this.выход == null) {
               this.выход = this.кудаВыйти();
            }

            if (this.выход != null) {
               Vec3d куда = Vec3d.ofBottomCenter(this.выход);
               this.getNavigation().stop();
               this.getMoveControl().moveTo(куда.x, куда.y, куда.z, (double)1.0F);
               if (!this.глядетьГлазами(куда.add((double)0.0F, (double)this.getStandingEyeHeight(), (double)0.0F), false)) {
                  this.getLookControl().lookAt(куда.x, куда.y + (double)this.getStandingEyeHeight(), куда.z);
               }

               if (this.выход.getY() > MathHelper.floor(this.getY() + 0.01) && this.isOnGround()) {
                  this.getJumpControl().setActive();
               }

               return true;
            }
         }

         List<BlockPos> ломать = new ArrayList(мешают);
         ломать.addAll(this.вязкие());
         if (наНельзя != null) {
            ломать.add(наНельзя);
         }

         ломать.sort((a, b) -> Integer.compare(b.getY(), a.getY()));

         for(BlockPos клетка : ломать) {
            BlockState state = this.getWorld().getBlockState(клетка);
            double ticks = Breaking.ticks(this.getWorld(), клетка, state, (LivingEntity)this);
            if (!(ticks >= (double)1000000.0F)) {
               this.выкапывать(клетка, state);
               return true;
            }
         }

         if (this.getWorld().getTime() - this.некудаКогда >= 100L) {
            this.некудаКогда = this.getWorld().getTime();
            McFriend.LOGGER.info(this.ярлык() + "Ходок: ЗАСТРЯЛ в {} — и выбраться некуда: кругом неломаемое", this.getBlockPos().toShortString());
         }

         this.getNavigation().stop();
         return true;
      }
   }

   private BlockPos стоитНаНельзя() {
      if (this.isOnGround() && !this.isTouchingWater() && !this.isInLava()) {
         BlockPos ноги = this.getBlockPos();
         double рост = this.body().height();
         if (!Terrain.standable(this.getWorld(), ноги, рост) && !Terrain.standable(this.getWorld(), ноги.up(), рост)) {
            BlockPos ниже = ноги.method_10074();
            if (!this.getWorld().getBlockState(ниже).getCollisionShape(this.getWorld(), ниже).isEmpty() && this.getWorld().getBlockState(ниже).getCollisionShape(this.getWorld(), ниже).getMax(Axis.field_11052) < (double)1.0F && Terrain.standable(this.getWorld(), ниже, рост)) {
               return null;
            } else if (this.клеткаОпоры() != null) {
               return null;
            } else {
               BlockPos под = this.getWorld().getBlockState(ноги).getCollisionShape(this.getWorld(), ноги).isEmpty() ? ноги.method_10074() : ноги;
               return this.getWorld().getBlockState(под).getCollisionShape(this.getWorld(), под).isEmpty() ? null : под;
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private void выкапывать(BlockPos клетка, BlockState state) {
      if (!клетка.equals(this.digging)) {
         this.stopDigging();
         this.digging = клетка;
         this.takeBestFor(state);
         McFriend.LOGGER.info(this.ярлык() + "Ходок: выкапываюсь — ломаю {} в {}", state.getBlock().getName().getString(), клетка.toShortString());
      }

      Vec3d centre = Vec3d.ofCenter(клетка);
      this.getNavigation().stop();
      this.setVelocity(this.getVelocity().multiply(0.6, (double)1.0F, 0.6));
      if (!this.глядетьГлазами(centre, true)) {
         this.getLookControl().lookAt(centre.x, centre.y, centre.z);
      }

      double ticks = Breaking.ticks(this.getWorld(), клетка, state, (LivingEntity)this);
      if (++this.sinceSwing >= 6) {
         this.sinceSwing = 0;
         this.swingHand(Hand.field_5808);
         BlockSoundGroup sound = state.getSoundGroup();
         this.getWorld().playSound((PlayerEntity)null, клетка, sound.getHitSound(), SoundCategory.field_15245, (sound.getVolume() + 1.0F) / 8.0F, sound.getPitch() * 0.5F);
         this.chips(клетка, state);
      }

      this.digProgress += (double)1.0F / Math.max(ticks, (double)1.0F);
      this.getWorld().setBlockBreakingInfo(this.getId(), клетка, Math.min(9, (int)(this.digProgress * (double)10.0F)));
      if (this.digProgress >= (double)1.0F) {
         if (state.getHardness(this.getWorld(), клетка) > 0.0F) {
            this.getMainHandStack().damage(1, this, EquipmentSlot.field_6173);
         }

         this.getWorld().breakBlock(клетка, true, this);
         this.pickUp(клетка);
         this.stopDigging();
         this.полегку = 0;
         this.выход = null;
      }

   }

   private List<BlockPos> вБлоках() {
      Box тело = this.getBoundingBox().contract(0.01);
      List<BlockPos> мешают = new ArrayList(2);
      ShapeContext кто = ShapeContext.of(this);

      for(BlockPos клетка : BlockPos.iterate(MathHelper.floor(тело.minX), MathHelper.floor(тело.minY), MathHelper.floor(тело.minZ), MathHelper.floor(тело.maxX), MathHelper.floor(тело.maxY), MathHelper.floor(тело.maxZ))) {
         BlockState state = this.getWorld().getBlockState(клетка);
         VoxelShape форма = state.getCollisionShape(this.getWorld(), клетка, кто);
         if (!форма.isEmpty()) {
            for(Box часть : форма.getBoundingBoxes()) {
               if (часть.offset(клетка).intersects(тело)) {
                  мешают.add(клетка.toImmutable());
                  break;
               }
            }
         }
      }

      return мешают;
   }

   private List<BlockPos> вязкие() {
      Box тело = this.getBoundingBox();
      List<BlockPos> все = new ArrayList(2);

      for(BlockPos клетка : BlockPos.iterate(MathHelper.floor(тело.minX), MathHelper.floor(тело.minY), MathHelper.floor(тело.minZ), MathHelper.floor(тело.maxX), MathHelper.floor(тело.maxY), MathHelper.floor(тело.maxZ))) {
         Block блок = this.getWorld().getBlockState(клетка).getBlock();
         if (блок instanceof CobwebBlock || блок instanceof PowderSnowBlock || блок instanceof SweetBerryBushBlock) {
            все.add(клетка.toImmutable());
         }
      }

      return все;
   }

   private BlockPos кудаВыйти() {
      BlockPos ноги = this.getBlockPos();
      double рост = this.body().height();
      BlockPos лучшая = null;
      double ближе = Double.MAX_VALUE;

      for(int dy = 1; dy >= -1; --dy) {
         for(int dx = -1; dx <= 1; ++dx) {
            for(int dz = -1; dz <= 1; ++dz) {
               BlockPos клетка = ноги.method_10069(dx, dy, dz);
               if ((dx != 0 || dz != 0 || dy == 1) && Terrain.standable(this.getWorld(), клетка, рост) && !Terrain.wet(this.getWorld(), клетка)) {
                  double даль = Vec3d.ofBottomCenter(клетка).squaredDistanceTo(this.getPos());
                  if (даль < ближе) {
                     ближе = даль;
                     лучшая = клетка;
                  }
               }
            }
         }
      }

      return лучшая;
   }

   public boolean выбирается() {
      return this.выбираюсь > 0;
   }

   private boolean неУлеглось() {
      World var2 = this.getWorld();
      if (var2 instanceof ServerWorld server) {
         if (!server.getNonSpectatingEntities(FallingBlockEntity.class, this.getBoundingBox().expand((double)2.0F, (double)6.0F, (double)2.0F)).isEmpty()) {
            return true;
         } else {
            BlockPos feet = this.getBlockPos();

            for(BlockPos клетка : BlockPos.iterate(feet.method_10069(-2, -1, -2), feet.method_10069(2, 3, 2))) {
               BlockState state = server.getBlockState(клетка);
               FluidState fluid = state.getFluidState();
               if (!fluid.isEmpty() && server.method_14179().isQueued(клетка, fluid.getFluid())) {
                  return true;
               }

               if (!state.isAir() && server.method_14196().isQueued(клетка, state.getBlock())) {
                  return true;
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   private boolean быстроЛомается(List<BlockPos> клетки) {
      if (клетки.isEmpty()) {
         return false;
      } else {
         for(BlockPos клетка : клетки) {
            BlockState state = this.getWorld().getBlockState(клетка);
            if (!(state.getHardness(this.getWorld(), клетка) <= 0.0F)) {
               boolean есть = this.getMainHandStack().getMiningSpeedMultiplier(state) > 1.0F;

               for(int слот = 0; !есть && слот < this.bag.size(); ++слот) {
                  есть = this.bag.getStack(слот).getMiningSpeedMultiplier(state) > 1.0F;
               }

               if (!есть) {
                  return false;
               }
            }
         }

         return true;
      }
   }

   private void trace(String what, double gap) {
      if (tracing && this.traced < 600) {
         ++this.traced;
         Vec3d v = this.getVelocity();
         McFriend.LOGGER.info("след {} | ход {}/{} {} | скорость {} | до цели {} | земля={} | упёрся={} | смотрит {} | идёт {}", new Object[]{String.format("%3d", this.traced), this.step, this.route.size(), what, String.format("%.4f", Math.sqrt(v.x * v.x + v.z * v.z)), String.format("%.3f", gap), this.isOnGround(), this.horizontalCollision, String.format("%+.0f", this.getYaw()), String.format("%+.0f", Math.toDegrees(Math.atan2(v.z, v.x)) - (double)90.0F)});
      }
   }

   private boolean lay(Move move) {
      BlockPos cell = Moves.placed(move);
      if (cell == null) {
         this.laying = false;
         return false;
      } else {
         if (move.kind() == Move.Kind.PILLAR) {
            this.lookUnderFeet(cell);
         }

         ItemStack brick = this.brick();
         if (brick.isEmpty()) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: стелить нечем, пересчитываю");
            this.laying = false;
            this.carryOn("блоки кончились");
            return true;
         } else if (!this.getWorld().getBlockState(cell).isReplaceable()) {
            this.laying = false;
            return false;
         } else if (this.layRest > 0) {
            --this.layRest;
            this.getNavigation().stop();
            Vec3d speed = this.getVelocity();
            this.setVelocity(speed.x * (double)0.5F, speed.y, speed.z * (double)0.5F);
            this.laying = true;
            return true;
         } else {
            Vec3d axis = Vec3d.ofBottomCenter(move.from());
            double off = Math.hypot(this.getX() - axis.x, this.getZ() - axis.z);
            if (move.kind() == Move.Kind.PILLAR && (this.getY() < (double)move.from().getY() + (double)1.0F || this.getVelocity().y > (double)0.0F || off > 0.3)) {
               this.laying = true;
               if (++this.stuck > 40) {
                  this.laying = false;
                  this.jammed(move);
                  this.blame(move, "не встать к столбу");
                  this.carryOn("не встать к столбу");
                  return true;
               } else {
                  this.getNavigation().stop();
                  double drift = this.getVelocity().horizontalLength();
                  if (!this.isOnGround() || !(off > 0.15) && !(drift > 0.02)) {
                     this.getMoveControl().moveTo(this.getX(), this.getY(), this.getZ(), (double)1.0F);
                     if (this.isOnGround()) {
                        this.setSprinting(false);
                        Vec3d speed = this.getVelocity();
                        this.setVelocity((double)0.0F, speed.y, (double)0.0F);
                        this.getJumpControl().setActive();
                     }

                     return true;
                  } else {
                     this.getMoveControl().moveTo(this.getX(), this.getY(), this.getZ(), (double)1.0F);
                     double vx = (axis.x - this.getX()) * (double)0.5F;
                     double vz = (axis.z - this.getZ()) * (double)0.5F;
                     double pace = Math.sqrt(vx * vx + vz * vz);
                     if (pace > 0.2) {
                        vx *= 0.2 / pace;
                        vz *= 0.2 / pace;
                     }

                     this.setVelocity(vx, this.getVelocity().y, vz);
                     return true;
                  }
               }
            } else {
               BlockPos against;
               Direction side;
               if (move.kind() == Move.Kind.STEP_OUT) {
                  against = Moves.leanOn(this.getWorld(), cell, move.from());
                  side = against == null ? null : towards(against, cell);
                  if (side != null && this.getBoundingBox().intersects(new Box(cell))) {
                     Vec3d home = Vec3d.ofBottomCenter(move.from());
                     this.laying = true;
                     this.getMoveControl().moveTo(home.x, this.getY(), home.z, (double)0.5F);
                     if (++this.stuck > 40) {
                        this.laying = false;
                        this.blame(move, "не отплыть от места под блок");
                        this.carryOn("не отплыть от места под блок");
                     }

                     return true;
                  }
               } else {
                  against = move.from().method_10074();
                  side = move.kind() == Move.Kind.PILLAR ? Direction.field_11036 : beside(move.from(), move.to());
               }

               if (side == null) {
                  this.laying = false;
                  return false;
               } else {
                  Vec3d centre = Vec3d.ofCenter(cell);
                  if (this.getEyePos().squaredDistanceTo(centre) > 10.240000000000002) {
                     this.laying = false;
                     return false;
                  } else {
                     this.getNavigation().stop();
                     if (move.kind() == Move.Kind.PILLAR) {
                        this.lookUnderFeet(cell);
                     } else if (!this.глядетьГлазами(centre, true)) {
                        this.getLookControl().lookAt(centre.x, centre.y, centre.z);
                     }

                     this.takeBrick(brick);
                     if (!this.place(this.getMainHandStack(), against, side)) {
                        McFriend.LOGGER.info(this.ярлык() + "Ходок: не дал положить блок в {} — пересчитываю", cell.toShortString());
                        this.laying = false;
                        this.carryOn("блок не лёг");
                        return true;
                     } else {
                        this.swingHand(Hand.field_5808);
                        McFriend.LOGGER.info(this.ярлык() + "Ходок: положил блок в {} ({})", cell.toShortString(), move.kind() == Move.Kind.PILLAR ? "столб" : (move.kind() == Move.Kind.STEP_OUT ? "из воды" : "мост"));
                        this.положил(cell.toImmutable());
                        this.laying = false;
                        this.applySpeed(false);
                        this.layRest = Settings.get().layPause();
                        return true;
                     }
                  }
               }
            }
         }
      }
   }

   private void takeBrick(ItemStack want) {
      if (this.getMainHandStack() != want) {
         for(int slot = 0; slot < this.bag.size(); ++slot) {
            if (this.bag.getStack(slot) == want) {
               ItemStack held = this.getMainHandStack();
               this.bag.setStack(slot, held);
               this.setStackInHand(Hand.field_5808, want);
               this.setEquipmentDropChance(EquipmentSlot.field_6173, 2.0F);
               return;
            }
         }

      }
   }

   private static Direction towards(BlockPos from, BlockPos to) {
      for(Direction side : Direction.values()) {
         if (from.method_10093(side).equals(to)) {
            return side;
         }
      }

      return null;
   }

   private static Direction beside(BlockPos from, BlockPos to) {
      for(Direction side : net.minecraft.util.math.Direction.Type.field_11062) {
         BlockPos step = from.method_10093(side);
         if (step.getX() == to.getX() && step.getZ() == to.getZ()) {
            return side;
         }
      }

      return null;
   }

   private boolean place(ItemStack stack, BlockPos against, Direction side) {
      Item var5 = stack.getItem();
      if (var5 instanceof BlockItem block) {
         Vec3d var8 = new Vec3d((double)against.getX() + (double)0.5F + (double)side.getOffsetX() * (double)0.5F, (double)against.getY() + (double)0.5F + (double)side.getOffsetY() * (double)0.5F, (double)against.getZ() + (double)0.5F + (double)side.getOffsetZ() * (double)0.5F);
         BlockHitResult hit = new BlockHitResult(var8, side, against, false);
         ItemUsageContext use = new ItemUsageContext(this.getWorld(), (PlayerEntity)null, Hand.field_5808, stack, hit) {
         };
         return block.place(new ItemPlacementContext(use)).isAccepted();
      } else {
         return false;
      }
   }

   private boolean mine(Move move) {
      if (this.fleeing) {
         this.stopDigging();
         return false;
      } else {
         this.breaking.clear();
         Moves.broken(this.getWorld(), move.from(), move.to(), (double)this.getHeight(), (double)this.getWidth(), move.kind(), this.breaking);
         if (this.breaking.isEmpty()) {
            this.stopDigging();
            return false;
         } else {
            if (move.kind() == Move.Kind.LADDER && this.isClimbing()) {
               this.getJumpControl().setActive();
            }

            BlockPos cell = (BlockPos)this.breaking.get(0);

            for(BlockPos other : this.breaking) {
               if (other.getY() > cell.getY()) {
                  cell = other;
               }
            }

            Vec3d centre = Vec3d.ofCenter(cell);
            if (this.getEyePos().squaredDistanceTo(centre) > 10.240000000000002) {
               this.stopDigging();
               return false;
            } else {
               BlockState state = this.getWorld().getBlockState(cell);
               if (!cell.equals(this.digging)) {
                  this.stopDigging();
                  this.digging = cell;
                  if (move.to().equals(move.from().method_10074())) {
                     McFriend.LOGGER.info(this.ярлык() + "Ходок: копаю ПОД СЕБЯ — {} в {}", state.getBlock().getName().getString(), cell.toShortString());
                  }

                  this.takeBestFor(state);
               }

               this.getNavigation().stop();
               this.setVelocity(this.getVelocity().multiply(0.6, (double)1.0F, 0.6));
               if (!this.глядетьГлазами(centre, true)) {
                  this.getLookControl().lookAt(centre.x, centre.y, centre.z);
               }

               double ticks = Breaking.ticks(this.getWorld(), cell, state, (LivingEntity)this);
               if (ticks >= (double)1000000.0F) {
                  McFriend.LOGGER.info(this.ярлык() + "Ходок: {} не ломается — пересчитываю", cell.toShortString());
                  this.stopDigging();
                  this.carryOn("блок не ломается");
                  return true;
               } else {
                  if (++this.sinceSwing >= 6) {
                     this.sinceSwing = 0;
                     this.swingHand(Hand.field_5808);
                     BlockSoundGroup sound = state.getSoundGroup();
                     this.getWorld().playSound((PlayerEntity)null, cell, sound.getHitSound(), SoundCategory.field_15245, (sound.getVolume() + 1.0F) / 8.0F, sound.getPitch() * 0.5F);
                     this.chips(cell, state);
                  }

                  this.digProgress += (double)1.0F / Math.max(ticks, (double)1.0F);
                  this.getWorld().setBlockBreakingInfo(this.getId(), cell, Math.min(9, (int)(this.digProgress * (double)10.0F)));
                  if (this.digProgress >= (double)1.0F) {
                     boolean armed = !this.getMainHandStack().isEmpty();
                     if (state.getHardness(this.getWorld(), cell) > 0.0F) {
                        this.getMainHandStack().damage(1, this, EquipmentSlot.field_6173);
                     }

                     this.getWorld().breakBlock(cell, true, this);
                     this.pickUp(cell);
                     this.stopDigging();
                     if (armed && this.getMainHandStack().isEmpty()) {
                        McFriend.LOGGER.info(this.ярлык() + "Ходок: инструмент сломался — пересчитываю");
                        if (!this.replan()) {
                           McFriend.LOGGER.info(this.ярлык() + "Ходок: без инструмента дороги нет, стою");
                           this.stop();
                        }
                     }
                  }

                  return true;
               }
            }
         }
      }
   }

   private void stopDigging() {
      if (this.digging != null) {
         this.getWorld().setBlockBreakingInfo(this.getId(), this.digging, -1);
         this.digging = null;
      }

      this.digProgress = (double)0.0F;
      this.sinceSwing = 0;
   }

   private void chips(BlockPos cell, BlockState state) {
      World var4 = this.getWorld();
      if (var4 instanceof ServerWorld level) {
         Vec3d var7 = Vec3d.ofCenter(cell);
         Vec3d toMe = this.getEyePos().subtract(var7);
         Direction face = Direction.getFacing(toMe.x, toMe.y, toMe.z);
         level.spawnParticles(new BlockStateParticleEffect(ParticleTypes.field_11217, state), var7.x + (double)face.getOffsetX() * 0.55, var7.y + (double)face.getOffsetY() * 0.55, var7.z + (double)face.getOffsetZ() * 0.55, 6, 0.12, 0.12, 0.12, 0.02);
      }
   }

   public void travel(Vec3d input) {
      if ((this.isTouchingWater() || this.isInLava()) && input.z > (double)0.0F) {
         super.travel(new Vec3d(input.x, input.y, this.isTouchingWater() && this.isSprinting() && !this.deepWater() ? 0.57 : (double)1.0F));
      } else {
         super.travel(input);
      }
   }

   public boolean updateMovementInFluid(TagKey<Fluid> жидкость, double сила) {
      if (жидкость != FluidTags.field_15517) {
         return super.updateMovementInFluid(жидкость, сила);
      } else {
         boolean тонко = Moves.ВОДА_ЧИНИТЬ && this.водаУНог() < 0.3;
         boolean вВоде;
         if (тонко) {
            вВоде = super.updateMovementInFluid(жидкость, (double)0.0F);
         } else if (Moves.ТЕЧЕНИЕ_ВДОЛЬ_ХОДА) {
            Vec3d толчок = this.толчокТечения();
            вВоде = super.updateMovementInFluid(жидкость, (double)0.0F);
            Vec3d вдоль = вВоде && толчок.lengthSquared() > 1.0E-10 ? this.вдольХода() : null;
            if (вдоль != null) {
               this.setVelocity(this.getVelocity().add(вдоль.multiply(толчок.dotProduct(вдоль) * Moves.ДОЛЯ_ТЕЧЕНИЯ)));
            }
         } else {
            вВоде = super.updateMovementInFluid(жидкость, сила * Math.min((double)1.0F, Moves.ДОЛЯ_ТЕЧЕНИЯ));
         }

         if (вВоде && тонко) {
            this.fluidHeight.put(FluidTags.field_15517, (double)0.0F);
            this.onLanding();
            this.extinguish();
            return false;
         } else {
            return вВоде;
         }
      }
   }

   double водаУНог() {
      Box тело = this.getBoundingBox();
      int x = MathHelper.floor(this.getX());
      int z = MathHelper.floor(this.getZ());
      BlockPos.Mutable к = new BlockPos.Mutable();
      double верх = Double.NEGATIVE_INFINITY;
      int низ = MathHelper.floor(тело.minY);

      for(int y = низ; y <= MathHelper.floor(тело.maxY); ++y) {
         к.set(x, y, z);
         FluidState вода = this.getWorld().getFluidState(к);
         if (вода.isIn(FluidTags.field_15517)) {
            верх = Math.max(верх, (double)((float)y + вода.getHeight(this.getWorld(), к)));
         }
      }

      if (верх == Double.NEGATIVE_INFINITY) {
         return (double)0.0F;
      } else {
         for(int y = низ; y >= низ - 2; --y) {
            к.set(x, y, z);
            if (!this.getWorld().getFluidState(к).isIn(FluidTags.field_15517)) {
               return y == низ ? Math.max((double)0.0F, верх - ((double)низ + (double)1.0F)) : верх - ((double)y + (double)1.0F);
            }
         }

         return (double)2.0F;
      }
   }

   Vec3d толчокТечения() {
      Box тело = this.getBoundingBox().contract(0.001);
      Vec3d сумма = Vec3d.ZERO;
      int клеток = 0;
      double глубина = (double)0.0F;
      BlockPos.Mutable к = new BlockPos.Mutable();

      for(int x = MathHelper.floor(тело.minX); x < MathHelper.ceil(тело.maxX); ++x) {
         for(int y = MathHelper.floor(тело.minY); y < MathHelper.ceil(тело.maxY); ++y) {
            for(int z = MathHelper.floor(тело.minZ); z < MathHelper.ceil(тело.maxZ); ++z) {
               к.set(x, y, z);
               FluidState вода = this.getWorld().getFluidState(к);
               if (вода.isIn(FluidTags.field_15517)) {
                  double верх = (double)((float)y + вода.getHeight(this.getWorld(), к));
                  if (!(верх < тело.minY)) {
                     глубина = Math.max(верх - тело.minY, глубина);
                     Vec3d течёт = вода.getVelocity(this.getWorld(), к);
                     сумма = сумма.add(глубина < 0.4 ? течёт.multiply(глубина) : течёт);
                     ++клеток;
                  }
               }
            }
         }
      }

      if (клеток != 0 && !(сумма.length() <= (double)0.0F)) {
         return сумма.multiply((double)1.0F / (double)клеток).normalize().multiply(0.014);
      } else {
         return Vec3d.ZERO;
      }
   }

   private Vec3d вдольХода() {
      if (!this.route.isEmpty() && this.step < this.route.size()) {
         Move ход = this.route.move(this.step);
         double x = (double)(ход.to().getX() - ход.from().getX());
         double z = (double)(ход.to().getZ() - ход.from().getZ());
         double по = Math.sqrt(x * x + z * z);
         if (по < 1.0E-6) {
            int y = ход.to().getY() - ход.from().getY();
            return y == 0 ? null : new Vec3d((double)0.0F, (double)Math.signum((float)y), (double)0.0F);
         } else {
            return new Vec3d(x / по, (double)0.0F, z / по);
         }
      } else {
         return null;
      }
   }

   private double мимоХода(Move ход) {
      double ax = (double)ход.from().getX() + (double)0.5F;
      double az = (double)ход.from().getZ() + (double)0.5F;
      double bx = (double)ход.to().getX() + (double)0.5F;
      double bz = (double)ход.to().getZ() + (double)0.5F;
      double dx = bx - ax;
      double dz = bz - az;
      double длина = dx * dx + dz * dz;
      double t = длина < 1.0E-9 ? (double)0.0F : MathHelper.clamp(((this.getX() - ax) * dx + (this.getZ() - az) * dz) / длина, (double)0.0F, (double)1.0F);
      return Math.hypot(this.getX() - (ax + dx * t), this.getZ() - (az + dz * t));
   }

   protected float getBaseMovementSpeedMultiplier() {
      return 0.825F;
   }

   private boolean ledgeAhead(Move move) {
      BlockPos to = move.to();
      if (!Terrain.wet(this.getWorld(), to)) {
         return false;
      } else {
         BlockPos under = to.method_10074();
         VoxelShape floor = this.getWorld().getBlockState(under).getCollisionShape(this.getWorld(), under);
         return !floor.isEmpty() && this.getY() < (double)under.getY() + floor.getMax(Axis.field_11052);
      }
   }

   private boolean duck(Move move) {
      int floor = move.to().getY();
      double ceiling = Math.min(this.ceiling(this.getBlockPos(), floor), this.ceiling(move.to(), floor));
      if (this.getY() + (double)this.getHeight() <= ceiling - 0.05) {
         return false;
      } else {
         Vec3d v = this.getVelocity();
         this.setVelocity(v.x, Math.min(v.y, -0.08), v.z);
         return true;
      }
   }

   private double ceiling(BlockPos column, int floor) {
      double пол = (double)this.getWidth() / (double)2.0F;

      for(int up = 1; up <= 3; ++up) {
         BlockPos cell = new BlockPos(column.getX(), floor + up, column.getZ());
         VoxelShape shape = this.getWorld().getBlockState(cell).getCollisionShape(this.getWorld(), cell);
         double низ = Double.MAX_VALUE;

         for(Box кусок : shape.getBoundingBoxes()) {
            if (кусок.maxX > (double)0.5F - пол && кусок.minX < (double)0.5F + пол && кусок.maxZ > (double)0.5F - пол && кусок.minZ < (double)0.5F + пол) {
               низ = Math.min(низ, кусок.minY);
            }
         }

         if (низ < Double.MAX_VALUE) {
            return (double)cell.getY() + низ;
         }
      }

      return Double.MAX_VALUE;
   }

   protected boolean постоять(Move move) {
      Predicate<Move> проба = (Predicate)постоятьНаСтенде.get(this.getUuid());
      return проба != null && проба.test(move);
   }

   public boolean стоит() {
      return this.стоитСейчас;
   }

   private void стоять(Move move) {
      this.стоитСейчас = true;
      this.getNavigation().stop();
      this.getMoveControl().moveTo(this.getX(), this.getY(), this.getZ(), (double)1.0F);
      Vec3d axis = Vec3d.ofBottomCenter(move.from());
      double vx = (axis.x - this.getX()) * (double)0.5F;
      double vz = (axis.z - this.getZ()) * (double)0.5F;
      double pace = Math.sqrt(vx * vx + vz * vz);
      if (pace > 0.2) {
         vx *= 0.2 / pace;
         vz *= 0.2 / pace;
      }

      this.setVelocity(vx, this.getVelocity().y, vz);
   }

   protected boolean глядетьГлазами(Vec3d куда, boolean работа) {
      return false;
   }

   protected boolean безСознания() {
      return false;
   }

   private void lookUnderFeet(BlockPos cell) {
      double yaw = Math.toRadians((double)this.bodyYaw);
      Vec3d at = Vec3d.ofCenter(cell).add(-Math.sin(yaw) * 0.3, (double)0.0F, Math.cos(yaw) * 0.3);
      if (!this.глядетьГлазами(at, true)) {
         this.getLookControl().lookAt(at.x, at.y, at.z, (float)this.getMaxLookYawChange(), 90.0F);
      }

   }

   private boolean спускСадится(Move move) {
      if (!this.isOnGround() && !this.isTouchingWater() && !this.isInLava() && !this.isClimbing() && this.спускТормозит()) {
         Vec3d цель = Vec3d.ofBottomCenter(move.to());
         double пол = Terrain.footHeight(this.getWorld(), move.to());
         double высота = this.getY() - пол;
         if (!(высота <= 0.02) && !(this.getY() > Terrain.footHeight(this.getWorld(), move.from()) + 0.01)) {
            Vec3d скорость = this.getVelocity();
            double y = высота;
            double vy = скорость.y;

            int тиков;
            for(тиков = 0; y > (double)0.0F && тиков < 60; ++тиков) {
               y += vy;
               vy = (vy - 0.08) * 0.98;
            }

            double dx = цель.x - this.getX();
            double dz = цель.z - this.getZ();
            double даль = Math.sqrt(dx * dx + dz * dz);
            double ход = скорость.horizontalLength();
            double нужно = Math.min(Math.max(ход, 0.05), даль / (double)Math.max(1, тиков));
            this.getNavigation().stop();
            this.getMoveControl().moveTo(this.getX(), this.getY(), this.getZ(), (double)1.0F);
            this.setVelocity(даль < 1.0E-4 ? (double)0.0F : dx / даль * нужно, скорость.y, даль < 1.0E-4 ? (double)0.0F : dz / даль * нужно);
            this.trace("СПУСК держу", даль);
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static boolean спускПешком(Move move) {
      return (move.kind() == Move.Kind.DESCEND || move.kind() == Move.Kind.DIG) && move.to().getY() < move.from().getY();
   }

   private boolean спускТормозит() {
      if (this.step + 1 >= this.route.size()) {
         return true;
      } else {
         Move этот = this.route.move(this.step);
         Move дальше = this.route.move(this.step + 1);
         if (дальше.kind() != Move.Kind.WALK && дальше.kind() != Move.Kind.DESCEND) {
            return true;
         } else {
            int ax = Integer.signum(этот.to().getX() - этот.from().getX());
            int az = Integer.signum(этот.to().getZ() - этот.from().getZ());
            int bx = дальше.to().getX() - дальше.from().getX();
            int bz = дальше.to().getZ() - дальше.from().getZ();
            return ax != bx || az != bz;
         }
      }
   }

   private void drive(Move move) {
      this.ногиВелиТик = this.age;
      boolean ducking = this.isTouchingWater() && this.duck(move);
      if (!ducking && this.isTouchingWater() && (this.getY() < (double)move.to().getY() - 0.3 || this.ledgeAhead(move))) {
         this.getJumpControl().setActive();
      }

      if (this.isTouchingWater() && !ducking && move.to().getY() < move.from().getY() && this.getY() > (double)move.to().getY() + 0.05) {
         this.knockDownwards();
      }

      if (this.isInLava() && this.getY() < (double)move.to().getY() - 0.3) {
         this.getJumpControl().setActive();
      }

      if (move.kind() == Move.Kind.SWIM && move.to().getY() != move.from().getY()) {
         if (move.to().getY() > move.from().getY() && this.isTouchingWater()) {
            this.getJumpControl().setActive();
         }

         if (!this.rungDone(move)) {
            this.rungDrive(move);
            return;
         }
      }

      if (move.kind() == Move.Kind.LADDER) {
         if (move.to().getY() > move.from().getY() && this.isClimbing()) {
            this.getJumpControl().setActive();
         }

         if (!this.rungDone(move)) {
            this.rungDrive(move);
            return;
         }
      }

      if (!спускПешком(move) || !this.спускСадится(move)) {
         Vec3d centre = Vec3d.ofBottomCenter(this.route.target(this.step));
         double dx = this.getX() - centre.x;
         double dz = this.getZ() - centre.z;
         this.trace(move.kind().toString(), Math.sqrt(dx * dx + dz * dz));
         this.getMoveControl().moveTo(centre.x, centre.y, centre.z, this.approach(move, dx, dz));
         if (move.kind() == Move.Kind.PILLAR) {
            this.lookUnderFeet(Moves.placed(move));
         } else {
            BlockPos впереди = this.route.target(Math.min(this.step + 2, this.route.size() - 1));
            Vec3d дорога = Vec3d.ofBottomCenter(впереди).add((double)0.0F, (double)this.getStandingEyeHeight(), (double)0.0F);
            Vec3d глаза = this.getEyePos();
            double неБлиже = (double)3.0F;
            if (дорога.distanceTo(глаза) < неБлиже) {
               double вбокX = дорога.x - глаза.x;
               double вбокZ = дорога.z - глаза.z;
               double вбок = Math.sqrt(вбокX * вбокX + вбокZ * вбокZ);
               if (вбок < 0.3) {
                  Vec3d ход = Vec3d.fromPolar(0.0F, this.getYaw());
                  вбокX = ход.x;
                  вбокZ = ход.z;
                  вбок = Math.max(1.0E-6, Math.sqrt(вбокX * вбокX + вбокZ * вбокZ));
               }

               дорога = new Vec3d(глаза.x + вбокX / вбок * неБлиже, дорога.y, глаза.z + вбокZ / вбок * неБлиже);
            }

            if (!this.глядетьГлазами(дорога, false)) {
               this.getLookControl().lookAt(centre.x, centre.y + (double)this.getStandingEyeHeight(), centre.z);
            }
         }

         double lift = Terrain.footHeight(this.getWorld(), this.route.target(this.step)) - this.getY();
         if (move.kind() == Move.Kind.ASCEND && this.isOnGround() && lift > 0.3 && dx * dx + dz * dz < 1.9599999999999997) {
            this.getJumpControl().setActive();
         }

         if (++this.stuck > 40) {
            this.jammed(move);
            this.blame(move, "застрял перед прыжком");
            this.carryOn("застрял перед прыжком");
         }

      }
   }

   private void jammed(Move move) {
      BlockPos where = this.getBlockPos();
      double floor = Terrain.footHeight(this.getWorld(), where);
      double from = Terrain.footHeight(this.getWorld(), move.from());
      double to = Terrain.footHeight(this.getWorld(), move.to());
      double rise = to - floor;
      double dx = (double)move.to().getX() + (double)0.5F - this.getX();
      double dz = (double)move.to().getZ() + (double)0.5F - this.getZ();
      double gap = Math.sqrt(dx * dx + dz * dz);
      double speed = this.getVelocity().horizontalLength();
      boolean here = where.getX() == move.from().getX() && where.getZ() == move.from().getZ();
      String why;
      if (!here) {
         why = "он не в клетке, из которой ход планировался — стоит в " + where.toShortString();
      } else if (rise > (double)1.25F) {
         why = String.format("подъём %.2f, а прыжок берёт %.2f — не допрыгнуть", rise, (double)1.25F);
      } else if (this.horizontalCollision) {
         why = "упёрся в стену и продолжает толкаться";
      } else if (speed < 0.01) {
         why = "стоит на месте, но ни во что не упёрся — его держит что-то ещё";
      } else {
         why = "идёт, но не приближается — цель хода недостижима с этого места";
      }

      McFriend.LOGGER.info(this.ярлык() + "Ходок: ЗАСТРЯЛ на ходу {} из {} | {} {} -> {}", new Object[]{this.step, this.route.size(), move.kind(), move.from().toShortString(), move.to().toShortString()});
      McFriend.LOGGER.info("   где он:     {} = клетка {}", String.format("%.2f, %.2f, %.2f", this.getX(), this.getY(), this.getZ()), where.toShortString());
      McFriend.LOGGER.info("   полы:       под ним {} | у начала хода {} | у цели {}", new Object[]{String.format("%.2f", floor), String.format("%.2f", from), String.format("%.2f", to)});
      McFriend.LOGGER.info("   подъём:     {} | переступает {} | прыжок берёт {}", new Object[]{String.format("%+.2f", rise), String.format("%.2f", this.getAttributeValue(EntityAttributes.field_47761)), String.format("%.2f", (double)1.25F)});
      McFriend.LOGGER.info("   ход:        до цели {} | скорость {} | земля {} | упёрся {}", new Object[]{String.format("%.2f", gap), String.format("%.3f", speed), this.isOnGround(), this.horizontalCollision});
      McFriend.LOGGER.info("   ВЫВОД:      {}", why);
   }

   private double approach(Move move, double dx, double dz) {
      if (this.glide() < (double)1.0F) {
         return (double)0.0F;
      } else if (this.step < this.route.size() - 1) {
         return (double)1.0F;
      } else if (move.kind() == Move.Kind.JUMP) {
         return (double)1.0F;
      } else {
         double gap = Math.sqrt(dx * dx + dz * dz);
         if (gap >= 0.9) {
            return (double)1.0F;
         } else {
            double part = (gap - 0.45) / 0.45;
            return MathHelper.clamp((double)0.5F + (double)0.5F * part, (double)0.5F, (double)1.0F);
         }
      }
   }

   private double glide() {
      if (this.isOnGround() && !this.isTouchingWater() && !this.route.isEmpty()) {
         double friction = (double)this.getWorld().getBlockState(this.getVelocityAffectingPos()).getBlock().getSlipperiness();
         if (friction <= 0.61) {
            return (double)1.0F;
         } else {
            double keep = friction * 0.91;
            double[] stop = this.nextStop();
            if (stop == null) {
               return (double)1.0F;
            } else {
               double allowed = stop[1] + stop[0] * ((double)1.0F - keep) / keep;
               double speed = this.getVelocity().horizontalLength();
               return speed > allowed ? (double)0.0F : (double)1.0F;
            }
         }
      } else {
         return (double)1.0F;
      }
   }

   private double[] nextStop() {
      double lastX = this.getX();
      double lastZ = this.getZ();
      double along = (double)0.0F;
      int i = this.step;

      while(true) {
         if (i < this.route.size() && i < this.step + 8) {
            Move move = this.route.move(i);
            if (move.kind() != Move.Kind.JUMP && move.kind() != Move.Kind.DROP) {
               Vec3d centre = Vec3d.ofBottomCenter(move.to());
               along += Math.sqrt((centre.x - lastX) * (centre.x - lastX) + (centre.z - lastZ) * (centre.z - lastZ));
               lastX = centre.x;
               lastZ = centre.z;
               if (along > (double)5.0F) {
                  return null;
               }

               if (i == this.route.size() - 1) {
                  return this.next.isEmpty() ? new double[]{along, (double)0.0F} : null;
               }

               double turn = turn(move, this.route.move(i + 1));
               if (turn >= (double)60.0F) {
                  return new double[]{along, 0.03};
               }

               if (turn >= (double)25.0F) {
                  return new double[]{along, 0.1};
               }

               ++i;
               continue;
            }

            return null;
         }

         return null;
      }
   }

   private static double turn(Move one, Move two) {
      double ax = (double)(one.to().getX() - one.from().getX());
      double az = (double)(one.to().getZ() - one.from().getZ());
      double bx = (double)(two.to().getX() - two.from().getX());
      double bz = (double)(two.to().getZ() - two.from().getZ());
      double a = Math.sqrt(ax * ax + az * az);
      double b = Math.sqrt(bx * bx + bz * bz);
      if (!(a < 1.0E-6) && !(b < 1.0E-6)) {
         double cos = MathHelper.clamp((ax * bx + az * bz) / (a * b), (double)-1.0F, (double)1.0F);
         return Math.toDegrees(Math.acos(cos));
      } else {
         return (double)0.0F;
      }
   }

   private void lookAhead() {
      if (!this.route.isEmpty() && !this.route.reached()) {
         if (this.thinking == null && this.next.isEmpty()) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: кусок кончается ({} из {}) — считаю продолжение от {}", new Object[]{this.step, this.route.size(), this.route.target(this.route.size() - 1).toShortString()});
            this.begin(this.running, "продолжение", false, true);
         }
      }
   }

   private void unfinished(Set<BlockPos> gone, Set<BlockPos> put, Set<BlockPos> dry) {
      if (this.route != null && !this.route.isEmpty()) {
         List<BlockPos> breaks = new ArrayList();
         boolean lays = this.body().laying().state() != null;

         for(int i = Math.max(0, this.step); i < this.route.size(); ++i) {
            Move move = this.route.move(i);
            if (move.kind() == Move.Kind.DRY_SHAFT) {
               gone.addAll(move.breaks());
               put.addAll(Moves.shaftWalls(this.getWorld(), move.from()));
               dry.add(move.from().toImmutable());
               dry.add(move.from().up().toImmutable());
            } else {
               breaks.clear();
               Moves.broken(this.getWorld(), move.from(), move.to(), (double)this.getHeight(), (double)this.getWidth(), move.kind(), breaks);
               gone.addAll(breaks);
               BlockPos block = Moves.placed(move);
               if (block != null && lays) {
                  put.add(block.toImmutable());
               }
            }
         }

      }
   }

   private void arrived() {
      if (this.fleeing) {
         McFriend.LOGGER.info(this.ярлык() + "Ходок: отошёл от опасности в {}", this.getBlockPos().toShortString());
         this.calm();
      } else if (this.route.reached()) {
         if (this.выходНаверх != null && !this.наверхПоход) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: выбрался наверх в {} — теперь к цели {}", this.выходНаверх.toShortString(), this.goal.toShortString());
            this.выходНаверх = null;
            this.closest = Double.MAX_VALUE;
            this.fruitless = 0;
            this.replan();
         } else {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: дошёл до {}", this.goal.toShortString());
            this.stop();
         }
      } else {
         this.carryOn("маршрут кончился, до цели не дошёл");
      }
   }

   protected boolean плывётПоДелу() {
      return false;
   }

   public boolean fleeing() {
      return this.fleeing;
   }

   protected Danger злыеРядом() {
      return Danger.NONE;
   }

   private boolean злойБлизко() {
      return СПОСОБ_ЗЛЫЕ >= 6 && this.age - this.злойДоТик <= 10 && this.злойДо < (double)16.0F;
   }

   private void угроза() {
      if (СПОСОБ_ЗЛЫЕ >= 3 && !this.fleeing && this.goal != null && this.выбираюсь <= 0 && !this.getWorld().isClient && this.age % 5 == 0) {
         boolean сЗемли = !this.leaping && (this.isOnGround() || this.isTouchingWater());
         Danger злые = this.объезжатьЗлых() ? this.злыеРядом() : Danger.NONE;
         if (!злые.есть()) {
            this.сменаНаХоду = false;
         } else {
            long сейчас = this.getWorld().getTime();
            BlockPos тут = this.getBlockPos();
            double доМеня = злые.дальность(тут);
            boolean идёт = !this.route.isEmpty() && this.step < this.route.size();
            this.злойДо = доМеня;
            this.злойДоТик = this.age;
            if (!идёт) {
               if (this.rejoinAt < 0 && сЗемли && доМеня < (СПОСОБ_ЗЛЫЕ >= 6 ? (double)10.0F : (double)16.0F) && сейчас - this.отбегВ >= 20L) {
                  this.отбег(злые, доМеня);
               }

            } else if (this.rejoinAt < 0) {
               int вход = -1;
               double тревога = СПОСОБ_ЗЛЫЕ >= 6 ? (double)10.0F : (double)16.0F;

               for(int i = this.step; i < this.route.size(); ++i) {
                  double д = злые.дальность(this.route.target(i));
                  if (д < тревога && д < доМеня - (double)1.0F) {
                     вход = i;
                     break;
                  }
               }

               if (вход >= 0 && !this.объездИдёт) {
                  if (СПОСОБ_ЗЛЫЕ != 3 && (вход != this.step || !(злые.дальность(this.route.target(this.step)) < (СПОСОБ_ЗЛЫЕ >= 6 ? (double)6.0F : (double)8.0F)))) {
                     int выход = -1;

                     for(int i = вход + 1; i < this.route.size(); ++i) {
                        if (злые.дальность(this.route.target(i)) >= (double)20.0F) {
                           выход = i;
                           break;
                        }
                     }

                     if (сейчас - this.объездВ >= (long)(выход < 0 ? 60 : 10)) {
                        this.объезд(вход, выход, сейчас);
                     }
                  } else {
                     if (сЗемли && сейчас - this.отбегВ >= 20L) {
                        this.отбег(злые, доМеня);
                     }

                  }
               }
            }
         }
      }
   }

   protected boolean объезжатьЗлых() {
      return true;
   }

   private void сменуДорогиСбросить() {
      this.объездИдёт = false;
      this.объездХвост = List.of();
      this.своя = List.of();
      this.ждуСвою = false;
   }

   private void объезд(int вход, int выход, long сейчас) {
      int резать = СПОСОБ_ЗЛЫЕ >= 6 ? Math.max(this.step, Math.min(вход - 1, this.step + 3)) : this.step;
      if (СПОСОБ_ЗЛЫЕ >= 6) {
         for(Danger злые = this.злыеРядом(); резать > this.step && злые.дальность(this.route.target(резать)) < (double)14.0F; --резать) {
         }
      }

      BlockPos от = this.route.target(резать);
      BlockPos куда = выход < 0 ? null : this.route.target(выход);
      this.объездХвост = выход < 0 ? List.of() : List.copyOf(this.route.moves().subList(выход + 1, this.route.size()));
      this.объездДошёлБы = выход >= 0 && this.route.reached();
      this.объездДоСвоей = выход >= 0;
      this.объездИдёт = true;
      this.объездВ = сейчас;
      this.сменаНаХоду = true;
      ++this.объездов;
      McFriend.LOGGER.info(this.ярлык() + "Ходок: злой у дороги (ход {} из {}) — объезд на ходу от {} {}", new Object[]{вход + 1, this.route.size(), от.toShortString(), куда == null ? "до цели: за злым своей дороги нет" : "до своей дороги в " + куда.toShortString()});
      this.next = Route.NONE;
      this.route = new Route(List.copyOf(this.route.moves().subList(0, резать + 1)), false, this.route.visited(), false, this.route.clipped());
      this.closest = Double.MAX_VALUE;
      this.fruitless = 0;
      this.ближеТик = сейчас;
      if (куда != null) {
         this.begin(this.running, "объезд", false, true, от, куда);
      } else {
         this.begin(this.running, "объезд до цели", false, true);
      }

   }

   private void отбег(Danger злые, double доМеня) {
      long сейчас = this.getWorld().getTime();
      this.отбегВ = сейчас;
      long начал = System.nanoTime();
      Route прочь = Escape.find(this.getWorld(), this.getBlockPos(), this.body(), злые, СПОСОБ_ЗЛЫЕ >= 6 ? 16 : 22, 26, 2500);
      double мс = (double)(System.nanoTime() - начал) / (double)1000000.0F;
      TickMeter.searched(мс);
      if (прочь.moves().isEmpty()) {
         McFriend.LOGGER.info(this.ярлык() + "Ходок: злой в {} бл, а отбежать некуда", String.format(Locale.ROOT, "%.0f", доМеня));
      } else {
         boolean идёт = !this.route.isEmpty() && this.step < this.route.size();
         boolean считается = СПОСОБ_ЗЛЫЕ >= 5 && !идёт && this.thinking != null && this.rejoinAt < 0 && !this.объездИдёт;
         if (СПОСОБ_ЗЛЫЕ >= 5 && !считается) {
            if (this.объездИдёт) {
               this.своя = this.объездХвост;
               this.свояДошла = this.объездДошёлБы;
            } else if (идёт) {
               List<Move> остаток = new ArrayList(this.route.moves().subList(Math.min(this.step + 1, this.route.size()), this.route.size()));
               boolean дошла = this.route.reached();
               if (!this.next.isEmpty()) {
                  остаток.addAll(this.next.moves());
                  дошла = this.next.reached();
               }

               this.своя = List.copyOf(остаток);
               this.свояДошла = дошла;
            }
         } else if (СПОСОБ_ЗЛЫЕ < 5) {
            this.своя = List.of();
         }

         if (!считается && this.thinking != null) {
            this.thinking.drop();
            this.thinking = null;
         }

         this.ждуСвою = считается;
         this.rejoinAt = -1;
         this.stopDigging();
         this.объездИдёт = false;
         this.объездХвост = List.of();
         this.сменаНаХоду = true;
         ++this.отбегов;
         this.route = new Route(прочь.moves(), false, прочь.visited(), false, 0);
         this.next = Route.NONE;
         this.ждуЗапасС = -1;
         this.step = 0;
         this.stuck = 0;
         this.traced = 0;
         this.closest = Double.MAX_VALUE;
         this.fruitless = 0;
         this.ближеТик = сейчас;
         this.running = true;
         this.applyDefaultSpeed();
         McFriend.LOGGER.info(this.ярлык() + "Ходок: злой в {} бл — отбегаю в {} ({} ходов; отбег сосчитан за {} мс в тике, клеток {}), {}", new Object[]{String.format(Locale.ROOT, "%.0f", доМеня), this.route.target(this.route.size() - 1).toShortString(), this.route.size(), String.format(Locale.ROOT, "%.1f", мс), прочь.visited(), считается ? "дорога к цели считается дальше — вернусь на неё" : (!this.своя.isEmpty() ? "потом на свою дорогу" : "дорогу к цели считаю оттуда")});
         if (!считается) {
            if (this.своя.isEmpty() || !this.вернуться()) {
               this.begin(true, "от злого", false, true);
            }
         }
      }
   }

   private boolean вернуться() {
      if (!this.своя.isEmpty() && this.goal != null) {
         Danger злые = this.злыеРядом();
         boolean идёт = !this.route.isEmpty() && this.step < this.route.size();
         BlockPos от = идёт ? this.route.target(this.route.size() - 1) : this.standingCell();
         int куда = -1;
         double лучше = Double.MAX_VALUE;

         for(int i = 0; i < this.своя.size(); ++i) {
            BlockPos клетка = ((Move)this.своя.get(i)).to();
            if (!злые.есть() || !(злые.дальность(клетка) < (double)20.0F)) {
               double д = Math.sqrt(клетка.getSquaredDistance(от));
               if (д <= лучше) {
                  лучше = д;
                  куда = i;
               }
            }
         }

         if (куда < 0) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: вся своя дорога у злых ({} ходов) — считаю новую", this.своя.size());
            this.своя = List.of();
            return false;
         } else {
            BlockPos клетка = ((Move)this.своя.get(куда)).to();
            McFriend.LOGGER.info(this.ярлык() + "Ходок: на свою дорогу — от {} до её хода {} из {} в {} ({} бл)", new Object[]{от.toShortString(), куда + 1, this.своя.size(), клетка.toShortString(), String.format(Locale.ROOT, "%.0f", лучше)});
            this.объездХвост = List.copyOf(this.своя.subList(куда + 1, this.своя.size()));
            this.объездДошёлБы = this.свояДошла;
            this.объездДоСвоей = true;
            this.объездИдёт = true;
            this.объездВ = this.getWorld().getTime();
            this.сменаНаХоду = true;
            this.next = Route.NONE;
            if (!идёт) {
               this.ждуЗапасС = this.age;
            }

            this.begin(true, "на свою дорогу", false, true, от, клетка);
            return true;
         }
      } else {
         return false;
      }
   }

   protected void fled() {
   }

   private void instinct() {
      if (++this.heatAge >= 4) {
         this.heatAge = 0;
         this.heat = Heat.of(this.getWorld());
      }

      if (this.fleeing) {
         if (!this.route.isEmpty()) {
            return;
         }

         if (this.thinking != null) {
            this.thinking.drop();
            this.thinking = null;
         }

         this.calm();
      }

      int here = this.heat.body(this.getBlockPos());
      boolean going = !this.route.isEmpty() || this.thinking != null;
      if (!this.isInLava() && here != 0) {
         if (this.наКостре()) {
            this.flee(new Campfires(this.getWorld()), 1, "стоит на костре");
         } else if (!going && here < 3) {
            this.flee("огонь ближе трёх клеток");
         } else if (going || !this.water()) {
            if (!going || !this.flooded()) {
               if (this.goal != null && !this.route.isEmpty() && this.getWorld().getTime() - this.heatReplanAt >= 20L) {
                  BlockPos hot = this.aheadHot();
                  if (hot != null && this.heatReplanCell != null && hot.getSquaredDistance(this.heatReplanCell) <= (double)4.0F && this.getWorld().getTime() - this.heatReplanAt < 200L) {
                     if (!this.heatSameSaid) {
                        this.heatSameSaid = true;
                        McFriend.LOGGER.info(this.ярлык() + "Ходок: у огня {} обхода нет — иду той же дорогой", hot.toShortString());
                     }
                  } else if (hot != null) {
                     this.heatReplanAt = this.getWorld().getTime();
                     this.heatReplanCell = hot.toImmutable();
                     this.heatSameSaid = false;
                     ++обходовОгня;
                     McFriend.LOGGER.info(this.ярлык() + "Ходок: на пути огонь у {} — ищу дорогу в обход", hot.toShortString());
                     this.replan();
                  }
               }

            }
         }
      } else {
         this.flee(this.isInLava() ? "в лаве" : "огонь в самой клетке");
      }
   }

   private boolean наКостре() {
      Box тело = this.getBoundingBox().contract(0.001);

      for(BlockPos клетка : BlockPos.iterate(BlockPos.ofFloored(тело.minX, тело.minY, тело.minZ), BlockPos.ofFloored(тело.maxX, Math.min(тело.maxY, тело.minY + (double)1.0F), тело.maxZ))) {
         if (Terrain.litCampfire(this.getWorld().getBlockState(клетка))) {
            return true;
         }
      }

      return false;
   }

   private BlockPos aheadHot() {
      int last = Math.min(this.route.size(), this.step + 6);

      for(int i = this.step; i < last; ++i) {
         BlockPos cell = this.route.target(i);
         if (this.heat.body(cell) <= 1) {
            return cell;
         }
      }

      return null;
   }

   private boolean water() {
      if (this.isTouchingWater()) {
         if (this.плывётПоДелу()) {
            return false;
         } else {
            long сейчас = this.getWorld().getTime();
            if (сейчас < this.берегИскатьВ) {
               return false;
            } else {
               final Hazard wet = Flood.wet(this.getWorld());
               final Danger злые = this.злыеРядом();
               Hazard простоВода = wet;
               if (злые.есть()) {
                  wet = new Hazard() {
                     public int body(BlockPos feet) {
                        return wet.body(feet) >= 1 && злые.дальность(feet) >= (double)8.0F ? 1 : 0;
                     }

                     public double toll(BlockPos feet, double walkCost) {
                        return wet.toll(feet, walkCost) + злые.toll(feet, walkCost);
                     }
                  };
               }

               Snapshot снимок = Snapshot.around(this.getWorld(), this.getBlockPos(), 42);
               Set<Router.Leap> нельзя = Moves.ВОДА_ЧИНИТЬ ? this.banned() : Set.of();
               Route берег = Escape.find(снимок, this.getBlockPos(), this.body(), wet, 1, 40, 6000, нельзя);
               if (берег.moves().isEmpty() && злые.есть()) {
                  берег = Escape.find(снимок, this.getBlockPos(), this.body(), простоВода, 1, 40, 6000, нельзя);
               }

               boolean отошёл = this.flee(берег, "в воде — выбираюсь на сушу");
               if (!отошёл) {
                  this.берегИскатьВ = сейчас + 20L;
               }

               return отошёл;
            }
         }
      } else {
         this.refreshFlood();
         return this.flood.flowing() && this.flood.body(this.getBlockPos()) <= 1 ? this.flee(this.flood, 3, "рядом разливается вода") : false;
      }
   }

   private boolean flooded() {
      this.refreshFlood();
      return this.flood.flowing() && this.flood.body(this.getBlockPos()) <= 1 && this.flee(this.flood, 3, "на пути разливается вода");
   }

   private void refreshFlood() {
      if (++this.floodAge >= 4) {
         World var2 = this.getWorld();
         if (var2 instanceof ServerWorld) {
            ServerWorld server = (ServerWorld)var2;
            this.floodAge = 0;
            this.flood = Flood.around(server, this.getBlockPos());
         }
      }

   }

   private void flee(String why) {
      this.flee(this.heat, 5, why);
   }

   private boolean flee(Hazard hazard, int enough, String why) {
      return this.flee(Escape.find(this.getWorld(), this.getBlockPos(), this.body(), hazard, enough), why);
   }

   private boolean flee(Route escape, String why) {
      if (escape.moves().isEmpty()) {
         if (this.getWorld().getTime() - this.nowhereAt >= 40L) {
            this.nowhereAt = this.getWorld().getTime();
            McFriend.LOGGER.info(this.ярлык() + "Ходок: ОПАСНО — {}, а отойти некуда", why);
         }

         return false;
      } else {
         if (this.goal != null && this.orderedBy != null) {
            this.resumeGoal = this.goal;
            this.resumeOwner = this.orderedBy;
         }

         if (this.thinking != null) {
            this.thinking.drop();
            this.thinking = null;
         }

         this.leaping = false;
         this.stopDigging();
         this.rejoinAt = -1;
         this.fleeing = true;
         this.goal = ((Move)escape.moves().get(escape.moves().size() - 1)).to();
         this.route = escape;
         this.next = Route.NONE;
         this.step = 0;
         this.stuck = 0;
         this.running = true;
         this.applyDefaultSpeed();
         this.fled();
         McFriend.LOGGER.info(this.ярлык() + "Ходок: ОПАСНО — {}, отхожу в {} ({} ходов)", new Object[]{why, this.goal.toShortString(), escape.moves().size()});
         return true;
      }
   }

   private BlockPos cooler(BlockPos destination) {
      Heat around = Heat.of(this.getWorld());
      if (around.body(destination) >= 3) {
         return destination;
      } else {
         Route aside = Escape.find(this.getWorld(), destination, this.body(), around);
         return aside.moves().isEmpty() ? destination : ((Move)aside.moves().get(aside.moves().size() - 1)).to();
      }
   }

   private void calm() {
      this.fleeing = false;
      BlockPos goal = this.resumeGoal;
      UUID owner = this.resumeOwner;
      this.resumeGoal = null;
      this.resumeOwner = null;
      this.stop();
      if (goal != null) {
         PlayerEntity who = owner == null ? null : this.getWorld().getPlayerByUuid(owner);
         McFriend.LOGGER.info(this.ярлык() + "Ходок: продолжаю путь к {}", goal.toShortString());
         this.sendTo(goal, who);
      }

   }

   private double maxLeap() {
      Moves.Body body = this.body();
      return Math.max((double)1.0F / body.walkCost(), Moves.airSpeed(body));
   }

   private boolean mustBrake(double ux, double uz) {
      if (this.step + 1 >= this.route.size()) {
         return true;
      } else {
         Move next = this.route.move(this.step + 1);
         double nx = (double)(next.to().getX() - next.from().getX());
         double nz = (double)(next.to().getZ() - next.from().getZ());
         double len = Math.sqrt(nx * nx + nz * nz);
         if (len < 1.0E-4) {
            return true;
         } else {
            return nx / len * ux + nz / len * uz < 0.7;
         }
      }
   }

   private void crash(Move move) {
      ++this.счёт.врезался;
      Box box = this.getBoundingBox().expand(0.02, (double)0.0F, 0.02);
      List<BlockPos> touched = new ArrayList(2);

      for(BlockPos cell : BlockPos.iterate(BlockPos.ofFloored(box.minX, box.minY, box.minZ), BlockPos.ofFloored(box.maxX, box.maxY, box.maxZ))) {
         BlockState state = this.getWorld().getBlockState(cell);
         VoxelShape shape = state.getCollisionShape(this.getWorld(), cell);
         if (!shape.isEmpty()) {
            for(Box part : shape.getBoundingBoxes()) {
               if (part.offset(cell).intersects(box)) {
                  touched.add(cell.toImmutable());
                  break;
               }
            }
         }
      }

      List<BlockPos> paid = new ArrayList(6);
      Moves.broken(this.getWorld(), move.from(), move.to(), (double)this.getHeight(), (double)this.getWidth(), move.kind(), paid);
      BlockPos guilty = null;
      boolean known = false;

      for(BlockPos cell : touched) {
         if (paid.contains(cell)) {
            guilty = cell;
            known = true;
            break;
         }

         if (guilty == null) {
            guilty = cell;
         }
      }

      Vec3d from = Vec3d.ofBottomCenter(move.from());
      double offX = this.getX() - from.x;
      double offZ = this.getZ() - from.z;
      double along = offX * this.leapX + offZ * this.leapZ;
      double side = -offX * this.leapZ + offZ * this.leapX;
      double takeoff = Terrain.footHeight(this.getWorld(), move.from());
      double landing = Terrain.footHeight(this.getWorld(), move.to());
      double flat = Math.sqrt(from.squaredDistanceTo(Vec3d.ofBottomCenter(move.to())));
      double air = move.kind() == Move.Kind.DROP ? Moves.fallTicks(takeoff - landing) : Moves.jumpTicks(landing - takeoff);
      double planned = air <= (double)0.0F ? (double)0.0F : flat / air;
      String why;
      if (guilty == null) {
         why = "коробка ни во что не упирается — упёрся кто-то другой, не блок";
      } else if (known) {
         why = "план ЗНАЛ про эту клетку и заплатил за снос, а руки её не сломали";
      } else if (this.getY() < takeoff - 0.01) {
         why = String.format("дуга ушла ниже пола отрыва на %.2f — коридор туда не смотрит", takeoff - this.getY());
      } else if (Math.abs(side) > (double)this.getWidth() / (double)2.0F) {
         why = String.format("снесло вбок на %.2f, а коридор щупал полосу шириной %.2f", Math.abs(side), this.getWidth());
      } else {
         why = "ни одна из известных причин не подходит";
      }

      McFriend.LOGGER.info(this.ярлык() + "Ходок: УДАР на тике {} | ход {} {} -> {}", new Object[]{this.airTicks, move.kind(), move.from().toShortString(), move.to().toShortString()});
      McFriend.LOGGER.info("   задел:      {}", touched.isEmpty() ? "ничего" : touched.toString());
      if (guilty != null) {
         McFriend.LOGGER.info("   это:        {} | в коридоре: {}", this.getWorld().getBlockState(guilty).getBlock().getName().getString(), known ? "ДА" : "нет");
      }

      McFriend.LOGGER.info("   где он:     {} | вбок {} | прошёл {} из {}", new Object[]{String.format("%.2f, %.2f, %.2f", this.getX(), this.getY(), this.getZ()), String.format("%+.2f", side), String.format("%.2f", along), String.format("%.2f", flat)});
      McFriend.LOGGER.info("   высота:     ноги {} | пол отрыва {} | пол посадки {}", new Object[]{String.format("%.2f", this.getY()), String.format("%.2f", takeoff), String.format("%.2f", landing)});
      McFriend.LOGGER.info("   скорость:   оторвался {} | план закладывал {}", String.format("%.3f", this.launchSpeed), String.format("%.3f", planned));
      McFriend.LOGGER.info("   ВЫВОД:      {}", why);
   }

   private void afloat(Move move) {
      if (this.reached(this.route.target(this.step))) {
         ++this.step;
         this.stuck = 0;
         if (this.step >= this.route.size()) {
            this.arrived();
         }

      } else if (this.getY() < Terrain.footHeight(this.getWorld(), move.from()) - (double)0.5F) {
         McFriend.LOGGER.info(this.ярлык() + "Ходок: сорвался в воду с {} перед прыжком, пересчитываю", move.from().toShortString());
         this.blame(move, "сорвался в воду перед прыжком");
         this.carryOn("сорвался в воду перед прыжком");
      } else if (move.kind() == Move.Kind.DROP) {
         this.drive(move);
      } else {
         if (++this.stuck > 40) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: из воды не прыгнуть на {}, пересчитываю", move.to().toShortString());
            this.blame(move, "прыжок из воды");
            this.carryOn("прыжок из воды");
         }

      }
   }

   private void leap(Move move) {
      this.ногиВелиТик = this.age;
      Vec3d landing = Vec3d.ofBottomCenter(move.to());
      double dx = landing.x - this.getX();
      double dz = landing.z - this.getZ();
      double flat = Math.sqrt(dx * dx + dz * dz);
      if (!this.leaping) {
         if (!this.isOnGround()) {
            if (this.isTouchingWater() || this.isInLava()) {
               this.afloat(move);
            }

         } else if (move.kind() == Move.Kind.DROP && this.reached(this.route.target(this.step))) {
            ++this.step;
            this.stuck = 0;
            if (this.step >= this.route.size()) {
               this.arrived();
            }

         } else {
            Vec3d from = Vec3d.ofBottomCenter(move.from());
            if (this.getY() < Terrain.footHeight(this.getWorld(), move.from()) - (double)0.5F) {
               McFriend.LOGGER.info(this.ярлык() + "Ходок: сорвался с {} перед прыжком, пересчитываю", move.from().toShortString());
               this.blame(move, "сорвался с кромки перед прыжком");
               this.carryOn("сорвался с кромки перед прыжком");
            } else {
               double lineX = landing.x - from.x;
               double lineZ = landing.z - from.z;
               double lineLen = Math.sqrt(lineX * lineX + lineZ * lineZ);
               double ux = lineLen < 1.0E-4 ? (double)0.0F : lineX / lineLen;
               double uz = lineLen < 1.0E-4 ? (double)0.0F : lineZ / lineLen;
               double offX = this.getX() - from.x;
               double offZ = this.getZ() - from.z;
               double along = offX * ux + offZ * uz;
               double side = -offX * uz + offZ * ux;
               double edge = Terrain.footingReach(this.getWorld(), move.from(), ux, uz) + (double)this.getWidth() / (double)2.0F - 0.1 - this.maxLeap();
               edge = Math.max((double)0.0F, edge);
               double rise = Terrain.footHeight(this.getWorld(), move.to()) - this.getY();
               boolean sliding = move.kind() == Move.Kind.DROP;
               double air = Math.ceil(sliding ? Moves.fallTicks(-rise) : Moves.jumpTicks(rise));
               double ceiling = sliding ? (double)1.0F / this.body().walkCost() : this.maxLeap();
               boolean enough = flat <= air * ceiling * 0.9;
               boolean crooked = Math.abs(side) > 0.15;
               if ((crooked || !enough) && along < edge) {
                  double aimX = from.x + ux * edge;
                  double aimZ = from.z + uz * edge;
                  this.getMoveControl().moveTo(aimX, from.y, aimZ, (double)1.0F);
                  Vec3d кромка = new Vec3d(aimX, from.y + (double)this.getStandingEyeHeight(), aimZ);
                  Vec3d глазаСейчас = this.getEyePos();
                  if (кромка.distanceTo(глазаСейчас) < (double)3.0F) {
                     кромка = new Vec3d(глазаСейчас.x + ux * (double)3.0F, кромка.y, глазаСейчас.z + uz * (double)3.0F);
                  }

                  if (!this.глядетьГлазами(кромка, false)) {
                     this.getLookControl().lookAt(кромка.x, кромка.y, кромка.z);
                  }

                  Object[] var10002 = new Object[]{edge - along};
                  this.trace("К КРОМКЕ до неё " + String.format("%.2f", var10002), flat);
               } else {
                  double need = flat / air;
                  double have = this.getVelocity().horizontalLength();
                  double landRoom = Math.max((double)0.0F, Terrain.footingReach(this.getWorld(), move.to(), ux, uz) + (double)this.getWidth() / (double)2.0F - 0.1);
                  double roomy = (flat + landRoom) / air;
                  double speed = flat < 1.0E-4 ? (double)0.0F : MathHelper.clamp(Math.min(Math.max(need, have), roomy), 0.15, ceiling);
                  float yaw = (float)(MathHelper.atan2(dz, dx) * (180D / Math.PI)) - 90.0F;
                  this.setYaw(yaw);
                  this.setBodyYaw(yaw);
                  if (!this.глядетьГлазами(this.getEyePos().add(Vec3d.fromPolar(0.0F, yaw).multiply((double)4.0F)), false)) {
                     this.headYaw = yaw;
                  }

                  this.setVelocity(flat < 1.0E-4 ? (double)0.0F : dx / flat * speed, sliding ? this.getVelocity().y : 0.42, flat < 1.0E-4 ? (double)0.0F : dz / flat * speed);
                  this.velocityDirty = true;
                  this.leaping = true;
                  this.airTicks = 0;
                  this.leftGround = false;
                  this.crashed = false;
                  this.launchSpeed = speed;
                  if (sliding) {
                     ++this.счёт.сходов;
                  } else {
                     ++this.счёт.прыжков;
                  }

                  this.braking = this.mustBrake(ux, uz);
                  this.leapX = flat < 1.0E-4 ? (double)0.0F : dx / flat;
                  this.leapZ = flat < 1.0E-4 ? (double)0.0F : dz / flat;
                  this.trace("ОТРЫВ", flat);
                  McFriend.LOGGER.info("Ходок: ОТРЫВ {} -> {} | мимо середины {} | вбок {} | лететь {} | скорость {} | полёт {} тиков (было бы 11,0) | тормоз={}", new Object[]{move.from().toShortString(), move.to().toShortString(), String.format("%+.3f", along), String.format("%+.3f", side), String.format("%.2f", flat), String.format("%.3f", speed), String.format("%.1f", air), this.braking});
               }
            }
         }
      } else {
         ++this.airTicks;
         this.trace("полёт", flat);
         if (!this.isOnGround()) {
            this.leftGround = true;
         }

         if ((this.isOnGround() || this.isTouchingWater()) && this.airTicks > 2 && this.leftGround) {
            this.leaping = false;
            this.crashed = false;
            if (flat < (double)0.75F) {
               ++this.step;
               this.stuck = 0;
               if (this.step >= this.route.size()) {
                  this.arrived();
               }
            } else {
               ++this.счёт.промахов;
               McFriend.LOGGER.info(this.ярлык() + "Ходок: промахнулся мимо {}, не долетел {} бл", move.to().toShortString(), String.format("%.1f", flat));
               this.missed = move;
               this.blame(move, "промахнулся мимо посадки");
               if (!this.rejoin()) {
                  this.carryOn("промахнулся мимо посадки");
               }
            }

         } else if (this.airTicks > 40) {
            ++this.счёт.завис;
            this.leaping = false;
            McFriend.LOGGER.info(this.ярлык() + "Ходок: завис в воздухе, пересчитываю");
            this.carryOn("завис в воздухе");
         } else if (this.horizontalCollision && !this.crashed) {
            this.crashed = true;
            this.crash(move);
         } else if (!this.crashed) {
            double ahead = dx * this.leapX + dz * this.leapZ;
            if (ahead > 1.0E-4) {
               double speed = this.braking ? Math.min(this.launchSpeed, ahead / (double)2.0F) : this.launchSpeed;
               Vec3d velocity = this.getVelocity();
               this.setVelocity(this.leapX * speed, velocity.y, this.leapZ * speed);
            }

         }
      }
   }

   public boolean damage(DamageSource source, float amount) {
      if (!this.getWorld().isClient) {
         McFriend.LOGGER.info(this.ярлык() + "Ходок: УРОН {} от «{}» | здоровье {} -> {} | стоял {} | ход {} из {} | в прыжке={}", new Object[]{String.format("%.1f", amount), source.getName(), String.format("%.1f", this.getHealth()), String.format("%.1f", Math.max(0.0F, this.getHealth() - amount)), this.getBlockPos().toShortString(), this.step, this.route.size(), this.leaping});
      }

      return super.damage(source, amount);
   }

   protected boolean hasWaterDoor() {
      return false;
   }

   private boolean отдышаться() {
      World level = this.getWorld();
      if (this.пузырь != null) {
         boolean цела = level.getBlockState(this.пузырь).getBlock() instanceof DoorBlock;
         if (цела && this.getAir() < this.getMaxAir()) {
            if (this.isSubmergedIn(FluidTags.field_15517)) {
               if (++this.пузырьМокро > 20) {
                  McFriend.LOGGER.info(this.ярлык() + "Ходок: в пузыре {} голова в воде (воздуха {}) — пузырь не вышел, решаю заново", this.пузырь.toShortString(), this.getAir());
                  this.пузырь = null;
                  this.пузырьМокро = 0;
                  return false;
               }
            } else {
               this.пузырьМокро = 0;
            }

            this.держаться();
            return true;
         } else {
            Logger var19 = McFriend.LOGGER;
            String var20 = this.ярлык();
            var19.info(var20 + "Ходок: {} в {} — иду дальше", цела ? "отдышался" : "пузыря нет", this.пузырь.toShortString());
            this.пузырь = null;
            this.пузырьМокро = 0;
            this.carryOn("отдышался");
            return false;
         }
      } else if (!this.hasWaterDoor()) {
         return false;
      } else {
         if (this.доПолного) {
            if (this.getAir() >= this.getMaxAir() || this.isOnGround() && !this.isTouchingWater()) {
               this.доПолного = false;
               McFriend.LOGGER.info(this.ярлык() + "Ходок: отдышался наверху ({} из {}) — снова в путь", this.getAir(), this.getMaxAir());
               if (this.goal != null) {
                  this.carryOn("отдышался наверху");
               }

               return false;
            }

            if (!this.упёрсяВверх()) {
               this.наверх();
               return true;
            }
         }

         if (!this.isSubmergedIn(FluidTags.field_15517)) {
            this.ныряю = false;
            return false;
         } else {
            int воздух = this.getAir();
            BlockPos at = this.getBlockPos();
            int дно = this.доДна(at);
            boolean мало = воздух < this.getMaxAir() / 3;
            if (!this.ныряю) {
               int ходов = this.ходовДоПередышки();
               int поПути = ходов < 0 ? 1000000 : ходов * 10 + 30;
               if (дно == 0) {
                  boolean впереди = this.step < this.route.size();
                  if (!мало && (!впереди || поПути <= воздух || воздух >= this.getMaxAir() - 20)) {
                     return false;
                  }

                  return this.пузырьТут(at, воздух);
               }

               if (поПути <= воздух) {
                  return false;
               }
            }

            int поверхность = level.getTime() < this.вверхЗакрыто ? -1 : this.доПоверхности(at);
            int вниз = дно < 0 ? 1000000 : this.воздухаНа(дно, 0.19);
            int вверх = поверхность < 0 ? 1000000 : this.воздухаНа(поверхность, 0.15);
            boolean можноВниз = вниз < 1000000 && вниз <= воздух + (this.ныряю ? 30 : 0);
            boolean можноВверх = вверх <= воздух;
            boolean кДну = this.маршрутГлубже(at) ? можноВниз || !можноВверх && вниз < 1000000 && вниз <= вверх : вниз < вверх && (можноВниз || !можноВверх);
            int надо = кДну ? вниз : вверх;
            boolean пора = this.ныряю || мало || надо < 1000000 && воздух <= надо + 20;
            if (!пора) {
               return false;
            } else if (дно == 0) {
               return this.пузырьТут(at, воздух);
            } else if (кДну) {
               if (!this.ныряю) {
                  Logger var10000 = McFriend.LOGGER;
                  String var10001 = this.ярлык();
                  var10000.info(var10001 + "Ходок: воздуха {} из {}, до дна {} бл — {}, иду ко дну за пузырём", new Object[]{воздух, this.getMaxAir(), дно, можноВниз ? "успею" : "не успеть никуда, ко дну ближе"});
                  this.ныряю = true;
               }

               this.кСередине();
               Vec3d v = this.getVelocity();
               this.setVelocity(v.x, Math.min(v.y, (double)0.0F), v.z);
               this.knockDownwards();
               return true;
            } else {
               McFriend.LOGGER.info(this.ярлык() + "Ходок: воздуха {} из {}, до дна {}, до поверхности {} — {}, наверх и дышать до полного", new Object[]{воздух, this.getMaxAir(), дно < 0 ? "не найти" : дно + " бл", поверхность < 0 ? "не выплыть" : поверхность + " бл", можноВверх ? "ко дну не успею" : "не успеть никуда, наверх ближе"});
               this.ныряю = false;
               this.доПолного = true;
               this.всплылY = this.getY();
               this.всплылТиков = 0;
               this.наверх();
               return true;
            }
         }
      }
   }

   private int воздухаНа(int блоков, double заТик) {
      return (int)Math.ceil((double)блоков / заТик) + 30;
   }

   private int ходовДоПередышки() {
      int last = Math.min(this.route.size(), this.step + 40);

      for(int i = this.step; i < last; ++i) {
         if (this.передышка(this.route.move(i))) {
            return i - this.step + 1;
         }
      }

      return -1;
   }

   private boolean маршрутГлубже(BlockPos at) {
      if (!this.route.isEmpty() && this.step < this.route.size()) {
         int last = Math.min(this.route.size(), this.step + 40);

         for(int i = this.step; i < last; ++i) {
            Move move = this.route.move(i);
            if (move.to().getY() < at.getY()) {
               return true;
            }

            if (this.передышка(move)) {
               return false;
            }
         }

         return false;
      } else {
         return this.goal != null && this.goal.getY() < at.getY();
      }
   }

   private boolean передышка(Move move) {
      World level = this.getWorld();
      BlockPos head = move.to().up();
      boolean var10000;
      switch (move.kind()) {
         case DIG:
         case BRIDGE:
         case PILLAR:
         case DRY_SHAFT:
         case DOOR:
            var10000 = true;
            break;
         case STEP_OUT:
         default:
            var10000 = false;
      }

      boolean работа = var10000;
      return работа || this.дверьСтанет(move.to()) || level.getFluidState(head).isEmpty() && level.getBlockState(head).getCollisionShape(level, head).isEmpty();
   }

   private boolean пузырьТут(BlockPos at, int воздух) {
      if (this.getEyeY() > (double)at.getY() + 1.9) {
         this.кСередине();
         Vec3d v = this.getVelocity();
         this.setVelocity(v.x, Math.min(v.y, (double)0.0F), v.z);
         this.knockDownwards();
         return true;
      } else if (this.дверь(at)) {
         McFriend.LOGGER.info(this.ярлык() + "Ходок: воздуха {} из {} — дверь-пузырь в {}", new Object[]{воздух, this.getMaxAir(), at.toShortString()});
         this.ныряю = false;
         this.пузырь = at;
         this.держаться();
         return true;
      } else {
         this.кСередине();
         return true;
      }
   }

   private boolean упёрсяВверх() {
      if (this.isSubmergedIn(FluidTags.field_15517) && !(this.getY() > this.всплылY + 0.3)) {
         if (++this.всплылТиков <= 20) {
            return false;
         } else {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: всплываю, а выше не поднимаюсь ({}, воздуха {}) — наверх тут не выплыть, ищу дно", this.getBlockPos().toShortString(), this.getAir());
            this.вверхЗакрыто = this.getWorld().getTime() + 200L;
            this.доПолного = false;
            this.всплылТиков = 0;
            return true;
         }
      } else {
         this.всплылY = this.getY();
         this.всплылТиков = 0;
         return false;
      }
   }

   private int доДна(BlockPos at) {
      World level = this.getWorld();

      for(int d = 0; d <= 64; ++d) {
         BlockPos cell = at.method_10087(d);
         if (this.дверьСтанет(cell)) {
            return d;
         }

         if (level.getFluidState(cell).isEmpty() && !level.getBlockState(cell).isReplaceable()) {
            return -1;
         }
      }

      return -1;
   }

   private int доПоверхности(BlockPos at) {
      World level = this.getWorld();

      for(int n = 0; n < 64; ++n) {
         BlockPos cell = at.up(1 + n);
         if (level.getFluidState(cell).isEmpty()) {
            return level.getBlockState(cell).getCollisionShape(level, cell).isEmpty() ? n : -1;
         }
      }

      return -1;
   }

   private void кСередине() {
      BlockPos at = this.getBlockPos();
      this.getNavigation().stop();
      this.getMoveControl().moveTo(this.getX(), this.getY(), this.getZ(), (double)1.0F);
      Vec3d v = this.getVelocity();
      this.setVelocity(MathHelper.clamp(((double)at.getX() + (double)0.5F - this.getX()) * (double)0.5F, -0.1, 0.1), v.y, MathHelper.clamp(((double)at.getZ() + (double)0.5F - this.getZ()) * (double)0.5F, -0.1, 0.1));
   }

   private void наверх() {
      this.кСередине();
      this.getJumpControl().setActive();
   }

   private void наПлаву() {
      if (this.isTouchingWater() && this.getFluidHeight(FluidTags.field_15517) > this.getSwimHeight()) {
         this.getJumpControl().setActive();
      }

   }

   private void держаться() {
      this.getNavigation().stop();
      this.getMoveControl().moveTo(this.getX(), this.getY(), this.getZ(), (double)1.0F);
      Vec3d v = this.getVelocity();
      this.setVelocity((double)0.0F, Math.min(v.y, (double)0.0F), (double)0.0F);
   }

   private boolean дверьСтанет(BlockPos at) {
      World level = this.getWorld();
      BlockPos below = at.method_10074();
      return level.getBlockState(below).isSideSolidFullSquare(level, below, Direction.field_11036) && (level.getBlockState(at).isReplaceable() || !level.getFluidState(at).isEmpty()) && (level.getBlockState(at.up()).isReplaceable() || !level.getFluidState(at.up()).isEmpty());
   }

   private boolean дверь(BlockPos at) {
      World level = this.getWorld();
      List<Box> выход = this.выходИзКлетки(at);

      for(int строго = 1; строго >= 0; --строго) {
         for(Direction side : net.minecraft.util.math.Direction.Type.field_11062) {
            BlockState низ = (BlockState)((BlockState)((BlockState)Blocks.field_10149.getDefaultState().with(DoorBlock.FACING, side)).with(DoorBlock.OPEN, true)).with(DoorBlock.HALF, DoubleBlockHalf.field_12607);
            if (!this.створкаЗадевает(низ, at, List.of(this.getBoundingBox().contract(0.01))) && (строго != 1 || !this.створкаЗадевает(низ, at, выход))) {
               level.setBlockState(at, низ, 3);
               level.setBlockState(at.up(), (BlockState)низ.with(DoorBlock.HALF, DoubleBlockHalf.field_12609), 3);
               this.своиДвери.addLast(at.toImmutable());

               while(this.своиДвери.size() > 16) {
                  this.своиДвери.removeFirst();
               }

               this.swingHand(Hand.field_5808);
               level.playSound((PlayerEntity)null, at, низ.getSoundGroup().getPlaceSound(), SoundCategory.field_15245, 1.0F, 1.0F);
               return true;
            }
         }
      }

      return false;
   }

   private List<Box> выходИзКлетки(BlockPos at) {
      int dx = 0;
      int dz = 0;

      for(int i = this.step; i < Math.min(this.route.size(), this.step + 4) && dx == 0 && dz == 0; ++i) {
         BlockPos to = this.route.move(i).to();
         dx = Integer.signum(to.getX() - at.getX());
         dz = Integer.signum(to.getZ() - at.getZ());
      }

      if (dx == 0 && dz == 0 && this.goal != null) {
         dx = Integer.signum(this.goal.getX() - at.getX());
         dz = Integer.signum(this.goal.getZ() - at.getZ());
      }

      return this.полосыВыхода(at, dx, dz);
   }

   private List<Box> полосыВыхода(BlockPos at, int dx, int dz) {
      List<Box> зоны = new ArrayList();
      double x = (double)at.getX();
      double y = (double)at.getY();
      double z = (double)at.getZ();
      double пол = (double)this.getWidth() / (double)2.0F;
      if (dx != 0) {
         зоны.add(new Box(dx < 0 ? x : x + (double)1.0F - пол, y, z + (double)0.5F - пол, dx < 0 ? x + пол : x + (double)1.0F, y + (double)2.0F, z + (double)0.5F + пол));
      }

      if (dz != 0) {
         зоны.add(new Box(x + (double)0.5F - пол, y, dz < 0 ? z : z + (double)1.0F - пол, x + (double)0.5F + пол, y + (double)2.0F, dz < 0 ? z + пол : z + (double)1.0F));
      }

      return зоны;
   }

   private boolean створкаЗадевает(BlockState низ, BlockPos at, List<Box> коробки) {
      for(Box створка : низ.getCollisionShape(this.getWorld(), at).offset((double)at.getX(), (double)at.getY(), (double)at.getZ()).getBoundingBoxes()) {
         Box верх = створка.offset((double)0.0F, (double)1.0F, (double)0.0F);

         for(Box к : коробки) {
            if (створка.intersects(к) || верх.intersects(к)) {
               return true;
            }
         }
      }

      return false;
   }

   private void створкуСДороги(Move move) {
      World level = this.getWorld();
      BlockPos at = this.getBlockPos();
      BlockState тут = level.getBlockState(at);
      if (тут.isOf(Blocks.field_10149)) {
         BlockPos низГде = тут.get(DoorBlock.HALF) == DoubleBlockHalf.field_12609 ? at.method_10074() : at;
         BlockState низ = level.getBlockState(низГде);
         if (низ.isOf(Blocks.field_10149) && this.своиДвери.contains(низГде)) {
            int dx = Integer.signum(move.to().getX() - at.getX());
            int dz = Integer.signum(move.to().getZ() - at.getZ());
            if (dx != 0 || dz != 0) {
               List<Box> выход = this.полосыВыхода(низГде, dx, dz);
               if (this.створкаЗадевает(низ, низГде, выход)) {
                  List<Box> тело = List.of(this.getBoundingBox().contract(0.01));

                  for(Direction side : net.minecraft.util.math.Direction.Type.field_11062) {
                     BlockState другой = (BlockState)низ.with(DoorBlock.FACING, side);
                     if (!this.створкаЗадевает(другой, низГде, выход) && !this.створкаЗадевает(другой, низГде, тело)) {
                        level.setBlockState(низГде, другой, 3);
                        level.setBlockState(низГде.up(), (BlockState)другой.with(DoorBlock.HALF, DoubleBlockHalf.field_12609), 3);
                        McFriend.LOGGER.info(this.ярлык() + "Ходок: створка двери в {} на дороге ({} {}) — повернул дверь", new Object[]{низГде.toShortString(), move.kind(), move.to().toShortString()});
                        return;
                     }
                  }

               }
            }
         }
      }
   }

   private boolean dryShaft(Move move) {
      BlockPos at = move.from();
      World level = this.getWorld();
      if (!at.equals(this.шахтаГде)) {
         this.шахтаГде = at;
         this.шахтаШаг = 0;
         this.шахтаПауза = 0;
      }

      if (this.шахтаШаг == 0) {
         if (level.getBlockState(at).isAir() && level.getBlockState(at.up()).isAir()) {
            this.шахтаШаг = 3;
            return false;
         } else {
            Vec3d середина = Vec3d.ofBottomCenter(at);
            if (!this.дверьСтанет(at)) {
               McFriend.LOGGER.info(this.ярлык() + "Ходок: сухая шахта в {} — двери не на что встать, пересчитываю", at.toShortString());
               this.carryOn("сухая шахта: двери не на что встать");
               return true;
            } else if (!this.дверь(at)) {
               this.getMoveControl().moveTo(середина.x, this.getY(), середина.z, (double)0.5F);
               return true;
            } else {
               McFriend.LOGGER.info(this.ярлык() + "Ходок: сухая шахта в {} — дверь-пузырь, обкладываю землёй", at.toShortString());
               this.шахтаШаг = 1;
               this.шахтаПауза = 0;
               this.держаться();
               return true;
            }
         }
      } else if (this.шахтаШаг == 1) {
         this.держаться();
         if (++this.шахтаПауза < Settings.get().layPause()) {
            return true;
         } else {
            this.шахтаПауза = 0;
            List<BlockPos> стенки = Moves.shaftWalls(level, at);
            if (!стенки.isEmpty()) {
               BlockPos стенка = (BlockPos)стенки.get(0);
               BlockState земля = Blocks.field_10566.getDefaultState();
               level.setBlockState(стенка, земля, 3);
               this.swingHand(Hand.field_5808);
               level.playSound((PlayerEntity)null, стенка, земля.getSoundGroup().getPlaceSound(), SoundCategory.field_15245, 1.0F, 0.8F);
               if (!this.глядетьГлазами(Vec3d.ofCenter(стенка), true)) {
                  this.getLookControl().lookAt(Vec3d.ofCenter(стенка));
               }

               return true;
            } else {
               level.removeBlock(at, false);
               if (level.getBlockState(at.up()).getBlock() instanceof DoorBlock) {
                  level.removeBlock(at.up(), false);
               }

               this.шахтаШаг = 2;
               return true;
            }
         }
      } else {
         if (this.шахтаШаг == 2) {
            if (!level.getFluidState(at).isEmpty() || !level.getFluidState(at.up()).isEmpty()) {
               McFriend.LOGGER.info(this.ярлык() + "Ходок: сухая шахта в {} — натекло, ещё раз", at.toShortString());
               this.шахтаШаг = 0;
               return true;
            }

            McFriend.LOGGER.info(this.ярлык() + "Ходок: сухая шахта в {} — сухо, копаю дно", at.toShortString());
            this.шахтаШаг = 3;
         }

         return false;
      }
   }

   private void report() {
      if (++this.sinceReport >= 10) {
         World var2 = this.getWorld();
         if (var2 instanceof ServerWorld) {
            ServerWorld server = (ServerWorld)var2;
            this.sinceReport = 0;
            RouteReport var5 = new RouteReport(this.getId(), this.route.positions(), kinds(this.route), this.step, this.goal, 0, this.searchMillis, this.searchCells);

            for(ServerPlayerEntity player : server.getPlayers()) {
               if (player.squaredDistanceTo(this) < (double)4096.0F) {
                  ServerPlayNetworking.send(player, var5);
               }
            }

            return;
         }
      }

   }

   private static List<Integer> kinds(Route route) {
      List<Integer> out = new ArrayList(route.size());

      for(Move move : route.moves()) {
         out.add(move.kind().ordinal());
      }

      return out;
   }

   public static enum Mode {
      FULL("полный"),
      DIRECTION("по направлению");

      private final String name;

      private Mode(String name) {
         this.name = name;
      }

      public String label() {
         return this.name;
      }

      // $FF: synthetic method
      private static Mode[] $values() {
         return new Mode[]{FULL, DIRECTION};
      }
   }

   public static final class Счёт {
      public int прыжков;
      public int сходов;
      public int промахов;
      public int врезался;
      public int завис;
      public final Map<String, Integer> пересчётов = new TreeMap();
   }

   private static record Tally(int times, long until) {
   }
}
