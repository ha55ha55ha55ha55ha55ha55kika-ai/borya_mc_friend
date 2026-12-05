package net.donila.friend.entity;

import net.minecraft.block.BlockState;
import net.minecraft.entity.AreaEffectCloudEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.control.BodyControl;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier.Operation;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.thrown.PotionEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.PickaxeItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.PositionFlag;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction.Axis;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.TeleportTarget;
import net.minecraft.world.World;
import net.minecraft.world.event.listener.EntityGameEventHandler;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.debug.ActionLog;
import net.donila.friend.debug.Panel;
import net.donila.friend.debug.WeatherPanel;
import net.donila.friend.debug.Откуда;
import net.donila.friend.diary.Diary;
import net.donila.friend.diary.When;
import net.donila.friend.diary.Where;
import net.donila.friend.drop.Drops;
import net.donila.friend.face.Eyes;
import net.donila.friend.face.Faced;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeEvents;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.meter.Meter;
import net.donila.friend.meter.Meters;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.mind.Settings;
import net.donila.friend.move.Danger;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Terrain;
import net.donila.friend.note.Notes;
import net.donila.friend.perception.Ears;
import net.donila.friend.perception.Weather;
import net.donila.friend.skills.BoryaProgress;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.talk.Bubble;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Met;
import net.donila.friend.talk.Remark;
import net.donila.friend.talk.Said;
import net.donila.friend.talk.Speaks;
import net.donila.friend.talk.Talk;
import net.donila.friend.talk.TalkPanel;
import net.donila.friend.task.Ashore;
import net.donila.friend.task.Boom;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.Faint;
import net.donila.friend.task.Fear;
import net.donila.friend.task.Fight;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.HomeIdle;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.RainTalk;
import net.donila.friend.task.Shelter;
import net.donila.friend.task.Sights;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Task;
import net.donila.friend.task.Tasks;
import net.donila.friend.task.Teleport;
import net.donila.friend.task.TiredTalk;
import net.donila.friend.task.Watched;
import net.donila.friend.task.Water;
import net.donila.friend.task.Wood;
import net.donila.friend.task.Броски;
import net.donila.friend.task.Голод;
import net.donila.friend.task.ДержитРыбу;
import net.donila.friend.task.ДолгийБег;
import net.donila.friend.task.ДругойМир;
import net.donila.friend.task.Замурован;
import net.donila.friend.task.ЗапасБлоков;
import net.donila.friend.task.ЗапасДерева;
import net.donila.friend.task.ЗапасЖелеза;
import net.donila.friend.task.Инвентарь;
import net.donila.friend.task.Кирка;
import net.donila.friend.task.ПодЗемлёй;
import net.donila.friend.task.Поесть;
import net.donila.friend.task.ПоказываетРуду;
import net.donila.friend.task.Получил;
import net.donila.friend.task.Постройка;
import net.donila.friend.task.Постройки;
import net.donila.friend.task.Разглядывает;
import net.donila.friend.task.Разлука;
import net.donila.friend.task.Роща;
import net.donila.friend.task.Рыба;
import net.donila.friend.task.СвояШахта;
import net.donila.friend.task.Снаряжение;
import net.donila.friend.task.Теснота;
import net.donila.friend.task.УВхода;
import net.donila.friend.task.Цветок;
import net.donila.friend.task.Цветы;
import net.donila.friend.task.Ценности;
import net.donila.friend.task.Шахта;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wood.Request;

public class BoryaEntity extends WalkerEntity implements Faced, Speaks {
   private static final TrackedData<NbtCompound> FACE;
   private final Eyes eyes;
   private static final TrackedData<NbtCompound> SAYS;
   private static final TrackedData<Integer> VEIN;
   private static final TrackedData<Float> VEIN_HOLD;
   private static final TrackedData<Integer> LIE;
   private static final TrackedData<Boolean> SHOWS;
   private static final TrackedData<Boolean> LOOKS;
   private static final TrackedData<Boolean> TIGHT;
   private int теснотаДо;
   private int осматриваетсяДо;
   private static final TrackedData<Float> HUNT;
   private final Bubble bubble;
   private final Said said;
   private final Met met;
   private Identifier велено;
   private long веленоКогда;
   private boolean присел;
   private static final double СДВИНУЛИ = (double)0.5F;
   private Vec3d гдеПрисел;
   private boolean крадётся;
   ChunkPos билетГде;
   int билетРадиус;
   private boolean вЩитСейчас;
   private static final double ПЫЛЬ_ОТ = 0.1;
   private long щитНельзяДо;
   private String щитГде;
   private long отпустилВ;
   private static final Identifier ЩИТ_МЕДЛЕННО;
   private final ArrayDeque<UUID> стрелыВНего;
   private long взрывомВ;
   public static final float ЗЕЛЬЯ_СЛАБЕЕ = 2.5F;
   private long больноВ;
   private boolean горел;
   public static final int НЕ_ДО_РАЗГОВОРОВ = 60;
   private final Meters meters;
   private final Tiredness усталость;
   private final TiredTalk обУсталости;
   private boolean обморокСохранён;
   private List<BlockPos> нораОткрыть;
   private List<BlockPos> нораВход;
   private boolean нораСтоя;
   private BlockPos ждётНочиУ;
   private long разбудилиВ;
   private boolean разбудилиДоУтра;
   private boolean разбудилиБезСил;
   private final Object ворчание;
   private PlayerEntity ворчитНа;
   private static final double ВОРЧАТЬ_ДАЛЬ = (double)16.0F;
   private int ударовВоСне;
   private long ударыВоСнеС;
   private long обиделсяДо;
   public static final long УДАРЫ_ОКНО = 2400L;
   private UUID дуетсяНа;
   private long дуетсяДо;
   private long обидаЗаСтенуДо;
   private long обидаЗаДобычуДо;
   private long обидаЗаВодуДо;
   private long обидаЗаПечкуДо;
   private UUID толкнулКто;
   private long толкнулВ;
   private PlayerEntity сдачиКому;
   private long сдачиВ;
   private static final double СДАЧИ_ДОСТАТЬ = (double)3.5F;
   private static final int СДАЧИ_ВСТАТЬ = 6;
   private static final int СДАЧИ_ЖДАТЬ = 160;
   private static final double СДАЧИ_ДОГОНЯТЬ = (double)16.0F;
   private static final int СДАЧИ_ДОГОНЯТЬ_ТИКОВ = 200;
   private long сдачиДогоняетС;
   private Identifier подойдёшьВид;
   private PlayerEntity подойдёшьКому;
   private long подойдёшьДо;
   public static final double ПОДОЙДЁШЬ_БЛИЖЕ = (double)5.0F;
   private static final long НЕ_ДОГНАЛ_ПОМНИТ = 2400L;
   private Vec3d смотрюНа;
   private Object смотрюЧья;
   private long смотрюЖдатьДо;
   private boolean смотрюНачал;
   private Object ответ;
   private PlayerEntity отвечаю;
   private long отвечаюС;
   private long отвечаюДоехал;
   private long отвечаюВ;
   static final int ОТВЕТ_ЖДЁТ = 200;
   static final int ГЛЯНУТЬ_ОТВЕЧАЯ = 20;
   static final int ГЛЯНУТЬ_НЕ_ДОЛЬШЕ = 40;
   private static final double ПРЫЖОК_БЕЗ_ПОЛЁТА = (double)16.0F;
   private Lines.Фраза тебеФраза;
   private PlayerEntity тебеКто;
   private long тебеС;
   private long тебеДоехал;
   static final double ТЕБЕ_РЯДОМ = (double)12.0F;
   static final int ПОСЛЕ_ДРАКИ_ГЛЯДИТ = 30;
   static final int ПОСЛЕ_ДРАКИ_НЕ_ДОЛЬШЕ = 60;
   private PlayerEntity послеДракиКто;
   private long послеДракиС;
   private long послеДракиДоехал;
   private boolean послеДракиСказать;
   private boolean пронеслоСказать;
   private final Броски броски;
   private static final RegistryKey<DamageType> СДАЧИ_ВИД;
   private static final float СДАЧИ_УРОН = 1.0F;
   private BlockPos замуровал;
   private UUID замуровалКто;
   private static final float ВЕНА_ПУЛЬС = 0.4F;
   private static final float ВЕНА_ГАСНЕТ = 0.2F;
   private static final int ВЕНА_ЗЛОЙ = 100;
   private int венаЗнал;
   private long венаС;
   private float венаДержит;
   private static final double ЛЁЖА_ДЛИНА = (double)2.0F;
   private static final double ЛЁЖА_ВБОК = 0.35;
   private static final double ЛЁЖА_УШИ = 0.1;
   private boolean вКровать;
   private long злойОтказалДо;
   private boolean погиб;
   private long пострадалВ;
   static final int ЛЕЧИТСЯ_ПОСЛЕ = 200;
   static final int ЛЕЧИТСЯ_КАЖДЫЕ = 80;
   private Проводить проводить;
   private String ответПроводить;
   private boolean отказалиПроводить;
   private final Снаряжение снаряжение;
   private final ПодЗемлёй подЗемлёй;
   private final Кирка кирка;
   private final Постройки постройки;
   private final ДругойМир другойМир;
   private boolean изЗаписи;
   private final Инвентарь инвентарь;
   private final ЗапасБлоков запасБлоков;
   private final ЗапасДерева запасДерева;
   private final ЗапасЖелеза запасЖелеза;
   private final Роща роща;
   private boolean дерётся;
   private boolean бросили;
   private int уровеньПоказанДо;
   private final Notes notes;
   public static final String ДАЛ = "игрок дал";
   public static final String СКАЗАЛ = "сказал игроку";
   public static final String СКАЗАЛ_ЗВЕРЮ_ИГРОКА = "сказал зверю игрока";
   public static final String СКАЗАЛ_ЗВЕРЮ = "сказал зверю";
   public static final String СКАЗАЛ_ПРО_НЕБО = "сказал про небо";
   public static final String БРОСИЛ_РАЗГОВОР = "бросил разговор";
   public static final String СКАЗАЛ_ПРО_ГРОХОТ = "сказал про грохот";
   public static final String ВЗДРОГНУЛ = "вздрогнул";
   public static final String ОБМОРОК = "обморок";
   public static final String ПОГИБ = "без сознания";
   public static final String ДИНАМИТ_ИГРОКА = "игрок поджёг динамит";
   private final EntityGameEventHandler<Ears> уши;
   private final Enemies враги;
   private final Watched watched;
   private final HomeMemory дом;
   private final BoryaBed кровать;
   private final HomeEvents событияДома;
   private final Water вода;
   private final Weather погода;
   private final Шахта шахта;
   private final Разлука разлука;
   private final ДолгийБег долгийБег;
   private final Цветы цветы;
   private final Ценности ценности;
   private final Голод голод;
   private final Рыба рыба;
   private final СвояШахта свояШахта;
   private final ArrayDeque<Vec3d> тыБыл;
   private UUID тыБылКто;
   private boolean заМнойДалеко;
   public static final double ДАЛЕКО_ОТ_ДОМА = (double)100.0F;
   public static final double ДОМА_РЯДОМ = (double)32.0F;
   private final Shelter укрытие;
   private final RainTalk оДожде;
   private final Diary diary;
   private static final int GATHER_EVERY = 10;
   private int sinceGathered;
   private final Map<String, Хочет> хочет;
   private Request дрова;
   private UUID найдиЕды;
   private long найдиЕдыС;
   private boolean найдиЕдыЗаМной;
   private boolean найдиЕдыПозвал;
   private boolean уДома;
   private boolean домойПоКнопке;
   private boolean домойРазошлись;
   private boolean поздороваться;
   private boolean домДошёл;
   private long помощьНеНадо;
   private boolean былЗанят;
   public static final double СЛЫШНО = (double)24.0F;
   public static volatile boolean УДАР_НЕ_СБИВАЕТ_ДОМОЙ;
   static final double КОРОТКИЙ_ДАЛЬШЕ = (double)64.0F;
   static final double КОРОТКИЙ_ОТ_ДОМА = (double)32.0F;
   private String дроваОтказ;
   public static final String ОТКАЗ_ДОЖДЬ = "дождь";
   public static final String ОТКАЗ_УСТАЛ = "устал";
   private String едаОтказ;
   private static final double ДОМОЙ_ВЕРНУТЬСЯ_БЛИЖЕ = (double)20.0F;
   private boolean былРядом;
   private boolean пешкомПослеСмерти;
   private int твоихСмертей;
   private Подобрал подобрал;
   private final ArrayDeque<Подобрал> подобрано;
   static final int ПОМНИТ_ПОДОБРАННОГО = 32;
   private static final int EVERY = 5;
   private int sinceShown;
   public static final String ЗА_МНОЙ = "ходить за мной";
   public static final String ИЗ_СУНДУКОВ = "брать из моих сундуков";
   public static final String ЛЛМ = "говорить через ЛЛМ";
   private final Map<String, Boolean> switches;
   private BlockPos заМнойМесто;
   private long заМнойС;
   private final Tasks tasks;
   private boolean ordered;
   private int trip;
   private boolean hurry;
   private boolean догоняет;
   private boolean удирает;
   private boolean бежитОтЗлого;
   private BlockPos целишьсяВ;
   private long целишьсяКогда;
   private BlockPos сломалГде;
   private long сломалКогда;
   private int стоитНаЗвукДо;
   static final double ЗЛЫЕ_ДАЛЬ = (double)48.0F;
   private boolean вплавь;
   private boolean строить;
   private boolean строитьЕслиНет;
   private boolean копатьЗаБлоками;
   private final Постройка постройка;
   private long вплавьДо;
   private boolean digging;
   private boolean безЛопаты;
   private boolean подСебя;
   private boolean подЗемлёйКопает;
   private boolean пешком;
   private static final double ПОД_ЗЕМЛЁЙ_К_ТЕБЕ = (double)8.0F;
   private long наверхЖдуС;
   private static final long НАВЕРХ_ЖДАТЬ = 600L;
   private int круговБезТолку;
   private long кругБлижеТик;
   private static final int ПРОСТОР = 64;

   public BoryaEntity(EntityType<? extends BoryaEntity> type, World level) {
      super(type, level);
      this.eyes = (new Eyes(this, FACE)).головаСвоя(false);
      this.bubble = new Bubble(this, SAYS);
      this.said = new Said();
      this.met = new Met();
      this.отпустилВ = -4611686018427387904L;
      this.стрелыВНего = new ArrayDeque();
      this.взрывомВ = -1000L;
      this.больноВ = -4611686018427387904L;
      this.meters = Meters.forBorya(Settings.get().satietyPerMinute(), Settings.get().attentionPerMinute(), Settings.get().energyPerMinute());
      this.усталость = new Tiredness();
      this.обУсталости = new TiredTalk();
      this.нораОткрыть = List.of();
      this.нораВход = List.of();
      this.разбудилиВ = -1L;
      this.ворчание = new Object();
      this.ударыВоСнеС = -1L;
      this.обиделсяДо = -1L;
      this.дуетсяДо = -1L;
      this.обидаЗаСтенуДо = -1L;
      this.обидаЗаДобычуДо = -1L;
      this.обидаЗаВодуДо = -1L;
      this.обидаЗаПечкуДо = -1L;
      this.толкнулВ = -4611686018427387904L;
      this.сдачиВ = -1L;
      this.сдачиДогоняетС = -1L;
      this.подойдёшьДо = -1L;
      this.ответ = new Object();
      this.отвечаюС = -1L;
      this.отвечаюДоехал = -1L;
      this.отвечаюВ = -1L;
      this.тебеС = -1L;
      this.тебеДоехал = -1L;
      this.послеДракиДоехал = -1L;
      this.броски = new Броски();
      this.венаЗнал = -1;
      this.злойОтказалДо = -1L;
      this.пострадалВ = -4611686018427387904L;
      this.проводить = BoryaEntity.Проводить.НЕТ;
      this.ответПроводить = "";
      this.снаряжение = new Снаряжение();
      this.подЗемлёй = new ПодЗемлёй();
      this.кирка = new Кирка();
      this.постройки = new Постройки();
      this.другойМир = new ДругойМир();
      this.инвентарь = new Инвентарь();
      this.запасБлоков = new ЗапасБлоков();
      this.запасДерева = new ЗапасДерева();
      this.запасЖелеза = new ЗапасЖелеза();
      this.роща = new Роща();
      this.notes = new Notes();
      this.уши = new EntityGameEventHandler(new Ears(this));
      this.враги = new Enemies();
      this.watched = new Watched();
      this.дом = new HomeMemory();
      this.кровать = new BoryaBed();
      this.событияДома = new HomeEvents();
      this.вода = new Water();
      this.погода = new Weather();
      this.шахта = new Шахта();
      this.разлука = new Разлука();
      this.долгийБег = new ДолгийБег();
      this.цветы = new Цветы();
      this.ценности = new Ценности();
      this.голод = new Голод();
      this.рыба = new Рыба();
      this.свояШахта = new СвояШахта();
      this.тыБыл = new ArrayDeque();
      this.укрытие = new Shelter();
      this.оДожде = new RainTalk();
      this.diary = new Diary();
      this.diary.обстановка(() -> {
         World patt0$temp = this.getWorld();
         Diary.Обстановка var10000;
         if (patt0$temp instanceof ServerWorld мир) {
            var10000 = new Diary.Обстановка(Where.словами(мир, this.getBlockPos()), When.словами(мир, this.getBlockPos()));
         } else {
            var10000 = Diary.Обстановка.НЕ_ЗНАЕМ;
         }

         return var10000;
      });
      this.хочет = new HashMap();
      this.помощьНеНадо = -2L;
      this.дроваОтказ = "";
      this.едаОтказ = "";
      this.твоихСмертей = -1;
      this.подобрано = new ArrayDeque();
      this.switches = new LinkedHashMap();
      this.switches.put("ходить за мной", false);
      this.switches.put("брать из моих сундуков", false);
      this.switches.put("говорить через ЛЛМ", false);
      this.tasks = Tasks.forBorya();
      this.целишьсяКогда = -1L;
      this.сломалКогда = -1L;
      this.стоитНаЗвукДо = -1073741824;
      this.постройка = new Постройка();
      this.вплавьДо = Long.MIN_VALUE;
      this.наверхЖдуС = -1L;
      this.кругБлижеТик = Long.MIN_VALUE;
   }

   public Eyes eyes() {
      return this.eyes;
   }

   public int getMaxLookYawChange() {
      return this.eyes != null && this.eyes.ставитГолову() ? this.eyes.getHeadRotSpeed() : super.getMaxLookYawChange();
   }

   protected boolean глядетьГлазами(Vec3d куда, boolean работа) {
      this.eyes.ноги(куда, работа);
      return true;
   }

   public boolean показывает() {
      return (Boolean)this.dataTracker.get(SHOWS);
   }

   public void показывать(boolean да) {
      this.dataTracker.set(SHOWS, да);
   }

   public boolean тесно() {
      return (Boolean)this.dataTracker.get(TIGHT);
   }

   public boolean isPushable() {
      return !this.тесно() && super.isPushable();
   }

   public boolean canHit() {
      return !this.тесно() && super.canHit();
   }

   protected void pushAway(Entity кого) {
      if (!this.тесно()) {
         super.pushAway(кого);
      }

   }

   public boolean осматривается() {
      return (Boolean)this.dataTracker.get(LOOKS);
   }

   public void осматриваться() {
      this.осматриваетсяДо = this.age + 2;
      if (!(Boolean)this.dataTracker.get(LOOKS)) {
         this.dataTracker.set(LOOKS, true);
      }

   }

   protected BodyControl createBodyControl() {
      return new BodyControl(this) {
         private int головаСтоит;
         private float головаГде;

         public void tick() {
            BoryaEntity я = BoryaEntity.this;
            double dx = я.getX() - я.prevX;
            double dz = я.getZ() - я.prevZ;
            float предел = (float)я.getMaxHeadRotation();
            if (dx * dx + dz * dz > (double)2.5000003E-7F) {
               я.bodyYaw = я.getYaw();
               я.headYaw = MathHelper.clampAngle(я.headYaw, я.bodyYaw, предел);
               this.головаГде = я.headYaw;
               this.головаСтоит = 0;
            } else if (!(я.getFirstPassenger() instanceof MobEntity)) {
               if (я.осматривается()) {
                  я.bodyYaw = MathHelper.clampAngle(я.bodyYaw, я.headYaw, предел - 10.0F);
                  this.головаГде = я.headYaw;
                  this.головаСтоит = 0;
               } else {
                  if (Math.abs(я.headYaw - this.головаГде) > 15.0F) {
                     this.головаСтоит = 0;
                     this.головаГде = я.headYaw;
                     я.bodyYaw = MathHelper.clampAngle(я.bodyYaw, я.headYaw, предел);
                  } else if (++this.головаСтоит > 10) {
                     float доля = MathHelper.clamp((float)(this.головаСтоит - 10) / 10.0F, 0.0F, 1.0F);
                     я.bodyYaw = MathHelper.clampAngle(я.bodyYaw, я.headYaw, предел * (1.0F - доля));
                  }

               }
            }
         }
      };
   }

   public float охотаСила() {
      return (Float)this.dataTracker.get(HUNT);
   }

   public void охотаСила(float сила) {
      if (Math.abs((Float)this.dataTracker.get(HUNT) - сила) >= 0.02F) {
         this.dataTracker.set(HUNT, сила);
      }

   }

   public Bubble bubble() {
      return this.bubble;
   }

   public Said said() {
      return this.said;
   }

   public Met met() {
      return this.met;
   }

   public void присесть(boolean надо) {
      if (надо && !this.присел) {
         this.гдеПрисел = this.getPos();
      }

      this.присел = надо;
   }

   public void крадётся(boolean надо) {
      this.крадётся = надо;
   }

   protected boolean присесть() {
      if (!this.крадётся && !this.постройки.присев()) {
         if (this.присел && this.гдеПрисел != null && this.getPos().squaredDistanceTo(this.гдеПрисел) > (double)0.25F) {
            this.присел = false;
         }

         return this.присел;
      } else {
         return true;
      }
   }

   public void велеть(Identifier вид) {
      this.велено = вид;
      this.веленоКогда = this.getWorld().getTime();
   }

   public Identifier велено() {
      Identifier вид = this.велено;
      this.велено = null;
      return вид != null && this.getWorld().getTime() - this.веленоКогда > 100L ? null : вид;
   }

   protected void initDataTracker(DataTracker.Builder builder) {
      super.initDataTracker(builder);
      builder.add(FACE, Eyes.начало());
      builder.add(SAYS, Bubble.начало());
      builder.add(VEIN, 0);
      builder.add(VEIN_HOLD, 0.0F);
      builder.add(LIE, -1);
      builder.add(SHOWS, false);
      builder.add(HUNT, 0.0F);
      builder.add(LOOKS, false);
      builder.add(TIGHT, false);
   }

   public void tick() {
      super.tick();
      if (!this.неВСвоёмМире()) {
         if (!this.getWorld().isClient && this.age > this.осматриваетсяДо && (Boolean)this.dataTracker.get(LOOKS)) {
            this.dataTracker.set(LOOKS, false);
         }

         if (!this.getWorld().isClient && this.age % 5 == 0 && Теснота.узко(this.getWorld(), this.getBlockPos()) && Теснота.подЗемлёй(this.getWorld(), this.getBlockPos()) && this.getWorld().getClosestPlayer(this.getX(), this.getY(), this.getZ(), (double)8.0F, (кто) -> EntityPredicates.EXCEPT_SPECTATOR.test(кто)) != null) {
            this.теснотаДо = this.age + 40;
         }

         if (!this.getWorld().isClient && this.age < this.теснотаДо != (Boolean)this.dataTracker.get(TIGHT)) {
            this.dataTracker.set(TIGHT, this.age < this.теснотаДо);
         }

         this.eyes.tick();
         this.bubble.tick();
         if (!this.getWorld().isClient && this.злится() && this.age % 100 == 0 && !this.bubble.говорит() && !this.isSleeping()) {
            this.вена(1.2F);
         }

         if (!this.getWorld().isClient) {
            long сейчас = this.getWorld().getTime();
            boolean злится = сейчас < this.обиделсяДо && this.isAlive() && !this.isSleeping() && !this.вОбмороке();
            Task дело = this.tasks.current();
            boolean важное = this.bubble.говорит() || дело instanceof Boom || дело instanceof Fear;
            this.eyes.злиться(злится ? (float)(this.обиделсяДо - сейчас) / 20.0F : 0.0F, важное);
         }

         if (!this.getWorld().isClient && this.isAlive()) {
            OwnLoading.держать(this);
         }

         if (!this.getWorld().isClient && this.isLeashed()) {
            this.detachLeash(true, true);
         }

         if (!this.getWorld().isClient && this.isInPose(EntityPose.field_18078)) {
            this.setHeadYaw(this.bodyYaw);
            this.prevHeadYaw = this.headYaw;
            this.setPitch(0.0F);
            this.prevPitch = 0.0F;
         }

         if (!this.getWorld().isClient) {
            boolean горит = this.isOnFire() && this.isAlive();
            if (горит && !this.горел) {
               this.загорелся();
            }

            this.горел = горит;
         }

         if (!this.getWorld().isClient) {
            ActionLog.тик(this);
         } else {
            ActionLog.тикКлиента(this);
         }

      }
   }

   protected SoundEvent getHurtSound(DamageSource откуда) {
      return SoundEvents.field_14867;
   }

   public void takeKnockback(double сила, double x, double z) {
      if (!this.вЩитСейчас) {
         super.takeKnockback(сила, x, z);
      }
   }

   protected void playHurtSound(DamageSource откуда) {
      if (!this.вЩитСейчас) {
         super.playHurtSound(откуда);
      }
   }

   public boolean shouldSpawnSprintingParticles() {
      return super.shouldSpawnSprintingParticles() && this.getVelocity().horizontalLength() > 0.1;
   }

   public boolean canBeLeashed() {
      return false;
   }

   public boolean щитМожно() {
      return this.getWorld().getTime() >= this.щитНельзяДо;
   }

   public boolean щитПоднят() {
      return this.isUsingItem() && this.getActiveItem().isOf(Items.field_8255);
   }

   public void поднятьЩит() {
      if (!this.щитПоднят() && this.getOffHandStack().isOf(Items.field_8255) && this.щитМожно() && !this.снаряжение.щитТолькоВзял(this)) {
         if (this.isUsingItem()) {
            this.clearActiveItem();
         }

         this.setCurrentHand(Hand.field_5810);
      }
   }

   public void опуститьЩит() {
      if (this.щитПоднят()) {
         this.clearActiveItem();
      }

   }

   public String щитГде() {
      return this.щитГде;
   }

   public void setCurrentHand(Hand рука) {
      if (this.getWorld().isClient || this.getWorld().getTime() != this.отпустилВ) {
         super.setCurrentHand(рука);
         if (!this.getWorld().isClient && this.щитПоднят()) {
            this.щитГде = Откуда.где(BoryaEntity.class);
         }

      }
   }

   public void clearActiveItem() {
      if (!this.getWorld().isClient && this.isUsingItem()) {
         this.отпустилВ = this.getWorld().getTime();
      }

      if (!this.getWorld().isClient && this.щитПоднят()) {
         this.щитГде = Откуда.где(BoryaEntity.class);
      }

      super.clearActiveItem();
   }

   protected void дорогиНет(BlockPos куда) {
      ActionLog.дорогиНет(this, куда);
   }

   public void damageShield(float урон) {
      if (this.activeItemStack.isOf(Items.field_8255) && !(урон < 3.0F)) {
         Hand рука = this.getActiveHand();
         this.activeItemStack.damage(1 + MathHelper.floor(урон), this, getSlotForHand(рука));
         if (this.activeItemStack.isEmpty()) {
            this.щитГде = "щит сломался";
            this.equipStack(рука == Hand.field_5808 ? EquipmentSlot.field_6173 : EquipmentSlot.field_6171, ItemStack.EMPTY);
            this.activeItemStack = ItemStack.EMPTY;
            this.playSound(SoundEvents.field_15239, 0.8F, 0.8F + this.getWorld().random.nextFloat() * 0.4F);
            Remark.сказать(this, Lines.БОЙ_СЛОМАЛОСЬ, (Object)null, Set.of("щит"));
         }

      }
   }

   protected void takeShieldHit(LivingEntity кто) {
      super.takeShieldHit(кто);
      if (кто.disablesShield()) {
         this.щитНельзяДо = this.getWorld().getTime() + 100L;
         this.clearActiveItem();
         this.getWorld().sendEntityStatus(this, (byte)30);
      }

   }

   private void щитЗамедляет() {
      EntityAttributeInstance скорость = this.getAttributeInstance(EntityAttributes.field_23719);
      if (скорость != null && this.щитПоднят() != скорость.hasModifier(ЩИТ_МЕДЛЕННО)) {
         if (this.щитПоднят()) {
            скорость.addTemporaryModifier(new EntityAttributeModifier(ЩИТ_МЕДЛЕННО, -0.8, Operation.field_6331));
         } else {
            скорость.removeModifier(ЩИТ_МЕДЛЕННО);
         }

      }
   }

   public boolean стрелаПопала(UUID стрела) {
      return this.стрелыВНего.contains(стрела);
   }

   public long взрывомВ() {
      return this.взрывомВ;
   }

   public boolean addStatusEffect(StatusEffectInstance эффект, Entity откуда) {
      return super.addStatusEffect(слабее(эффект), откуда);
   }

   private static StatusEffectInstance слабее(StatusEffectInstance эффект) {
      RegistryEntry<StatusEffect> что = эффект.getEffectType();
      return ((StatusEffect)что.comp_349()).getCategory() == StatusEffectCategory.field_18272 && !((StatusEffect)что.comp_349()).isInstant() && !эффект.isInfinite() ? new StatusEffectInstance(что, Math.max(1, Math.round((float)эффект.getDuration() / 2.5F)), эффект.getAmplifier(), эффект.isAmbient(), эффект.shouldShowParticles(), эффект.shouldShowIcon()) : эффект;
   }

   public boolean неДоРазговоров() {
      return this.isOnFire() || this.getWorld().getTime() - this.больноВ < 60L;
   }

   private void загорелся() {
      boolean сказал = !this.isSleeping() && !this.вОбмороке() && Remark.сказать(this, Lines.ГОРИТ, (Object)null);
      McFriend.LOGGER.info("Боря: загорелся — {}", сказал ? "фраза про огонь" : "молча");
   }

   public boolean damage(DamageSource откуда, float сколько) {
      if (откуда.isOf(DamageTypes.MAGIC) && откуда.getAttacker() == null && сколько > 1.0F || откуда.isOf(DamageTypes.INDIRECT_MAGIC) && (откуда.getSource() instanceof PotionEntity || откуда.getSource() instanceof AreaEffectCloudEntity)) {
         сколько /= 2.5F;
      }

      if (!this.getWorld().isClient) {
         Entity var4 = откуда.getSource();
         if (var4 instanceof PersistentProjectileEntity) {
            PersistentProjectileEntity стрела = (PersistentProjectileEntity)var4;
            this.стрелыВНего.addLast(стрела.getUuid());

            while(this.стрелыВНего.size() > 8) {
               this.стрелыВНего.removeFirst();
            }
         }
      }

      boolean щит = this.щитПоднят();
      int щитТиков = щит ? this.getItemUseTime() : -1;
      boolean держит = this.isBlocking();
      boolean вЩит = !this.getWorld().isClient && this.blockedByShield(откуда);
      float было = this.getHealth();
      Vec3d ходДо = this.getVelocity();
      this.вЩитСейчас = вЩит && сколько > 0.0F;

      boolean больно;
      try {
         больно = super.damage(откуда, сколько);
      } finally {
         this.вЩитСейчас = false;
      }

      if (!this.getWorld().isClient) {
         Entity var11 = откуда.getAttacker();
         if (var11 instanceof PlayerEntity) {
            PlayerEntity игрок = (PlayerEntity)var11;
            if (!игрок.isSpectator()) {
               this.толкнули(игрок);
            }
         }
      }

      if (вЩит && сколько > 0.0F) {
         this.playSound(SoundEvents.field_15150, 1.0F, 0.8F + this.getWorld().random.nextFloat() * 0.4F);
      }

      if (больно && !this.getWorld().isClient && откуда.isIn(DamageTypeTags.field_42249)) {
         this.взрывомВ = this.getWorld().getTime();
      }

      if (вЩит && откуда.getSource() instanceof PersistentProjectileEntity && this.getRandom().nextInt(3) == 0) {
         Remark.сказать(this, Lines.БОЙ_В_ЩИТ, this.tasks.current());
      }

      if (!this.getWorld().isClient && (больно || вЩит) && (откуда.getAttacker() != null || откуда.getSource() != null)) {
         ActionLog.поНему(this, откуда, было, щит, щитТиков, держит, вЩит, this.getVelocity().subtract(ходДо).horizontalLength());
      }

      if (больно && !this.getWorld().isClient) {
         this.eyes.ударили(откуда);
         this.больноВ = this.getWorld().getTime();
         this.присел = false;
         if (откуда.getAttacker() != null || откуда.getSource() != null) {
            this.bubble.замолчать();
            if (!Foe.ударНеСбивает(this) && !this.ударНеСбиваетДорогуДомой(откуда)) {
               this.tasks.прервать(this, "ударили");
            }
         }
      }

      if (больно && !this.getWorld().isClient && откуда.isIn(DamageTypeTags.field_42249)) {
         Entity var17 = откуда.getAttacker();
         if (var17 instanceof CreeperEntity) {
            CreeperEntity крипер = (CreeperEntity)var17;
            if (Fight.ждалВзрыва(крипер, this.getWorld().getTime())) {
               Fight.рванулЗадело(this);
            }
         }
      }

      return больно;
   }

   public void onTrackedDataSet(TrackedData<?> ключ) {
      super.onTrackedDataSet(ключ);
      if (this.eyes != null) {
         this.eyes.число(ключ);
         this.bubble.число(ключ);
      }
   }

   public void onDataTrackerUpdate(List<DataTracker.SerializedEntry<?>> список) {
      super.onDataTrackerUpdate(список);
      if (this.eyes != null) {
         this.eyes.числа(список);
         this.bubble.числа(список);
      }
   }

   public Meters meters() {
      return this.meters;
   }

   public Tiredness усталость() {
      return this.усталость;
   }

   public TiredTalk обУсталости() {
      return this.обУсталости;
   }

   public boolean вОбмороке() {
      return this.tasks.current() instanceof Faint;
   }

   public boolean обморокСохранён() {
      return this.обморокСохранён;
   }

   public void обморокСохранён(boolean было) {
      this.обморокСохранён = было;
   }

   public List<BlockPos> нораОткрыть() {
      return this.нораОткрыть;
   }

   public void нораОткрыть(List<BlockPos> что) {
      this.нораОткрыть = List.copyOf(что);
      if (что.isEmpty()) {
         this.нораСтоя = false;
         this.нораВход = List.of();
      }

   }

   public List<BlockPos> нораВход() {
      return this.нораВход;
   }

   public void нораВход(List<BlockPos> что) {
      this.нораВход = List.copyOf(что);
   }

   public boolean нораСтоя() {
      return this.нораСтоя;
   }

   public void нораСтоя(boolean стоя) {
      this.нораСтоя = стоя;
   }

   public BlockPos ждётНочиУ() {
      return this.ждётНочиУ;
   }

   public void ждётНочиУ(BlockPos кровать) {
      this.ждётНочиУ = кровать;
   }

   public long разбудилиВ() {
      return this.разбудилиВ;
   }

   public boolean разбудилиДоУтра() {
      return this.разбудилиДоУтра;
   }

   public boolean разбудилиБезСил() {
      return this.разбудилиБезСил;
   }

   public void разбудили(long когда, boolean доУтра, boolean безСил) {
      this.разбудилиВ = когда;
      this.разбудилиДоУтра = доУтра;
      this.разбудилиБезСил = безСил;
   }

   public void разбудилиЗабыть() {
      this.разбудилиВ = -1L;
      this.разбудилиДоУтра = false;
      this.разбудилиБезСил = false;
   }

   public boolean ворчать(Identifier вид, Set<String> есть, PlayerEntity кому) {
      if (!Remark.сказать(this, вид, this.ворчание, есть)) {
         return false;
      } else {
         this.ворчитНа = кому;
         return true;
      }
   }

   public boolean ворчатьНеГлядя(Identifier вид) {
      this.ворчитНа = null;
      return Remark.сказать(this, вид, this.ворчание, Set.of());
   }

   public PlayerEntity ворчитНа() {
      return this.ворчитНа;
   }

   private void ворчит() {
      if (this.ворчитНа != null && (!this.bubble.моя(this.ворчание) || !this.ворчитНа.isAlive() || this.ворчитНа.getWorld() != this.getWorld() || (double)this.ворчитНа.distanceTo(this) > (double)16.0F)) {
         this.ворчитНа = null;
      }

   }

   public int ударВоСне(long сейчас) {
      if (this.ударыВоСнеС < 0L || сейчас - this.ударыВоСнеС > 2400L) {
         this.ударовВоСне = 0;
         this.ударыВоСнеС = сейчас;
      }

      return ++this.ударовВоСне;
   }

   public void ударыВоСнеЗабыть() {
      this.ударовВоСне = 0;
      this.ударыВоСнеС = -1L;
   }

   public long обиделсяДо() {
      return this.обиделсяДо;
   }

   public void обиделсяДо(long когда) {
      this.обиделсяДо = когда;
   }

   public void дуться(PlayerEntity на, long до) {
      this.дуетсяНа = на.getUuid();
      this.дуетсяДо = до;
   }

   public boolean дуетсяНа(Entity кто) {
      return кто != null && this.дуетсяНа != null && this.дуетсяНа.equals(кто.getUuid()) && this.getWorld().getTime() < this.дуетсяДо;
   }

   public PlayerEntity дуетсяНаКого() {
      return this.дуетсяНа != null && this.getWorld().getTime() < this.дуетсяДо ? this.getWorld().getPlayerByUuid(this.дуетсяНа) : null;
   }

   public void обиделсяЗаСтену(long когда) {
      this.обиделсяДо = когда;
      this.обидаЗаСтенуДо = когда;
   }

   public boolean злитсяЗаСтену() {
      return this.злится() && this.обиделсяДо == this.обидаЗаСтенуДо;
   }

   public void обиделсяЗаДобычу(long когда) {
      this.обиделсяДо = когда;
      this.обидаЗаДобычуДо = когда;
   }

   public boolean злитсяЗаДобычу() {
      return this.злится() && this.обиделсяДо == this.обидаЗаДобычуДо;
   }

   public void обиделсяЗаВоду(long когда) {
      this.обиделсяДо = когда;
      this.обидаЗаВодуДо = когда;
   }

   public boolean злитсяЗаВоду() {
      return this.злится() && this.обиделсяДо == this.обидаЗаВодуДо;
   }

   public void обиделсяЗаПечку(long когда) {
      this.обиделсяДо = когда;
      this.обидаЗаПечкуДо = когда;
   }

   public boolean злитсяЗаПечку() {
      return this.злится() && this.обиделсяДо == this.обидаЗаПечкуДо;
   }

   public PlayerEntity толкнул(long тиков) {
      return this.толкнулКто != null && this.getWorld().getTime() - this.толкнулВ <= тиков ? this.getWorld().getPlayerByUuid(this.толкнулКто) : null;
   }

   private void толкнули(PlayerEntity кто) {
      this.толкнулКто = кто.getUuid();
      this.толкнулВ = this.getWorld().getTime();
   }

   public void pushAwayFrom(Entity кто) {
      if (!this.getWorld().isClient && кто instanceof PlayerEntity игрок) {
         if (!игрок.isSpectator()) {
            this.толкнули(игрок);
         }
      }

      super.pushAwayFrom(кто);
   }

   public void скажуКогдаПодойдёшь(Identifier вид, PlayerEntity кому, long помнитТиков) {
      this.подойдёшьВид = вид;
      this.подойдёшьКому = кому;
      this.подойдёшьДо = this.getWorld().getTime() + помнитТиков;
   }

   public Identifier скажуКогдаПодойдёшь() {
      return this.подойдёшьВид;
   }

   private void когдаПодойдёшь() {
      if (this.подойдёшьВид != null) {
         PlayerEntity ты = this.подойдёшьКому;
         if (this.getWorld().getTime() <= this.подойдёшьДо && ты != null && ты.isAlive() && ты.getWorld() == this.getWorld()) {
            if (!((double)ты.distanceTo(this) > (double)5.0F) && !this.isSleeping() && !this.вОбмороке() && !this.bubble.говорит()) {
               Identifier вид = this.подойдёшьВид;
               this.подойдёшьВид = null;
               this.подойдёшьКому = null;
               this.ворчать(вид, Set.of(), ты);
               McFriend.LOGGER.info("Боря: ты подошёл — «{}»", вид.getPath());
            }
         } else {
            this.подойдёшьВид = null;
            this.подойдёшьКому = null;
         }
      }
   }

   private void ворчаГлядит() {
      if (this.ворчитНа != null && this.bubble.чья() == this.ворчание && !this.isSleeping() && !this.вОбмороке() && this.eyes().кто() != this.ворчитНа) {
         this.eyes().оглянуться(this.ворчитНа.getEyePos(), 2);
      }

   }

   public void смотретьПокаГоворит(Vec3d куда, Object чья) {
      this.смотрюНа = куда;
      this.смотрюЧья = чья;
      this.смотрюЖдатьДо = this.getWorld().getTime() + 600L;
      this.смотрюНачал = false;
   }

   public Vec3d смотритПодРеплику() {
      return this.смотрюНа != null && this.bubble.чья() == this.смотрюЧья ? this.смотрюНа : null;
   }

   private void смотритПокаГоворит() {
      if (this.смотрюНа != null) {
         if (this.bubble.чья() == this.смотрюЧья) {
            this.смотрюНачал = true;
            if (!this.isSleeping() && !this.вОбмороке()) {
               this.eyes().оглянуться(this.смотрюНа, 2);
            }

         } else {
            if (this.смотрюНачал || !this.bubble.моя(this.смотрюЧья) || this.getWorld().getTime() > this.смотрюЖдатьДо) {
               this.смотрюНа = null;
               this.смотрюЧья = null;
            }

         }
      }
   }

   public boolean ответить(Identifier вид, PlayerEntity кому) {
      return this.ответить(вид, кому, Set.of());
   }

   public boolean ответить(Identifier вид, PlayerEntity кому, Set<String> есть) {
      Object знак = new Object();
      if (!Remark.сказать(this, вид, знак, есть)) {
         return false;
      } else {
         this.ответ = знак;
         this.отвечаю = кому;
         this.отвечаюС = -1L;
         this.отвечаюДоехал = -1L;
         this.отвечаюВ = this.getWorld().getTime();
         return true;
      }
   }

   public void updateTrackedPositionAndAngles(double x, double y, double z, float поворот, float наклон, int шагов) {
      if (this.getWorld().isClient() && this.squaredDistanceTo(x, y, z) > (double)256.0F) {
         this.setPosition(x, y, z);
         this.prevX = this.lastRenderX = x;
         this.prevY = this.lastRenderY = y;
         this.prevZ = this.lastRenderZ = z;
      }

      super.updateTrackedPositionAndAngles(x, y, z, поворот, наклон, шагов);
   }

   public boolean отвечает() {
      return this.отвечаю != null || this.тебеФраза != null && !this.опасно();
   }

   private boolean безДела() {
      Task дело = this.tasks.current();
      return дело == null || дело instanceof NothingToDo || дело instanceof HomeIdle || дело instanceof УВхода || this.tasks.стоитЗаТобой(this);
   }

   public void тебеЗазвучала(Lines.Фраза фраза, Object чья) {
      if (!this.getWorld().isClient() && фраза != null && !this.isSleeping() && !this.вОбмороке()) {
         if (!this.свойВзгляд(чья)) {
            if (!фраза.наВещи() && !фраза.прячется() && !фраза.храбрится() && !фраза.подКровать() && !фраза.пятится()) {
               PlayerEntity ты = this.getWorld().getClosestPlayer(this, (double)12.0F);
               if (ты != null && !ты.isSpectator()) {
                  this.тебеФраза = фраза;
                  this.тебеКто = ты;
                  this.тебеС = this.getWorld().getTime();
                  this.тебеДоехал = -1L;
               }
            }
         }
      }
   }

   public boolean фразаТебе() {
      Object чья = this.bubble.чья();
      if (чья == null) {
         return false;
      } else if (чья != this.ответ && чья != this.ворчание) {
         Lines.Фраза ф = this.bubble.фразаСейчас();
         return ф != null && ф.тебе();
      } else {
         return true;
      }
   }

   public boolean тебяНеВидит(Object чья) {
      if (!this.getWorld().isClient() && !this.isSleeping() && !this.вОбмороке() && !this.дерётся && !this.опасно() && !(this.tasks.current() instanceof Foe) && !(чья instanceof Foe) && !(чья instanceof Fight)) {
         if (this.tasks.current() instanceof Замурован) {
            return false;
         } else {
            PlayerEntity ты = this.getWorld().getClosestPlayer(this, (double)64.0F);
            return ты != null && !ты.isSpectator() && !Sights.видитТебя(this, ты);
         }
      } else {
         return false;
      }
   }

   private void тебеГлядит() {
      if (this.тебеФраза != null) {
         long сейчас = this.getWorld().getTime();
         PlayerEntity ты = this.тебеКто;
         if (this.bubble.фразаСейчас() == this.тебеФраза && ты != null && ты.isAlive() && ты.getWorld() == this.getWorld() && !this.isSleeping() && !this.вОбмороке() && (this.смотрюЧья == null || this.bubble.чья() != this.смотрюЧья)) {
            if (!this.дерётся && !Foe.смотритНаЗлого(this)) {
               double вбок = Gaze.вбокДо(this, ты.getEyePos());
               if (this.тебеДоехал < 0L && вбок <= (double)this.eyes().ходЗрачков()) {
                  this.тебеДоехал = сейчас;
               }

               boolean var10000;
               label51: {
                  label50: {
                     if (!this.безДела()) {
                        if (this.тебеДоехал >= 0L) {
                           if (сейчас - this.тебеДоехал >= 20L) {
                              break label50;
                           }
                        } else if (сейчас - this.тебеС >= 40L) {
                           break label50;
                        }
                     }

                     var10000 = false;
                     break label51;
                  }

                  var10000 = true;
               }

               boolean хватит = var10000;
               if (хватит) {
                  this.тебеФраза = null;
                  this.тебеКто = null;
               } else if (this.опасно()) {
                  if (вбок <= (double)this.eyes().ходЗрачков()) {
                     this.eyes().оглянуться(ты.getEyePos(), 2);
                  }

               } else {
                  this.eyes().глядетьГоловой(ты.getEyePos(), 2);
               }
            }
         } else {
            this.тебеФраза = null;
            this.тебеКто = null;
         }
      }
   }

   public void послеДраки(PlayerEntity ты) {
      if (!this.getWorld().isClient() && ты != null && !this.isSleeping() && !this.вОбмороке()) {
         McFriend.LOGGER.info("Боря: после драки — гляжу на тебя");
         this.послеДракиКто = ты;
         this.послеДракиС = this.getWorld().getTime();
         this.послеДракиДоехал = -1L;
         this.послеДракиСказать = true;
      }
   }

   public void пронесло() {
      this.пронеслоСказать = true;
   }

   private void послеДракиГлядит() {
      if (this.пронеслоСказать && !Boom.смотритНаВзрыв(this)) {
         this.пронеслоСказать = false;
         if (!this.isSleeping() && !this.вОбмороке() && !Remark.сказать(this, Lines.БОЙ_СПАССЯ, (Object)null)) {
            this.eyes().выходка(9, 1.0F);
         }
      }

      PlayerEntity ты = this.послеДракиКто;
      if (ты != null) {
         long сейчас = this.getWorld().getTime();
         if (Boom.смотритНаВзрыв(this)) {
            this.послеДракиС = сейчас;
            this.послеДракиДоехал = -1L;
         } else if (ты.isAlive() && ты.getWorld() == this.getWorld() && !this.isSleeping() && !this.вОбмороке() && !((double)ты.distanceTo(this) > (double)24.0F)) {
            double вбок = Gaze.вбокДо(this, ты.getEyePos());
            if (this.послеДракиДоехал < 0L && вбок <= (double)this.eyes().ходЗрачков()) {
               this.послеДракиДоехал = сейчас;
               if (this.послеДракиСказать) {
                  this.послеДракиСказать = false;
                  Remark.сказать(this, Lines.БОЙ_СПАССЯ, (Object)null);
               }
            }

            boolean хватит = this.послеДракиДоехал >= 0L ? сейчас - this.послеДракиДоехал >= 30L : сейчас - this.послеДракиС >= 60L;
            if (хватит) {
               this.послеДракиКто = null;
            } else {
               this.eyes().оглянуться(ты.getEyePos(), 2);
            }
         } else {
            McFriend.LOGGER.info("Боря: после драки глядеть не вышло — {}", !ты.isAlive() ? "тебя нет" : (this.isSleeping() ? "спит" : (this.вОбмороке() ? "в обмороке" : "ты далеко")));
            this.послеДракиКто = null;
         }
      }
   }

   private boolean свойВзгляд(Object чья) {
      return чья != null && (чья == this.ответ || чья == this.ворчание || чья == this.смотрюЧья);
   }

   public boolean стеречьМожно() {
      return !this.isSleeping() && !this.вОбмороке() && !this.опасно() && this.тебеФраза == null && (this.отвечаю == null || this.отвечаюС < 0L) && (this.смотрюЧья == null || this.bubble.чья() != this.смотрюЧья);
   }

   public String почемуНеСтеречь() {
      if (this.isSleeping()) {
         return "спит";
      } else if (this.вОбмороке()) {
         return "в обмороке";
      } else if (this.опасно()) {
         return this.удирает ? "удирает" : "опасно";
      } else if (this.тебеФраза != null) {
         return "фраза тебе";
      } else if (this.отвечаю != null && this.отвечаюС >= 0L) {
         return "отвечает тебе";
      } else {
         return this.смотрюЧья != null && this.bubble.чья() == this.смотрюЧья ? "смотрит, пока говорит" : "";
      }
   }

   private boolean опасно() {
      Task дело = this.tasks.current();
      return дело instanceof Fear || дело instanceof Ashore || дело instanceof Boom || дело instanceof Faint || this.удирает || this.isOnFire() || this.isInLava();
   }

   private boolean стоитГлядя() {
      if (this.tasks.ведётВТоннеле(this)) {
         return false;
      } else {
         boolean глядит = this.тебеФраза != null || this.отвечаю != null && this.отвечаюС >= 0L || this.послеДракиКто != null;
         return глядит && !this.дерётся && !this.опасно() && this.isOnGround() && !this.isTouchingWater() && !this.isClimbing();
      }
   }

   private void отвечаетГлядя() {
      if (this.отвечаю != null) {
         long сейчас = this.getWorld().getTime();
         boolean звучит = this.bubble.чья() == this.ответ;
         if (звучит && this.отвечаюС < 0L) {
            this.отвечаюС = сейчас;
         }

         if (звучит && this.отвечаюДоехал < 0L && Gaze.вбокДо(this, this.отвечаю.getEyePos()) <= (double)this.eyes().ходЗрачков()) {
            this.отвечаюДоехал = сейчас;
         }

         boolean ждёт;
         boolean var10000;
         label68: {
            label67: {
               ждёт = this.отвечаюС < 0L && this.bubble.моя(this.ответ) && сейчас - this.отвечаюВ <= 200L;
               if (!this.безДела()) {
                  if (this.отвечаюДоехал >= 0L) {
                     if (сейчас - this.отвечаюДоехал >= 20L) {
                        break label67;
                     }
                  } else if (сейчас - this.отвечаюС >= 40L) {
                     break label67;
                  }
               }

               var10000 = false;
               break label68;
            }

            var10000 = true;
         }

         boolean хватит = var10000;
         if ((ждёт || звучит && !хватит) && this.отвечаю.isAlive() && this.отвечаю.getWorld() == this.getWorld() && !this.isSleeping() && !this.вОбмороке()) {
            if (звучит && !this.дерётся && !Foe.смотритНаЗлого(this)) {
               this.eyes().глядетьГоловой(this.отвечаю.getEyePos(), 2);
            }

         } else {
            this.отвечаю = null;
         }
      }
   }

   public Броски броски() {
      return this.броски;
   }

   public boolean цветокМусор(ItemEntity e) {
      return this.броски.мусор(e);
   }

   public Boolean судилПодарок(ItemEntity e) {
      return this.броски.судил(e);
   }

   public ItemEntity брошеноМне() {
      return this.броски.ближнийПодарок(this, (s) -> true);
   }

   public ItemEntity брошеноМне(Predicate<ItemStack> какой) {
      return this.броски.ближнийПодарок(this, какой);
   }

   private void глядетьНаБросок() {
      ItemEntity e = this.броски.глядеть(this.getWorld().getTime());
      if (e != null && !this.isSleeping() && !this.вОбмороке() && !this.дерётся) {
         this.eyes().оглянуться(e.getPos().add((double)0.0F, 0.2, (double)0.0F), 2);
      }

   }

   public void датьСдачи(PlayerEntity кому) {
      this.сдачиКому = кому;
      this.сдачиВ = this.getWorld().getTime();
   }

   public boolean сдачиЖдут() {
      return this.сдачиКому != null;
   }

   public PlayerEntity сдачиКому() {
      return this.сдачиКому;
   }

   public boolean сдачиДогоняет() {
      return this.сдачиКому != null && this.сдачиДогоняетС >= 0L;
   }

   public boolean злится() {
      return this.getWorld().getTime() < this.обиделсяДо;
   }

   public BlockPos замуровал() {
      return this.замуровал;
   }

   public UUID замуровалКто() {
      return this.замуровалКто;
   }

   public void замуровал(BlockPos блок, UUID кто) {
      this.замуровал = блок;
      this.замуровалКто = кто;
   }

   public boolean злитсяМолчит(Object чья) {
      return this.злится() && чья != this.ворчание;
   }

   public void вена(float секунд) {
      if (!this.getWorld().isClient) {
         this.dataTracker.set(VEIN_HOLD, Math.max(1.2F, секунд));
         this.dataTracker.set(VEIN, (Integer)this.dataTracker.get(VEIN) + 1);
      }
   }

   public int венаНомер() {
      return (Integer)this.dataTracker.get(VEIN);
   }

   public float венаМасштаб() {
      int номер = (Integer)this.dataTracker.get(VEIN);
      if (this.венаЗнал < 0) {
         this.венаЗнал = номер;
         return 0.0F;
      } else {
         if (номер != this.венаЗнал) {
            this.венаЗнал = номер;
            this.венаС = System.nanoTime();
            this.венаДержит = (Float)this.dataTracker.get(VEIN_HOLD);
         }

         if (this.венаС == 0L) {
            return 0.0F;
         } else {
            double прошло = (double)(System.nanoTime() - this.венаС) / (double)1.0E9F;
            if (прошло >= (double)(this.венаДержит + 0.2F)) {
               return 0.0F;
            } else {
               float масштаб = 1.0F;
               if (прошло < (double)1.2F) {
                  double доля = прошло % (double)0.4F / (double)0.4F;
                  масштаб += 0.25F * (float)Math.sin(доля * Math.PI);
               }

               if (прошло > (double)this.венаДержит) {
                  масштаб *= (float)((double)1.0F - (прошло - (double)this.венаДержит) / (double)0.2F);
               }

               return масштаб;
            }
         }
      }
   }

   public void sleep(BlockPos где) {
      this.вКровать = true;

      try {
         super.sleep(где);
      } finally {
         this.вКровать = false;
      }

   }

   public void setPose(EntityPose поза) {
      super.setPose(поза);
      if (!this.getWorld().isClient) {
         if (поза != EntityPose.field_18078) {
            this.dataTracker.set(LIE, -1);
         } else if (!this.вКровать && this.getSleepingPosition().isEmpty() && (Integer)this.dataTracker.get(LIE) < 0) {
            this.dataTracker.set(LIE, this.лечьКуда().getHorizontal());
         }

      }
   }

   public Direction getSleepingDirection() {
      Direction кровать = super.getSleepingDirection();
      if (кровать == null && this.isInPose(EntityPose.field_18078) && !this.getSleepingPosition().isPresent()) {
         int куда = (Integer)this.dataTracker.get(LIE);
         return куда >= 0 ? Direction.fromHorizontal(куда) : null;
      } else {
         return кровать;
      }
   }

   private Direction лечьКуда() {
      Direction лицом = Direction.fromRotation((double)this.bodyYaw);
      Direction[] порядок = new Direction[]{лицом, лицом.getOpposite(), лицом.rotateYClockwise(), лицом.rotateYCounterclockwise()};
      Vec3d тут = this.getPos();
      Vec3d середина = new Vec3d(Math.floor(тут.x) + (double)0.5F, тут.y, Math.floor(тут.z) + (double)0.5F);

      for(double уши : new double[]{(double)0.0F, 0.1}) {
         for(Vec3d где : new Vec3d[]{тут, середина}) {
            for(Direction куда : порядок) {
               if (this.getWorld().isSpaceEmpty(this, this.лёжаТело(где, куда, уши))) {
                  if (где != тут) {
                     this.setPosition(где.x, где.y, где.z);
                     McFriend.LOGGER.info("Боря: лёг — сдвинулся на середину клетки");
                  }

                  return куда;
               }
            }
         }
      }

      Direction лучше = лицом;
      int меньше = Integer.MAX_VALUE;

      for(Direction куда : порядок) {
         int упёрся = 0;

         for(VoxelShape форма : this.getWorld().getBlockCollisions(this, this.лёжаТело(тут, куда, 0.1))) {
            if (!форма.isEmpty()) {
               ++упёрся;
            }
         }

         if (упёрся < меньше) {
            меньше = упёрся;
            лучше = куда;
         }
      }

      McFriend.LOGGER.info("Боря: лёг — тесно со всех сторон, головой на {} (упёрся в {})", лучше.getName(), меньше);
      return лучше;
   }

   private Box лёжаТело(Vec3d где, Direction куда, double уши) {
      double назад = (double)this.getEyeHeight(EntityPose.field_18076) - 0.1;
      double от = -назад + 0.05;
      double до = (double)2.0F - назад - уши;
      double x1 = где.x + (double)куда.getOffsetX() * от;
      double x2 = где.x + (double)куда.getOffsetX() * до;
      double z1 = где.z + (double)куда.getOffsetZ() * от;
      double z2 = где.z + (double)куда.getOffsetZ() * до;
      if (куда.getAxis() == Axis.field_11048) {
         z1 = где.z - 0.35;
         z2 = где.z + 0.35;
      } else {
         x1 = где.x - 0.35;
         x2 = где.x + 0.35;
      }

      return new Box(Math.min(x1, x2), где.y + 0.1, Math.min(z1, z2), Math.max(x1, x2), где.y + (double)0.25F, Math.max(z1, z2));
   }

   public Object ворчание() {
      return this.ворчание;
   }

   public boolean злойОтказал() {
      return this.getWorld().getTime() < this.злойОтказалДо;
   }

   public void злойОтказал(long до) {
      this.злойОтказалДо = до;
   }

   private void сдачи() {
      if (this.сдачиКому != null) {
         long прошло = this.getWorld().getTime() - this.сдачиВ;
         if (прошло >= 6L && (!this.bubble.моя(this.ворчание) || прошло >= 160L)) {
            Object чья = this.bubble.чья();
            if ((чья == null || чья == this.ворчание) && !this.вОбмороке() && !this.isSleeping()) {
               PlayerEntity кому = this.сдачиКому;
               if (кому.isAlive() && кому.getWorld() == this.getWorld()) {
                  double даль = (double)кому.distanceTo(this);
                  if (даль > (double)3.5F) {
                     long сейчас = this.getWorld().getTime();
                     if (this.сдачиДогоняетС < 0L) {
                        this.сдачиДогоняетС = сейчас;
                     }

                     if (даль > (double)16.0F || сейчас - this.сдачиДогоняетС > 200L) {
                        this.сдачиКому = null;
                        this.сдачиДогоняетС = -1L;
                        this.скажуКогдаПодойдёшь(Lines.НЕ_ДОГНАЛ, кому, 2400L);
                        McFriend.LOGGER.info("Боря: сдачи — не догнал ({} бл)", String.format(Locale.ROOT, "%.1f", даль));
                     }

                  } else {
                     this.сдачиКому = null;
                     this.сдачиДогоняетС = -1L;
                     Gaze.глазами(this, (Entity)кому);
                     this.swingHand(Hand.field_5808);
                     boolean ранил = кому.getHealth() > 2.0F && кому.damage(this.сдачиУдар(), 1.0F);
                     if (!ранил) {
                        кому.takeKnockback(0.4, this.getX() - кому.getX(), this.getZ() - кому.getZ());
                        кому.velocityModified = true;
                     }

                     McFriend.LOGGER.info("Боря: третий удар во сне — дал сдачи{}", ранил ? "" : " (толчком, без урона)");
                  }
               } else {
                  this.сдачиКому = null;
                  this.сдачиДогоняетС = -1L;
               }
            } else {
               this.сдачиКому = null;
               this.сдачиДогоняетС = -1L;
               McFriend.LOGGER.info("Боря: сдачи — не стал: «Ах так?!» оборвали или упал");
            }
         }
      }
   }

   private DamageSource сдачиУдар() {
      return (DamageSource)this.getWorld().getRegistryManager().get(RegistryKeys.field_42534).getEntry(СДАЧИ_ВИД).map((вид) -> new DamageSource(вид, this)).orElseGet(() -> this.getDamageSources().mobAttack(this));
   }

   protected boolean безСознания() {
      return Faint.лежит(this) || this.погиб || Foe.лежит(this);
   }

   public boolean погиб() {
      return this.погиб;
   }

   public Проводить проводить() {
      return this.проводить;
   }

   public void проводить(Проводить как) {
      this.проводить = как;
      this.ответПроводить = "";
   }

   public String ответПроводить() {
      return this.ответПроводить;
   }

   public void ответПроводить(String ответ) {
      this.ответПроводить = ответ;
   }

   public boolean отказалиПроводить() {
      return this.отказалиПроводить;
   }

   public void отказалиПроводить(boolean было) {
      this.отказалиПроводить = было;
   }

   public Снаряжение снаряжение() {
      return this.снаряжение;
   }

   public ПодЗемлёй подЗемлёй() {
      return this.подЗемлёй;
   }

   public Кирка кирка() {
      return this.кирка;
   }

   public Постройки постройки() {
      return this.постройки;
   }

   public ДругойМир другойМир() {
      return this.другойМир;
   }

   public void смотретьДальше(Vec3d куда, Object чья) {
      if (this.смотрюЧья == чья && this.смотрюНа != null) {
         this.смотрюНа = куда;
      }

   }

   public boolean occludeVibrationSignals() {
      return true;
   }

   public boolean canUsePortals(boolean сПассажирами) {
      return false;
   }

   public boolean canTeleportBetween(World откуда, World куда) {
      return ДругойМир.верхний(куда);
   }

   public Entity teleportTo(TeleportTarget переход) {
      if (!ДругойМир.верхний(переход.comp_2820())) {
         McFriend.LOGGER.info("Боря: в {} меня не перенести — порталы и переносы в другой мир на меня не работают", переход.comp_2820().getRegistryKey().getValue().getPath());
         return null;
      } else {
         return super.teleportTo(переход);
      }
   }

   private boolean неВСвоёмМире() {
      World var2 = this.getWorld();
      if (var2 instanceof ServerWorld мир) {
         if (!ДругойМир.верхний(мир)) {
            if (!this.изЗаписи) {
               McFriend.LOGGER.info("Боря: появиться в {} не могу — только в обычном мире", мир.getRegistryKey().getValue().getPath());
               this.discard();
               return true;
            }

            ServerWorld верх = мир.getServer().getOverworld();
            HomeMemory.Дом дом = this.дом().дом();
            BlockPos куда = дом != null ? BlockPos.ofFloored(дом.x(), (double)дом.низ(), дом.z()) : верх.getSpawnPos();
            верх.getChunk(куда);
            int y = верх.getTopY(net.minecraft.world.Heightmap.Type.field_13203, куда.getX(), куда.getZ());
            McFriend.LOGGER.info("Боря: я в {} — назад в обычный мир, {}", мир.getRegistryKey().getValue().getPath(), куда.toShortString());
            this.teleportTo(new TeleportTarget(верх, new Vec3d((double)куда.getX() + (double)0.5F, дом != null ? (double)куда.getY() : (double)y, (double)куда.getZ() + (double)0.5F), Vec3d.ZERO, this.getYaw(), this.getPitch(), TeleportTarget.NO_OP));
            return true;
         }
      }

      return false;
   }

   protected boolean тихоИдёт() {
      return this.постройки.тьма();
   }

   public Инвентарь инвентарь() {
      return this.инвентарь;
   }

   public ЗапасБлоков запасБлоков() {
      return this.запасБлоков;
   }

   public ЗапасДерева запасДерева() {
      return this.запасДерева;
   }

   public ЗапасЖелеза запасЖелеза() {
      return this.запасЖелеза;
   }

   public Роща роща() {
      return this.роща;
   }

   public void damageArmor(DamageSource откуда, float сколько) {
      this.damageEquipment(откуда, сколько, new EquipmentSlot[]{EquipmentSlot.field_6166, EquipmentSlot.field_6172, EquipmentSlot.field_6174, EquipmentSlot.field_6169});
   }

   public void sendEquipmentBreakStatus(Item что, EquipmentSlot место) {
      super.sendEquipmentBreakStatus(что, место);
      if (!this.getWorld().isClient && место.getType() == net.minecraft.entity.EquipmentSlot.Type.field_6178) {
         McFriend.LOGGER.info("Боря: сломалась броня — {}", что);
         Remark.сказать(this, Lines.БОЙ_СЛОМАЛОСЬ, (Object)null, Set.of("броня"));
         Снаряжение.надеть(this);
      }

      if (!this.getWorld().isClient && место == EquipmentSlot.field_6173) {
         this.кирка.сломалась(this, что);
      }

   }

   public boolean дерётсяСейчас() {
      return this.дерётся;
   }

   public void дерётся(boolean да) {
      this.дерётся = да;
   }

   public boolean бросили() {
      return this.бросили;
   }

   public void бросили(boolean было) {
      this.бросили = было;
   }

   private void ждётОтвета() {
      if (this.age % 40 == 0) {
         boolean ждёт = Wheel.ждётОтвета(this);
         if (ждёт || (FightProgress.естьНаЧтоПотратить() || BoryaProgress.естьНаЧтоПотратить()) && this.age >= this.уровеньПоказанДо) {
            PlayerEntity ты = this.getWorld().getClosestPlayer(this.getX(), this.getY(), this.getZ(), (double)32.0F, (кто) -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
            if (ты instanceof ServerPlayerEntity) {
               ServerPlayerEntity игрок = (ServerPlayerEntity)ты;
               игрок.sendMessage(ждёт ? Text.translatable("mcfriend.wheel.waiting", new Object[]{Text.keybind("key.mcfriend.wheel")}) : Text.translatable("mcfriend.fight.points"), true);
            }

         }
      }
   }

   private void очкоБори() {
      World var2 = this.getWorld();
      if (var2 instanceof ServerWorld мир) {
         BoryaProgress.боряЕсть(мир);
         if (this.age % 20 == 0 && !мир.getPlayers().stream().noneMatch((игрокx) -> (double)игрокx.distanceTo(this) <= (double)32.0F)) {
            int очко = BoryaProgress.новоеОчко();
            if (очко > 0) {
               if (!BoryaProgress.естьНаЧтоПотратить()) {
                  McFriend.LOGGER.info("Боря: новое очко ветки Бори, заработано {}, неистрачено {} — потратить не на что, молчу", очко, BoryaProgress.очки());
               } else {
                  McFriend.LOGGER.info("Боря: новое очко ветки Бори, заработано {}, неистрачено {}", очко, BoryaProgress.очки());
                  мир.spawnParticles(ParticleTypes.field_11211, this.getX(), this.getY() + (double)1.0F, this.getZ(), 40, (double)0.5F, 0.9, (double)0.5F, 0.05);
                  this.показалУровень();

                  for(PlayerEntity игрок : мир.getPlayers()) {
                     if ((double)игрок.distanceTo(this) <= (double)32.0F) {
                        игрок.sendMessage(Text.translatable("mcfriend.borya.point"), true);
                        игрок.playSoundToPlayer(SoundEvents.field_26980, SoundCategory.field_15248, 1.0F, 1.0F);
                        игрок.playSoundToPlayer((SoundEvent)SoundEvents.field_14793.comp_349(), SoundCategory.field_15248, 0.8F, 1.0F);
                        игрок.sendMessage(Text.translatable("mcfriend.borya.point_chat", new Object[]{Text.keybind("key.mcfriend.skills")}).formatted(Formatting.field_1060), false);
                     }
                  }

               }
            }
         }
      }
   }

   public void показалУровень() {
      this.уровеньПоказанДо = this.age + 60;
   }

   public boolean ранен() {
      return this.getHealth() < this.getMaxHealth() / 2.0F;
   }

   private void лечиться() {
      if (!this.погиб && this.isAlive() && !this.isSleeping() && !this.вОбмороке() && !(this.getHealth() >= this.getMaxHealth()) && !(this.meters.value("сытость") < (double)5.0F)) {
         if (this.getWorld().getTime() - this.пострадалВ >= 200L && this.age % 80 == 0) {
            this.heal(1.0F);
         }

      }
   }

   protected void applyDamage(DamageSource откуда, float сколько) {
      if (!(откуда.getAttacker() instanceof PlayerEntity)) {
         float было = this.getHealth();
         super.applyDamage(откуда, сколько);
         if (this.getHealth() < было) {
            this.пострадалВ = this.getWorld().getTime();
         }

      }
   }

   public void onDeath(DamageSource откуда) {
      if (!this.getWorld().isClient && !откуда.isIn(DamageTypeTags.field_42242)) {
         this.setHealth(1.0F);
         if (!this.погиб) {
            this.погибнуть();
         }

      } else {
         super.onDeath(откуда);
      }
   }

   private void погибнуть() {
      this.погиб = true;
      Text причина = this.getDamageTracker().getDeathMessage();
      BlockPos где = this.getBlockPos();
      this.bubble.замолчать();
      this.tasks.прервать(this, "здоровье кончилось");
      this.stop();
      this.diary.write(this.getWorld().getTime(), "без сознания", "упал без сознания", "", 1, "без сознания", причина.getString());
      World var4 = this.getWorld();
      if (var4 instanceof ServerWorld мир) {
         мир.getServer().getPlayerManager().broadcast(Text.translatable("mcfriend.fell", new Object[]{причина, где.getX(), где.getY(), где.getZ()}), false);
      }

      McFriend.LOGGER.info("Боря: ЗДОРОВЬЕ КОНЧИЛОСЬ — без сознания, {} ({})", где.toShortString(), причина.getString());
   }

   public void очнуться() {
      if (this.погиб) {
         this.погиб = false;
         this.setHealth(this.getMaxHealth());
         this.пострадалВ = -4611686018427387904L;
         McFriend.LOGGER.info("Боря: очнулся (/боря очнись)");
      }
   }

   public boolean isInvulnerableTo(DamageSource откуда) {
      return this.погиб && !откуда.isIn(DamageTypeTags.field_42242) || super.isInvulnerableTo(откуда);
   }

   public boolean canTakeDamage() {
      return !this.погиб && super.canTakeDamage();
   }

   public Notes notes() {
      return this.notes;
   }

   public Enemies враги() {
      return this.враги;
   }

   public Ears уши() {
      return (Ears)this.уши.getListener();
   }

   public Watched watched() {
      return this.watched;
   }

   public HomeMemory дом() {
      return this.дом;
   }

   public BoryaBed кровать() {
      return this.кровать;
   }

   public HomeEvents событияДома() {
      return this.событияДома;
   }

   public Water вода() {
      return this.вода;
   }

   public Разлука разлука() {
      return this.разлука;
   }

   public ДолгийБег долгийБег() {
      return this.долгийБег;
   }

   public Ценности ценности() {
      return this.ценности;
   }

   public Голод голод() {
      return this.голод;
   }

   public Цветы цветы() {
      return this.цветы;
   }

   public Рыба рыба() {
      return this.рыба;
   }

   public boolean isLeftHanded() {
      return false;
   }

   public Шахта шахта() {
      return this.шахта;
   }

   public СвояШахта свояШахта() {
      return this.свояШахта;
   }

   public boolean заМнойДалеко() {
      return this.заМнойДалеко;
   }

   public void заМнойДалекоСразу() {
      this.заМнойДалекоПроверить();
   }

   private void тыБылЗаписать() {
      PlayerEntity ты = this.getWorld().getClosestPlayer(this.getX(), this.getY(), this.getZ(), (double)-1.0F, (кто) -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
      if (ты == null) {
         this.тыБыл.clear();
         this.тыБылКто = null;
      } else {
         if (!ты.getUuid().equals(this.тыБылКто)) {
            this.тыБыл.clear();
            this.тыБылКто = ты.getUuid();
         }

         this.тыБыл.addLast(ты.getPos());

         while(this.тыБыл.size() > 6) {
            this.тыБыл.removeFirst();
         }

      }
   }

   public boolean тыОстановился() {
      if (this.тыБыл.size() < 6) {
         return false;
      } else {
         Vec3d было = (Vec3d)this.тыБыл.peekFirst();
         Vec3d стало = (Vec3d)this.тыБыл.peekLast();
         return Math.hypot(стало.x - было.x, стало.z - было.z) < (double)10.0F;
      }
   }

   private void заМнойДалекоПроверить() {
      World var2 = this.getWorld();
      if (var2 instanceof ServerWorld мир) {
         HomeMemory.Дом var9 = this.дом.дом();
         boolean кнопка = this.switched("ходить за мной") || this.дрова != null && this.дрова.заМной || this.найдиЕды != null && this.найдиЕдыЗаМной;
         PlayerEntity ты = мир.getClosestPlayer(this.getX(), this.getY(), this.getZ(), (double)-1.0F, (кто) -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
         if (var9 != null && кнопка && ты != null) {
            double ты_ = Math.hypot(ты.getX() - var9.x(), ты.getZ() - var9.z());
            double он = Math.hypot(this.getX() - var9.x(), this.getZ() - var9.z());
            if (!this.заМнойДалеко && ты_ > (double)100.0F && он > (double)100.0F) {
               this.заМнойДалеко = true;
               McFriend.LOGGER.info("Боря: мы с кнопкой далеко от дома (ты в {} бл, я в {} бл) — «Иди за мной» заперта, пока оба не вернёмся к дому", String.format(Locale.ROOT, "%.0f", ты_), String.format(Locale.ROOT, "%.0f", он));
            } else if (this.заМнойДалеко && ты_ <= (double)32.0F && он <= (double)32.0F) {
               this.заМнойДалеко = false;
               McFriend.LOGGER.info("Боря: мы оба у дома — «Иди за мной» снова можно выключить");
            }

         } else {
            if (this.заМнойДалеко) {
               this.заМнойДалеко = false;
               McFriend.LOGGER.info("Боря: кнопка «Иди за мной» далеко от дома больше не заперта — {}", var9 == null ? "дома нет" : (!кнопка ? "кнопка выключена" : "тебя в этом мире нет"));
            }

         }
      }
   }

   public Weather погода() {
      return this.погода;
   }

   public Shelter укрытие() {
      return this.укрытие;
   }

   public RainTalk оДожде() {
      return this.оДожде;
   }

   public void updateEventHandler(BiConsumer<EntityGameEventHandler<?>, ServerWorld> вешать) {
      World var3 = this.getWorld();
      if (var3 instanceof ServerWorld мир) {
         вешать.accept(this.уши, мир);
      }

   }

   public Diary diary() {
      return this.diary;
   }

   protected void given(PlayerEntity who, ItemStack what) {
      super.given(who, what);
      this.noteGift(what, who);
   }

   protected ActionResult interactMob(PlayerEntity player, Hand hand) {
      return ActionResult.field_5811;
   }

   private void gather() {
      if (!this.isInPose(EntityPose.field_18078)) {
         if (++this.sinceGathered >= 10) {
            this.sinceGathered = 0;
            double reach = Settings.get().pickupReach();
            Box коробка = this.getBoundingBox().expand(reach, (double)0.5F, reach);
            Predicate<ItemEntity> берёт = Drops.ОТЛЕЖАВШЕЕСЯ.and((лежит) -> this.проситДело(лежит) || Drops.notFrom(this).test(лежит) && (брошеноТобой(лежит) && !this.цветокМусор(лежит) && !this.броски.ждётСуда(лежит) && !ПодЗемлёй.лишнийКамень(this, лежит) || this.хочетПоднять(лежит)));

            for(Drops.Taken taken : Drops.gather(this, коробка, this::stow, берёт)) {
               this.взял(taken);
            }

            this.инвентарь.подбор(this, коробка, берёт);
         }
      }
   }

   private void взял(Drops.Taken taken) {
      long когда = this.getWorld().getTime();
      this.noteGift(taken.what(), taken.from());
      this.подобрал = new Подобрал(taken.what().copy(), taken.from(), когда, когда - (long)taken.возраст());
      this.подобрано.addLast(this.подобрал);
      if (this.подобрано.size() > 32) {
         this.подобрано.removeFirst();
      }

      this.цветы.подобрал(this, taken);
      this.подЗемлёй.подобрал(this, taken);
      this.рыба.подобрал(this, taken);
      this.снаряжение.инструменты().подобрал(this, taken);
      this.ценности.подобрал(this, taken);
   }

   public boolean притянуть(ItemEntity лежит) {
      boolean взял = false;

      for(Drops.Taken taken : Drops.gather(this, лежит.getBoundingBox(), this::stow, Drops.ОТЛЕЖАВШЕЕСЯ.and((e) -> e == лежит))) {
         this.взял(taken);
         взял = true;
      }

      return взял;
   }

   private boolean хочетПоднять(ItemEntity лежит) {
      long сейчас = this.getWorld().getTime();
      this.хочет.values().removeIf((хx) -> хx.до() < сейчас);

      for(Хочет х : this.хочет.values()) {
         if (х.что().test(лежит)) {
            return true;
         }
      }

      return false;
   }

   private static boolean брошеноТобой(ItemEntity лежит) {
      return лежит.getOwner() instanceof PlayerEntity;
   }

   private boolean проситДело(ItemEntity лежит) {
      return this.хочет.containsKey("обратно") && ((Хочет)this.хочет.get("обратно")).что().test(лежит) && ((Хочет)this.хочет.get("обратно")).до() >= this.getWorld().getTime();
   }

   public void хочу(String зачем, Predicate<ItemEntity> что, long до) {
      this.хочет.put(зачем, new Хочет(что, до));
   }

   public void неХочу(String зачем) {
      this.хочет.remove(зачем);
   }

   public UUID найдиЕды() {
      return this.найдиЕды;
   }

   public long найдиЕдыС() {
      return this.найдиЕдыС;
   }

   public boolean найдиЕдыЗаМной() {
      return this.найдиЕдыЗаМной;
   }

   public void найдиЕды(UUID кому, long с, boolean заМной) {
      this.найдиЕды = кому;
      this.найдиЕдыС = с;
      this.найдиЕдыЗаМной = заМной;
      this.найдиЕдыПозвал = false;
   }

   public boolean найдиЕдыПозвал() {
      return this.найдиЕдыПозвал;
   }

   public void найдиЕдыПозвать() {
      this.найдиЕдыПозвал = true;
      this.найдиЕдыЗаМной = true;
   }

   public Request дрова() {
      return this.дрова;
   }

   public void дрова(Request просьба) {
      this.дрова = просьба;
   }

   public long помощьНеНадо() {
      return this.помощьНеНадо;
   }

   public void помощьНеНадо(long серия) {
      this.помощьНеНадо = серия;
   }

   public boolean уДома() {
      return this.уДома;
   }

   public boolean домойПоКнопке() {
      return this.домойПоКнопке;
   }

   public void домой() {
      this.домойПоКнопке = true;
      this.домойРазошлись = false;
      this.домДошёл = false;
      this.уДома = true;
      McFriend.LOGGER.info("Боря: «Иди домой» — иду домой сам");
   }

   public boolean молчитБезТебя() {
      return this.уДома && this.getWorld().getClosestPlayer(this, (double)24.0F) == null;
   }

   private boolean ударНеСбиваетДорогуДомой(DamageSource откуда) {
      return УДАР_НЕ_СБИВАЕТ_ДОМОЙ && !(откуда.getAttacker() instanceof PlayerEntity) && this.tasks.current() instanceof HomeIdle && this.вПутиДомой();
   }

   public boolean вПутиДомой() {
      HomeMemory.Дом д = this.дом.дом();
      return this.уДома && д != null && (!this.домДошёл || Math.hypot(this.getX() - д.x(), this.getZ() - д.z()) > (double)32.0F);
   }

   public void домДошёл(boolean да) {
      this.домДошёл = да;
   }

   public boolean поздороваться() {
      return this.поздороваться;
   }

   public void поздороваться(boolean да) {
      this.поздороваться = да;
   }

   protected boolean короткийПервый(BlockPos from, BlockPos where) {
      boolean приЗлых = СПОСОБ_ЗЛЫЕ == 2 && this.вПутиДомой() && this.злыеРядом().есть();
      if ((this.tasks().заТобой() || приЗлых) && !(from.getSquaredDistance(where) <= (double)4096.0F) && !подЗемлёй(this.getWorld(), from)) {
         HomeMemory.Дом дом = this.дом().дом();
         return дом == null || Math.hypot((double)from.getX() + (double)0.5F - дом.x(), (double)from.getZ() + (double)0.5F - дом.z()) > (double)32.0F;
      } else {
         return false;
      }
   }

   public void освободился() {
      this.уДомаПроверить();
   }

   public String дроваОтказ() {
      return this.дроваОтказ;
   }

   public void дроваОтказ(String почему) {
      this.дроваОтказ = почему;
   }

   public String едаОтказ() {
      return this.едаОтказ;
   }

   public void едаОтказ(String почему) {
      this.едаОтказ = почему;
   }

   private void дроваОтказПроверить() {
      if (this.age % 20 == 0) {
         World var2 = this.getWorld();
         if (var2 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var2;
            if (!this.едаОтказ.isEmpty()) {
               label38: {
                  if ("устал".equals(this.едаОтказ)) {
                     if (Tiredness.устал(this)) {
                        break label38;
                     }
                  } else if (Wood.дождь(мир, this)) {
                     break label38;
                  }

                  this.едаОтказ = "";
               }
            }

            if (this.дроваОтказ.isEmpty()) {
               return;
            }

            boolean прошло = "дождь".equals(this.дроваОтказ) ? !Wood.дождь(мир, this) : !Tiredness.устал(this);
            if (прошло) {
               this.дроваОтказ = "";
            }

            return;
         }
      }

   }

   private void уДомаПроверить() {
      Task сейчас = this.tasks.current();
      boolean занят = сейчас != null && !(сейчас instanceof NothingToDo) && !"ходить за мной".equals(сейчас.name()) && !(сейчас instanceof HomeIdle) && !(сейчас instanceof УВхода);
      PlayerEntity ты = this.getWorld().getClosestPlayer(this.getX(), this.getY(), this.getZ(), (double)-1.0F, (кто) -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
      boolean вШахте = this.шахта.нельзяЗаТобой();
      boolean рядом = ты != null && (double)this.distanceTo(ты) <= (double)60.0F && !вШахте;
      boolean домЕсть = this.дом.дом() != null;
      boolean наблюдаешь = ты == null && this.getWorld().getPlayers().stream().anyMatch(PlayerEntity::isSpectator);
      boolean умер = ты == null && this.getWorld().getPlayers().stream().anyMatch((п) -> !п.isAlive() && !п.isSpectator());
      if (this.домойПоКнопке) {
         double до = ты == null ? Double.MAX_VALUE : (double)this.distanceTo(ты);
         if (до > (double)60.0F) {
            this.домойРазошлись = true;
         }

         if (домЕсть && !this.switched("ходить за мной") && (!this.домойРазошлись || !(до <= (this.домДошёл ? (double)60.0F : (double)20.0F)))) {
            this.уДома = true;
            this.былЗанят = занят;
            return;
         }

         this.домойПоКнопке = false;
         this.домойРазошлись = false;
         McFriend.LOGGER.info("Боря: «Иди домой» — всё, {}", !домЕсть ? "дома нет" : (this.switched("ходить за мной") ? "«Иди за мной»" : "ты пришёл"));
      }

      if ((this.былЗанят || наблюдаешь || this.шахта.пораДомой(this)) && !занят && !рядом && домЕсть && !this.switched("ходить за мной") && !this.уДома && !умер && !this.пешкомПослеСмерти && !this.свояШахта.вПоходе()) {
         this.уДома = true;
         McFriend.LOGGER.info("Боря: освободился без тебя — буду у дома");
      }

      if (this.уДома && (рядом || this.switched("ходить за мной") || !домЕсть)) {
         this.уДома = false;
         McFriend.LOGGER.info("Боря: у дома — всё, {}", рядом ? "ты пришёл" : (this.switched("ходить за мной") ? "«Иди за мной»" : "дома нет"));
      }

      this.былЗанят = занят;
   }

   public boolean былРядом() {
      return this.былРядом;
   }

   public void пешкомКТебе() {
      this.пешкомПослеСмерти = true;
      this.былРядом = false;
      if (!this.getWorld().isClient) {
         OwnLoading.держать(this);
      }

   }

   public boolean пешкомПослеСмерти() {
      return this.пешкомПослеСмерти || this.другойМир.домойПешком();
   }

   private void послеСмертиПроверить() {
      World var2 = this.getWorld();
      if (var2 instanceof ServerWorld мир) {
         PlayerEntity ты = мир.getClosestPlayer(this.getX(), this.getY(), this.getZ(), (double)-1.0F, (кто) -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
         if (ты instanceof ServerPlayerEntity игрок) {
            int смертей = игрок.getStatHandler().getStat(Stats.field_15419.getOrCreateStat(Stats.field_15421));
            double даль = (double)this.distanceTo(игрок);
            if (this.твоихСмертей >= 0 && смертей >= this.твоихСмертей) {
               if (смертей > this.твоихСмертей) {
                  this.твоихСмертей = смертей;
                  if (даль > (double)60.0F) {
                     this.пешкомПослеСмерти = true;
                     this.былРядом = false;
                     McFriend.LOGGER.info("Боря: ты умер — иду к тебе пешком, без телепорта, пока не подойду ближе {} (ты в {} бл)", String.format("%.0f", (double)60.0F), String.format("%.0f", даль));
                  }
               }
            } else {
               this.твоихСмертей = смертей;
            }

            if (this.пешкомПослеСмерти && даль <= (double)60.0F) {
               this.пешкомПослеСмерти = false;
               McFriend.LOGGER.info("Боря: дошёл до тебя после твоей смерти (в {} бл) — телепорт снова можно", String.format("%.0f", даль));
            }

         }
      }
   }

   private void рядомПроверить() {
      Task сейчас = this.tasks.current();
      boolean свободен = !this.ordered() && (сейчас == null || сейчас instanceof NothingToDo || сейчас instanceof УВхода || "ходить за мной".equals(сейчас.name()));
      if (свободен) {
         if (!this.былРядом) {
            PlayerEntity ты = this.getWorld().getClosestPlayer(this.getX(), this.getY(), this.getZ(), (double)-1.0F, (кто) -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
            if (ты != null && (double)this.distanceTo(ты) <= (double)60.0F) {
               this.былРядом = true;
               McFriend.LOGGER.info("Боря: рядом с тобой — отстану, догоню телепортом");
            }
         }

      } else {
         boolean поручениеСКнопкой = this.дрова != null && this.дрова.заМной || this.найдиЕды != null && this.найдиЕдыЗаМной;
         if (this.былРядом && !this.switched("ходить за мной") && !поручениеСКнопкой && (!(сейчас instanceof Поесть) || !this.switched("ходить за мной")) && !(сейчас instanceof Fight) && !(сейчас instanceof Foe)) {
            this.былРядом = false;
         }

      }
   }

   public Подобрал подобрал() {
      return this.подобрал;
   }

   public Collection<Подобрал> подобрано() {
      return Collections.unmodifiableCollection(this.подобрано);
   }

   private void noteGift(ItemStack what, PlayerEntity from) {
      if (from != null && !what.isEmpty()) {
         Task now = this.tasks.current();
         this.diary.write(this.getWorld().getTime(), "игрок дал", what.getName().getString(), Registries.ITEM.getId(what.getItem()).toString(), what.getCount(), now == null ? "" : now.name());
         Talk.gift(this, from, what);
      }
   }

   protected void mobTick() {
      super.mobTick();
      this.notes.tidy(this.getWorld().getTime());
      this.gather();

      for(Panel.Flip flip : Panel.flips(this.getId())) {
         this.flip(flip.name(), flip.on());
      }

      TalkPanel.take(this);

      for(Panel.Edit edit : Panel.take(this.getId())) {
         this.meters.set(edit.meter(), edit.value());
      }

      for(Panel.Forget forget : Panel.forgets(this.getId())) {
         this.diary.drop(forget.entry());
      }

      this.усталость.tick(this);
      if (this.ordered && Tiredness.безСил(this)) {
         McFriend.LOGGER.info("Боря: сил нет — приказ бросаю");
         this.stop();
         Remark.сказать(this, Lines.БЕЗ_СИЛ, (Object)null);
      }

      this.ворчит();
      this.сдачи();
      this.когдаПодойдёшь();
      this.броски.тик(this);
      this.глядетьНаБросок();
      this.ворчаГлядит();
      this.смотритПокаГоворит();
      this.отвечаетГлядя();
      this.тебеГлядит();
      this.послеДракиГлядит();
      if (Tiredness.шагом(this) && !this.удирает) {
         this.наШаг("устал");
      }

      for(Meters.Change change : this.meters.tick()) {
         McFriend.LOGGER.info("Боря: {} {} — пояс {} из {}", new Object[]{change.meter().name(), change.down() ? "упало до" : "поднялось до", change.to(), change.meter().levels() - 1});
      }

      this.уши().небо(this);
      this.уши().взрывы(this);
      this.watched.tick(this);
      this.погода.tick(this);
      this.укрытие.tick(this);
      WeatherPanel.боря(this);
      if (this.дом.tick(this)) {
         this.событияДома.проверить(this, this.дом.игрок(), this.дом.последние());
         this.кровать.проверить(this);
      }

      if (this.age % 20 == 0) {
         this.кровать.глядеть(this);
      }

      if (this.age % 20 == 0) {
         this.кровать.сказатьПроНовую(this);
      }

      this.шахта.tick(this);
      this.свояШахта.tick(this);
      this.разлука.tick(this);
      this.голод.tick(this);
      this.послеСмертиПроверить();
      this.уДомаПроверить();
      boolean тихо = this.молчитБезТебя();
      this.met.молчит(тихо);
      this.said.молчит(тихо);
      if (this.поздороваться && this.age % 5 == 0) {
         Появление.поздороваться(this);
      }

      this.дроваОтказПроверить();
      this.рядомПроверить();
      if (this.age % 20 == 0) {
         this.заМнойДалекоПроверить();
         this.тыБылЗаписать();
      }

      this.враги.tick(this);
      this.лечиться();
      if (this.отказалиПроводить && this.getWorld().isDay()) {
         this.отказалиПроводить = false;
      }

      if (this.switched("ходить за мной") && Появление.первыеДни(this.getWorld())) {
         this.flip("ходить за мной", false);
      }

      if (this.бросили && this.getWorld().isDay()) {
         this.бросили = false;
      }

      this.очкоБори();
      this.ждётОтвета();
      Teleport.tick(this);
      this.долгийБег.tick(this);
      this.tasks.tick(this);
      this.снаряжение.тик(this);
      this.запасБлоков.тик(this);
      this.запасДерева.тик(this);
      this.запасЖелеза.тик(this);
      this.роща.тик(this);
      this.постройки.tick(this);
      this.подЗемлёй.tick(this);
      this.кирка.tick(this);
      this.другойМир.tick(this);
      this.щитЗамедляет();
      if (this.isSleeping() && !(this.tasks.current() instanceof Sleep)) {
         this.wakeUp();
         this.bubble.спит(false);
      } else if (this.isSleeping()) {
         this.getSleepingPosition().ifPresent((к) -> {
            this.setPosition((double)к.getX() + (double)0.5F, (double)к.getY() + (double)0.6875F, (double)к.getZ() + (double)0.5F);
            this.setVelocity(Vec3d.ZERO);
         });
      }

      this.вода.tick(this);
      this.оДожде.tick(this);
      this.обУсталости.tick(this);
      if (Panel.running() && ++this.sinceShown >= 5) {
         this.sinceShown = 0;
         Panel.publish(this.getId(), this.snapshot());
      }

   }

   private String snapshot() {
      StringBuilder json = new StringBuilder();
      json.append("{\"кто\":").append(this.getId()).append(",\"имя\":").append(Panel.quote(this.getName().getString())).append(",\"где\":").append(Panel.quote(String.format("%d, %d, %d", this.getBlockPos().getX(), this.getBlockPos().getY(), this.getBlockPos().getZ()))).append(",\"дело\":").append(Panel.quote(this.ordered ? "приказ человека" : this.tasks.now())).append(",\"здоровье\":").append(Panel.quote(String.format(Locale.ROOT, "%.1f из %.0f", this.getHealth(), this.getMaxHealth()))).append(",\"погода\":").append(Panel.quote(this.погода.сейчас().словами())).append(",\"мокрый\":").append(this.вода.мокрый() ? this.вода.уровень() : 0).append(",\"вВоде\":").append(this.вода.вВоде()).append(",\"укрытие\":").append(Panel.quote(this.укрытие.словами())).append(",\"показатели\":[");
      boolean first = true;

      for(Meter meter : this.meters.all()) {
         if (!first) {
            json.append(',');
         }

         first = false;
         json.append("{\"имя\":").append(Panel.quote(meter.name())).append(",\"число\":").append(round(meter.value())).append(",\"низ\":").append(round(meter.min())).append(",\"верх\":").append(round(meter.max())).append(",\"пояс\":").append(meter.level()).append(",\"поясов\":").append(meter.levels()).append(",\"заминуту\":").append(round(meter.perMinute())).append(",\"границы\":[");
         double[] edges = meter.edges();

         for(int i = 0; i < edges.length; ++i) {
            if (i > 0) {
               json.append(',');
            }

            json.append(round(edges[i]));
         }

         json.append("]}");
      }

      json.append("],\"выключатели\":[");
      boolean firstSwitch = true;

      for(Map.Entry<String, Boolean> one : this.switches.entrySet()) {
         if (!firstSwitch) {
            json.append(',');
         }

         firstSwitch = false;
         json.append("{\"имя\":").append(Panel.quote((String)one.getKey())).append(",\"включён\":").append(one.getValue()).append('}');
      }

      json.append("],\"журнал\":[");
      long now = this.getWorld().getTime();
      boolean firstEntry = true;

      for(Diary.Entry entry : this.diary.all(now)) {
         if (!firstEntry) {
            json.append(',');
         }

         firstEntry = false;
         json.append("{\"номер\":").append(entry.id()).append(",\"назад\":").append((now - entry.when()) / 20L).append(",\"что\":").append(Panel.quote(entry.what())).append(",\"с\":").append(Panel.quote(entry.detail())).append(",\"вещь\":").append(Panel.quote(entry.thing())).append(",\"сколько\":").append(entry.count()).append(",\"дело\":").append(Panel.quote(entry.chapter())).append(",\"почему\":").append(Panel.quote(entry.why())).append(",\"кому\":").append(Panel.quote(entry.whom())).append(",\"где\":").append(Panel.quote(entry.place())).append(",\"когда\":").append(Panel.quote(entry.daytime())).append(",\"класс\":").append(Panel.quote(Diary.классСобытия(entry.what()).имя)).append('}');
      }

      return json.append("]}").toString();
   }

   public boolean switched(String name) {
      return Boolean.TRUE.equals(this.switches.get(name));
   }

   public void flip(String name, boolean on) {
      if (this.switches.containsKey(name)) {
         this.switches.put(name, on);
      }

      if ("ходить за мной".equals(name)) {
         this.заМнойМесто = null;
      }

   }

   public BlockPos заМнойМесто() {
      return this.заМнойМесто;
   }

   public long заМнойС() {
      return this.заМнойС;
   }

   public void заМнойОтсюда(BlockPos место, long с) {
      this.заМнойМесто = место;
      this.заМнойС = с;
   }

   private static String round(double raw) {
      return String.format(Locale.ROOT, "%.2f", raw);
   }

   public boolean ordered() {
      return this.ordered;
   }

   public int trip() {
      return this.trip;
   }

   public Tasks tasks() {
      return this.tasks;
   }

   public boolean hurrying() {
      return this.hurry;
   }

   public void hurry(boolean hurry) {
      this.hurry = hurry;
   }

   protected boolean runsNow() {
      if (Tiredness.шагом(this) && !this.удирает) {
         return false;
      } else if (this.ordered) {
         return super.runsNow();
      } else if (!this.удирает && !this.догоняет) {
         return this.hurry && super.runsNow();
      } else {
         return true;
      }
   }

   public void догоняет(boolean надо) {
      this.догоняет = надо;
   }

   public boolean удираетСейчас() {
      return this.удирает;
   }

   public void удирает(boolean надо) {
      this.удирает = надо;
   }

   public boolean бежитОтЗлого() {
      return this.бежитОтЗлого;
   }

   public void бежитОтЗлого(boolean надо) {
      if (надо && !this.бежитОтЗлого) {
         this.eyes().наБегу();
      }

      this.бежитОтЗлого = надо;
   }

   protected boolean mayRunInstead() {
      if (Tiredness.шагом(this) && !this.удирает) {
         return false;
      } else {
         return this.ordered || this.hurry;
      }
   }

   public boolean sendTo(BlockPos destination, PlayerEntity owner) {
      if (owner != null && this.погиб) {
         return false;
      } else if (owner == null || !Tiredness.безСил(this) && !this.вОбмороке()) {
         this.ordered = owner != null;
         this.digging = false;
         this.подСебя = false;
         this.подЗемлёйКопает = false;
         this.наверхЖдуС = -1L;
         ++this.trip;
         this.присел = false;
         return super.sendTo(destination, owner);
      } else {
         McFriend.LOGGER.info("Боря: приказ не беру — сил нет");
         Remark.сказать(this, Lines.НЕ_ПОЙДУ, (Object)null);
         return false;
      }
   }

   public void stop() {
      super.stop();
      this.ordered = false;
      this.digging = false;
      this.подСебя = false;
      this.подЗемлёйКопает = false;
      this.наверхЖдуС = -1L;
      ++this.trip;
   }

   protected void fled() {
      ++this.trip;
      this.присел = false;
   }

   public void requestTeleport(double x, double y, double z) {
      super.requestTeleport(x, y, z);
      this.держатьПослеПереноса();
   }

   public boolean teleport(ServerWorld мир, double x, double y, double z, Set<PositionFlag> как, float поворот, float наклон) {
      boolean вышло = super.teleport(мир, x, y, z, как, поворот, наклон);
      this.держатьПослеПереноса();
      return вышло;
   }

   private void держатьПослеПереноса() {
      World var2 = this.getWorld();
      if (var2 instanceof ServerWorld мир) {
         if (this.isAlive() && !this.isRemoved()) {
            мир.method_8497(this.getChunkPos().x, this.getChunkPos().z);
            OwnLoading.держать(this);
         }
      }

   }

   public void целишьсяВ(BlockPos клетка) {
      this.целишьсяВ = клетка.toImmutable();
      this.целишьсяКогда = this.getWorld().getTime();
   }

   public BlockPos целишьсяВ() {
      return this.целишьсяВ;
   }

   public long целишьсяКогда() {
      return this.целишьсяКогда;
   }

   public void сломалРядом(BlockPos блок) {
      this.сломалГде = блок.toImmutable();
      this.сломалКогда = this.getWorld().getTime();
   }

   public BlockPos сломалГде() {
      return this.сломалГде;
   }

   public long сломалКогда() {
      return this.сломалКогда;
   }

   protected boolean постоять(Move move) {
      return super.постоять(move) || this.вода.постоять(this, move) || this.стоитГлядя() || this.стоитНаЗвук();
   }

   public void стоятьНаЗвук(int тиков) {
      this.стоитНаЗвукДо = this.age + тиков;
   }

   private boolean стоитНаЗвук() {
      return this.age < this.стоитНаЗвукДо && this.isOnGround() && !this.isTouchingWater() && !this.isClimbing();
   }

   protected boolean hasWaterDoor() {
      return true;
   }

   protected Danger злыеРядом() {
      if (!this.вПутиДомой()) {
         return Danger.NONE;
      } else {
         List<Vec3d> где = new ArrayList();

         for(MobEntity м : this.getWorld().getEntitiesByClass(MobEntity.class, this.getBoundingBox().expand((double)48.0F), (мx) -> мx instanceof Monster && мx.isAlive())) {
            boolean ударил = м == this.getAttacker() && this.age - this.getLastAttackedTime() <= 40;
            if (this.враги.знает(м) || м.getTarget() == this || ударил) {
               где.add(м.getPos());
            }
         }

         return где.isEmpty() ? Danger.NONE : new Danger(List.copyOf(где));
      }
   }

   protected boolean объезжатьЗлых() {
      return this.tasks.current() instanceof HomeIdle;
   }

   public Moves.Body body() {
      Moves.Body body = super.body();
      body = body.digging(body.digging().withShaft());
      if (this.подСебя) {
         Moves.Digging копать = this.ordered ? body.digging() : body.digging().only(Moves.Only.NATURE).own(this.постройка.блоки());
         if (this.копатьЗаБлоками && !this.ordered) {
            копать = копать.чужое(this.твоёРядом());
         }

         Moves.Body последняя = body.digging(копать.lastResort()).laying(Moves.Laying.NO);
         return !this.ordered && !this.вплавь ? последняя.afraidOfWater() : последняя;
      } else if (this.ordered) {
         return body;
      } else {
         Moves.Laying стелет = !this.строить && !this.подЗемлёйКопает ? Moves.Laying.NO : body.laying().cautious();
         boolean вШахте = this.вШахтеКопает();
         Moves.Digging копать = !this.подЗемлёйКопает && !вШахте ? body.digging().only(Moves.Only.NATURE).own(this.постройка.блоки()) : body.digging().only(this.естьКирка() ? Moves.Only.ANY : Moves.Only.МЯГКОЕ).own(this.постройка.блоки()).чужое(this.твоёРядом());
         if (this.копатьЗаБлоками) {
            копать = копать.чужое(this.твоёРядом());
         }

         Moves.Body сам = body.digging(!this.digging && !вШахте && !this.выбираетсяНаружу() ? копать.underfootOnly() : копать).laying(стелет);
         Moves.Body итог = this.вплавь ? сам : сам.afraidOfWater();
         return итог.danger(this.злыеРядом());
      }
   }

   public void вплавь(boolean можно) {
      this.вплавь = можно;
   }

   public void строить(boolean можно) {
      this.строить = можно;
   }

   public void строитьЕслиНет(boolean можно) {
      this.строитьЕслиНет = можно;
   }

   public void копатьЗаБлоками(boolean можно) {
      this.копатьЗаБлоками = можно;
   }

   private Set<BlockPos> твоёРядом() {
      World var2 = this.getWorld();
      if (!(var2 instanceof ServerWorld мир)) {
         return Set.of();
      } else {
         HashSet var8 = new HashSet();

         for(long к : Placed.of(мир).рядом(this.getBlockPos(), 72)) {
            var8.add(BlockPos.fromLong(к));
         }

         var8.addAll(this.свояШахта().неКопать());
         return var8;
      }
   }

   public boolean естьЧемСтроить() {
      return this.howMany(Items.COBBLESTONE) + this.howMany(Items.DIRT) > 0;
   }

   protected boolean стелитьВообще() {
      return !this.ordered || super.стелитьВообще();
   }

   protected boolean кирпич(ItemStack stack) {
      return super.кирпич(stack) && (this.ordered || stack.isOf(Items.COBBLESTONE) || stack.isOf(Items.DIRT));
   }

   protected int кирпичей(ItemStack found) {
      return this.ordered ? super.кирпичей(found) : this.howMany(Items.COBBLESTONE) + this.howMany(Items.DIRT);
   }

   protected void положил(BlockPos cell) {
      if (!this.ordered) {
         this.постройка.положил(cell);
      }

   }

   public Постройка постройка() {
      return this.постройка;
   }

   public void вплавьДо(long до) {
      this.вплавьДо = до;
   }

   protected boolean плывётПоДелу() {
      return this.getWorld().getTime() < this.вплавьДо;
   }

   public void безЛопаты(boolean нельзя) {
      this.безЛопаты = нельзя;
   }

   public boolean подЗемлёйКопает() {
      return this.подЗемлёйКопает;
   }

   private boolean вШахтеКопает() {
      boolean var10000;
      if (!this.пешком) {
         World var2 = this.getWorld();
         if (var2 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var2;
            if (Where.подЗемлёй(мир, this.getBlockPos())) {
               var10000 = true;
               return var10000;
            }
         }
      }

      var10000 = false;
      return var10000;
   }

   public void пешком(boolean только) {
      this.пешком = только;
   }

   private boolean подЗемлёйКопатьЕсть() {
      if (this.выбираетсяНаружу()) {
         return true;
      } else {
         Task дело = this.tasks().current();
         if (дело != null && !(дело instanceof ПоказываетРуду) && !(дело instanceof Разглядывает) && !(дело instanceof NothingToDo)) {
            BlockPos цель = this.цельХода();
            return цель != null && this.getWorld().getClosestPlayer((double)цель.getX() + (double)0.5F, (double)цель.getY(), (double)цель.getZ() + (double)0.5F, (double)8.0F, (кто) -> !кто.isSpectator() && кто.isAlive()) != null;
         } else {
            return false;
         }
      }
   }

   protected boolean наверхБезКирки(BlockPos from) {
      if (!this.естьКирка()) {
         World var3 = this.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            long var8 = мир.getTime();
            if (this.наверхЖдуС >= 0L && var8 - this.наверхЖдуС > 600L) {
               return false;
            }

            int x = from.getX();
            int z = from.getZ();
            мир.method_8497(x >> 4, z >> 4);
            BlockPos над = new BlockPos(x, мир.getTopY(net.minecraft.world.Heightmap.Type.field_13203, x, z), z);
            if (Teleport.наверх(this, над)) {
               this.наверхЖдуС = -1L;
               McFriend.LOGGER.info("Боря: выбираюсь наверх, а кирки нет — камень рукой не ломаю: наверх над собой, в {}, дальше пешком", this.getBlockPos().toShortString());
               return true;
            }

            if (this.наверхЖдуС < 0L) {
               this.наверхЖдуС = var8;
               McFriend.LOGGER.info("Боря: выбираюсь наверх, а кирки нет — наверх перенестись не вышло (ты видишь или места нет): жду");
            }

            return true;
         }
      }

      return false;
   }

   public boolean естьКирка() {
      if (!кирка(this.getMainHandStack()) && !кирка(this.getOffHandStack())) {
         for(int i = 0; i < this.bag().size(); ++i) {
            if (кирка(this.bag().getStack(i))) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   private static boolean кирка(ItemStack s) {
      return s.getItem() instanceof PickaxeItem && !КиркаХозяйки.спрятана(s) && МешокБори.поСилам(s);
   }

   protected boolean mustReach() {
      return this.подСебя;
   }

   protected boolean послеПоследней() {
      if (!this.подСебя) {
         return false;
      } else {
         this.подСебя = false;
         if (!this.обычныйПусто() && !this.давноНеБлиже()) {
            if (this.обычныйИсчерпан()) {
               this.круговБезТолку = this.ближеТик() == this.кругБлижеТик ? this.круговБезТолку + 1 : 1;
               this.кругБлижеТик = this.ближеТик();
               if (this.круговБезТолку >= 2) {
                  this.круговБезТолку = 0;
                  McFriend.LOGGER.info("Боря: поиск обшарил всё, дороги нет и с копанием, второй круг подряд — сдаюсь сразу");
                  return false;
               }
            } else {
               this.круговБезТолку = 0;
            }

            McFriend.LOGGER.info("Боря: последняя попытка пути до цели не дала — снова обычный поиск");
            return true;
         } else {
            return false;
         }
      }
   }

   protected boolean tryHarder(String why) {
      if (this.пешком) {
         return false;
      } else if (this.строитьЕслиНет && !this.строить && !this.подСебя) {
         this.строить = true;
         McFriend.LOGGER.info("Боря: {} — пешком к тебе не пройти, строю дорогу", why);
         return true;
      } else {
         if (!this.подЗемлёйКопает && !this.подСебя) {
            World var3 = this.getWorld();
            if (var3 instanceof ServerWorld) {
               ServerWorld мирПодЗемлёй = (ServerWorld)var3;
               if (Where.подЗемлёй(мирПодЗемлёй, this.getBlockPos()) && this.подЗемлёйКопатьЕсть()) {
                  this.подЗемлёйКопает = true;
                  this.digging = true;
                  McFriend.LOGGER.info("Боря: {} — под землёй дороги нет: копаю {}, строю тем, что есть, твоё не трогаю", why, this.естьКирка() ? "всё, кроме твоего" : "рукой (земля, песок, гравий)");
                  return true;
               }
            }
         }

         if (!this.безЛопаты && !this.подСебя) {
            if (!this.ordered && !this.digging) {
               if (this.копатьЗаБлоками) {
                  this.digging = true;
                  McFriend.LOGGER.info("Боря: {} — иду за блоками: прокапываю природное, твоё не трогаю", why);
                  return true;
               } else if (!this.застрял()) {
                  McFriend.LOGGER.info("Боря: {} — но я не застрял, копать не стану", why);
                  return false;
               } else {
                  this.digging = true;
                  McFriend.LOGGER.info("Боря: {} — застрял, пробую ещё раз, с лопатой (только природное)", why);
                  return true;
               }
            } else {
               this.подСебя = true;
               McFriend.LOGGER.info("Боря: {} — последняя попытка: копать под себя, без стройки", why);
               return true;
            }
         } else {
            return false;
         }
      }
   }

   private boolean застрял() {
      World мир = this.getWorld();
      Spots.Columns колонны = Spots.of(мир);
      double рост = (double)this.getHeight();
      ArrayDeque<BlockPos> очередь = new ArrayDeque();
      Set<BlockPos> были = new HashSet();
      очередь.add(this.getBlockPos());
      были.add(this.getBlockPos());
      int[][] стороны = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
      int[] высоты = new int[]{0, 1, -1, -2, -3};

      while(!очередь.isEmpty()) {
         BlockPos здесь = (BlockPos)очередь.poll();

         for(int[] с : стороны) {
            int x = здесь.getX() + с[0];
            int z = здесь.getZ() + с[1];
            if (!колонны.loaded(x, z)) {
               return false;
            }

            for(int dy : высоты) {
               BlockPos туда = new BlockPos(x, здесь.getY() + dy, z);
               BlockState там = мир.getBlockState(туда);
               if (!Terrain.wet(там) && Terrain.standable(мир, туда, рост, там)) {
                  if (были.add(туда)) {
                     if (были.size() >= 64) {
                        return false;
                     }

                     очередь.add(туда);
                  }
                  break;
               }
            }
         }
      }

      return true;
   }

   public void remove(Entity.RemovalReason reason) {
      if (!this.getWorld().isClient) {
         OwnLoading.отпустить(this, reason);
         if (reason.shouldDestroy()) {
            this.другойМир.отпустить(this);
         }
      }

      super.remove(reason);
      Panel.forget(this.getId());
   }

   public void readCustomDataFromNbt(NbtCompound tag) {
      super.readCustomDataFromNbt(tag);
      this.найдиЕды = tag.containsUuid("НайдиЕды") ? tag.getUuid("НайдиЕды") : null;
      this.найдиЕдыС = tag.getLong("НайдиЕдыС");
      this.найдиЕдыЗаМной = tag.getBoolean("НайдиЕдыЗаМной");
      Цветок.убратьИзРуки(this);
      ДержитРыбу.убратьИзРуки(this);
      Получил.убратьИзРуки(this);
      this.цветы.load(tag);
      this.рыба.load(tag);
      this.meters.load(tag);
      this.усталость.load(tag);
      this.обморокСохранён = tag.getBoolean("Обморок");
      this.погиб = tag.getBoolean("Погиб");
      int проводы = tag.getInt("Проводы");
      this.проводить = проводы >= 0 && проводы < BoryaEntity.Проводить.values().length ? BoryaEntity.Проводить.values()[проводы] : BoryaEntity.Проводить.НЕТ;
      this.отказалиПроводить = tag.getBoolean("ПроводыОтказ");
      this.бросили = tag.getBoolean("ПроводыБросили");
      this.замуровал = tag.contains("Замуровал") ? BlockPos.fromLong(tag.getLong("Замуровал")) : null;
      this.замуровалКто = tag.containsUuid("ЗамуровалКто") ? tag.getUuid("ЗамуровалКто") : null;
      this.снаряжение.прочитать(tag);
      this.запасБлоков.прочитать(tag);
      this.запасДерева.прочитать(tag, this.getWorld().getTime());
      this.запасЖелеза.прочитать(tag);
      this.роща.прочитать(tag, this.getWorld().getTime());
      this.заМнойМесто = tag.contains("ЗаМнойМесто") ? BlockPos.fromLong(tag.getLong("ЗаМнойМесто")) : null;
      this.заМнойС = tag.getLong("ЗаМнойС");
      this.разбудилиВ = tag.contains("РазбудилиВ") ? Math.min(tag.getLong("РазбудилиВ"), this.getWorld().getTime()) : -1L;
      this.разбудилиДоУтра = tag.getBoolean("РазбудилиДоУтра");
      this.разбудилиБезСил = tag.getBoolean("РазбудилиБезСил");
      this.обиделсяДо = tag.contains("ОбиделсяДо") ? Math.min(tag.getLong("ОбиделсяДо"), this.getWorld().getTime() + 1200L) : -1L;
      this.обидаЗаСтенуДо = tag.getBoolean("ОбидаЗаСтену") ? this.обиделсяДо : -1L;
      this.ударовВоСне = tag.getInt("УдаровВоСне");
      this.ударыВоСнеС = tag.contains("УдарыВоСнеС") ? Math.min(tag.getLong("УдарыВоСнеС"), this.getWorld().getTime()) : -1L;
      List<BlockPos> нора = new ArrayList();

      for(long где : tag.getLongArray("НораОткрыть")) {
         нора.add(BlockPos.fromLong(где));
      }

      this.нораОткрыть = List.copyOf(нора);
      this.нораСтоя = tag.getBoolean("НораСтоя") && !нора.isEmpty();
      List<BlockPos> вход = new ArrayList();

      for(long где : tag.getLongArray("НораВход")) {
         вход.add(BlockPos.fromLong(где));
      }

      this.нораВход = нора.isEmpty() ? List.of() : List.copyOf(вход);
      this.notes.load(tag);
      this.diary.load(tag);
      this.дом.load(tag);
      this.кровать.load(tag);
      this.событияДома.load(tag, this.getWorld().getTime());
      this.met.load(tag);
      this.said.load(tag, this.getWorld().getTime());
      this.дрова = tag.contains("Дрова") ? Request.load(tag.getCompound("Дрова")) : null;
      this.инвентарь.load(tag.getCompound("Инвентарь"));
      this.уДома = tag.getBoolean("УДома");
      this.домойПоКнопке = tag.getBoolean("ДомойПоКнопке");
      this.домойРазошлись = tag.getBoolean("ДомойРазошлись");
      this.поздороваться = tag.getBoolean("Поздороваться");
      this.былРядом = tag.getBoolean("БылРядом");
      this.заМнойДалеко = tag.getBoolean("ЗаМнойДалеко");
      this.пешкомПослеСмерти = tag.getBoolean("ПешкомПослеСмерти");
      this.твоихСмертей = tag.contains("ТвоихСмертей") ? tag.getInt("ТвоихСмертей") : -1;
      this.шахта.load(tag);
      this.свояШахта.load(tag, this.getWorld().getTime());
      this.разлука.load(tag);
      this.долгийБег.load(tag);
      this.подЗемлёй.load(tag);
      this.кирка.load(tag);
      this.постройки.load(tag);
      this.другойМир.load(tag);
      this.изЗаписи = true;
      this.голод.load(tag, this.getWorld().getTime());
      this.постройка.load(tag);
      this.дуетсяНа = tag.containsUuid("ДуетсяНа") ? tag.getUuid("ДуетсяНа") : null;
      this.дуетсяДо = tag.contains("ДуетсяДо") ? Math.min(tag.getLong("ДуетсяДо"), this.getWorld().getTime() + 1200L) : -1L;
      this.дроваОтказ = tag.getString("ДроваОтказ");
      if (tag.contains("Выключатели")) {
         NbtCompound mine = tag.getCompound("Выключатели");

         for(String name : this.switches.keySet()) {
            if (mine.contains(name)) {
               this.switches.put(name, mine.getBoolean(name));
            }
         }
      }

   }

   public void writeCustomDataToNbt(NbtCompound tag) {
      super.writeCustomDataToNbt(tag);
      this.цветы.save(tag);
      this.рыба.save(tag);
      this.meters.save(tag);
      this.усталость.save(tag);
      tag.putBoolean("Обморок", this.вОбмороке() || this.обморокСохранён);
      tag.putBoolean("Погиб", this.погиб);
      if (this.найдиЕды != null) {
         tag.putUuid("НайдиЕды", this.найдиЕды);
         tag.putLong("НайдиЕдыС", this.найдиЕдыС);
         tag.putBoolean("НайдиЕдыЗаМной", this.найдиЕдыЗаМной);
      }

      tag.putInt("Проводы", this.проводить.ordinal());
      tag.putBoolean("ПроводыОтказ", this.отказалиПроводить);
      tag.putBoolean("ПроводыБросили", this.бросили);
      if (this.замуровал != null) {
         tag.putLong("Замуровал", this.замуровал.asLong());
      }

      if (this.замуровалКто != null) {
         tag.putUuid("ЗамуровалКто", this.замуровалКто);
      }

      this.снаряжение.сохранить(tag);
      this.запасБлоков.сохранить(tag);
      this.запасДерева.сохранить(tag);
      this.запасЖелеза.сохранить(tag);
      this.роща.сохранить(tag);
      if (this.заМнойМесто != null) {
         tag.putLong("ЗаМнойМесто", this.заМнойМесто.asLong());
      }

      tag.putLong("ЗаМнойС", this.заМнойС);
      tag.putLong("РазбудилиВ", this.разбудилиВ);
      tag.putBoolean("РазбудилиДоУтра", this.разбудилиДоУтра);
      tag.putBoolean("РазбудилиБезСил", this.разбудилиБезСил);
      tag.putLong("ОбиделсяДо", this.обиделсяДо);
      tag.putBoolean("ОбидаЗаСтену", this.обиделсяДо == this.обидаЗаСтенуДо);
      tag.putInt("УдаровВоСне", this.ударовВоСне);
      tag.putLong("УдарыВоСнеС", this.ударыВоСнеС);
      tag.putLongArray("НораОткрыть", this.нораОткрыть.stream().mapToLong(BlockPos::asLong).toArray());
      tag.putBoolean("НораСтоя", this.нораСтоя);
      tag.putLongArray("НораВход", this.нораВход.stream().mapToLong(BlockPos::asLong).toArray());
      this.notes.save(tag);
      this.diary.save(tag);
      this.дом.save(tag);
      this.кровать.save(tag);
      this.событияДома.save(tag);
      this.met.save(tag);
      this.said.save(tag);
      if (this.дрова != null) {
         tag.put("Дрова", this.дрова.save());
      }

      tag.put("Инвентарь", this.инвентарь.save());
      tag.putBoolean("УДома", this.уДома);
      tag.putBoolean("ДомойПоКнопке", this.домойПоКнопке);
      tag.putBoolean("ДомойРазошлись", this.домойРазошлись);
      tag.putBoolean("Поздороваться", this.поздороваться);
      tag.putBoolean("БылРядом", this.былРядом);
      tag.putBoolean("ЗаМнойДалеко", this.заМнойДалеко);
      tag.putBoolean("ПешкомПослеСмерти", this.пешкомПослеСмерти);
      tag.putInt("ТвоихСмертей", this.твоихСмертей);
      this.шахта.save(tag);
      this.свояШахта.save(tag);
      this.разлука.save(tag);
      this.долгийБег.save(tag);
      this.подЗемлёй.save(tag);
      this.кирка.save(tag);
      this.постройки.save(tag);
      this.другойМир.save(tag);
      this.голод.save(tag);
      this.постройка.save(tag);
      if (this.дуетсяНа != null) {
         tag.putUuid("ДуетсяНа", this.дуетсяНа);
         tag.putLong("ДуетсяДо", this.дуетсяДо);
      }

      tag.putString("ДроваОтказ", this.дроваОтказ);
      NbtCompound mine = new NbtCompound();

      for(Map.Entry<String, Boolean> one : this.switches.entrySet()) {
         mine.putBoolean((String)one.getKey(), (Boolean)one.getValue());
      }

      tag.put("Выключатели", mine);
   }

   static {
      FACE = DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.NBT_COMPOUND);
      SAYS = DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.NBT_COMPOUND);
      VEIN = DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.INTEGER);
      VEIN_HOLD = DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.FLOAT);
      LIE = DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.INTEGER);
      SHOWS = DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
      LOOKS = DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
      TIGHT = DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
      HUNT = DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.FLOAT);
      ЩИТ_МЕДЛЕННО = McFriend.id("shield_slow");
      СДАЧИ_ВИД = RegistryKey.of(RegistryKeys.field_42534, McFriend.id("borya_hit"));
      Diary.класс("сказал игроку", Diary.Класс.ТЫ_И_ОН);
      Diary.класс("сказал зверю игрока", Diary.Класс.ТЫ_И_ОН);
      Diary.класс("сказал зверю", Diary.Класс.ВПЕЧАТЛЕНИЯ);
      Diary.класс("сказал про небо", Diary.Класс.ВПЕЧАТЛЕНИЯ);
      Diary.класс("бросил разговор", Diary.Класс.ОПАСНОСТЬ);
      Diary.класс("сказал про грохот", Diary.Класс.ОПАСНОСТЬ);
      Diary.класс("вздрогнул", Diary.Класс.ОПАСНОСТЬ);
      Diary.класс("игрок поджёг динамит", Diary.Класс.ТЫ_И_ОН);
      Diary.класс("без сознания", Diary.Класс.ОПАСНОСТЬ);
      УДАР_НЕ_СБИВАЕТ_ДОМОЙ = true;
   }

   public static enum Проводить {
      НЕТ,
      ПРОСИТ,
      ПРОВОЖАЮТ;

      // $FF: synthetic method
      private static Проводить[] $values() {
         return new Проводить[]{НЕТ, ПРОСИТ, ПРОВОЖАЮТ};
      }
   }

   public static record Хочет(Predicate<ItemEntity> что, long до) {
   }

   public static record Подобрал(ItemStack что, PlayerEntity от, long когда, long брошено) {
   }
}
