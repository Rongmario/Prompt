package zone.rong.prompt.selfcheck.gametest;

import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.stream.Stream;
import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Runs Create's game tests in a fresh flat world and quits. {@code ./gradlew runClient -Pgametest=<dir>},
 * with {@code dir} being {@code data/create/structure/gametest} of a Create checkout, whose structures are
 * not Prompt's to ship. {@code -PgametestOnly=<part of a name>} narrows the run
 * and saves a screenshot of each test.
 *
 * <p>Tests run nine at a time, side by side, with the player hovering over the middle of them.
 */
@SideOnly(Side.CLIENT)
public final class GameTestSelfCheck {

    public static final String PROPERTY = "prompt.gametest";

    private static final Logger LOGGER = LogManager.getLogger("PromptGameTest");

    private static final String WORLD = "prompt-gametest";

    private static final int BATCH = 9;

    private static final int COLUMNS = 3;

    private static final int SPACING = 32;

    /** Far enough that the batch before has unloaded. */
    private static final int BATCH_SPACING = 320;

    private static final int Y = 20;

    private static final int LOAD_TICKS = 80;

    private static int menuTicks;

    private static boolean started;

    private static boolean registered;

    private static volatile boolean finished;

    /** The picture the client is to take next. */
    private static volatile @Nullable String shot;

    /** Finished tests to take a picture of, which a run narrowed to some of them does. */
    private final Queue<Running> unseen = new ArrayDeque<>();

    private final boolean pictures = !System.getProperty(PROPERTY + ".only", "").isEmpty();

    private int posing;

    private final Queue<GameTest> waiting = new ArrayDeque<>();

    private final List<Running> running = new ArrayList<>();

    private final List<GameTest> batch = new ArrayList<>();

    private final File structures = new File(System.getProperty(PROPERTY));

    private int batches;

    private int ticks;

    private int total;

    private int failed;

    private record Running(GameTest test, GameTestHelper helper, ModernStructure structure) {}

    private GameTestSelfCheck() {
        String only = System.getProperty(PROPERTY + ".only", "");
        Stream.of(ContraptionTests.tests(), FluidTests.tests(), ItemTests.tests(), MiscTests.tests(),
            ProcessingTests.tests())
            .flatMap(List::stream)
            .filter(test -> test.structure().contains(only))
            .forEach(this.waiting::add);
        this.total = this.waiting.size();
    }

    public static boolean enabled() {
        return System.getProperty(PROPERTY) != null;
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        mc.gameSettings.pauseOnLostFocus = false;
        if (!started) {
            if (mc.currentScreen instanceof GuiMainMenu && ++menuTicks >= 20) {
                started = true;
                mc.getSaveLoader().deleteWorldDirectory(WORLD);
                mc.launchIntegratedServer(WORLD, WORLD,
                    new WorldSettings(0L, GameType.CREATIVE, false, false, WorldType.FLAT).enableCommands());
            }
        } else if (!registered && mc.player != null && mc.getIntegratedServer() != null) {
            registered = true;
            MinecraftForge.EVENT_BUS.register(new GameTestSelfCheck());
        } else if (shot != null) {
            ScreenShotHelper.saveScreenshot(mc.gameDir, shot, mc.displayWidth, mc.displayHeight,
                mc.getFramebuffer());
            shot = null;
        } else if (finished) {
            finished = false;
            mc.shutdown();
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        MinecraftServer server = Minecraft.getMinecraft().getIntegratedServer();
        if (event.phase != TickEvent.Phase.END || server == null
            || server.getPlayerList().getPlayers().isEmpty()) {
            return;
        }
        WorldServer world = server.getWorld(0);
        if (!this.running.isEmpty()) {
            this.tick();
            return;
        }
        if (!this.unseen.isEmpty()) {
            this.photograph(server.getPlayerList().getPlayers().get(0));
            return;
        }
        if (this.batch.isEmpty()) {
            if (this.waiting.isEmpty()) {
                this.report();
                return;
            }
            while (this.batch.size() < BATCH && !this.waiting.isEmpty()) {
                this.batch.add(this.waiting.poll());
            }
            this.prepare(server, world);
        }
        if (++this.ticks >= LOAD_TICKS) {
            this.start(world);
        }
    }

    private void prepare(MinecraftServer server, WorldServer world) {
        this.ticks = 0;
        world.getGameRules().setOrCreateGameRule("doMobSpawning", "false");
        world.getGameRules().setOrCreateGameRule("doDaylightCycle", "false");
        // At night, so an undead rider only burns if a test sets it alight.
        world.setWorldTime(18000L);
        server.setDifficultyForAllWorlds(EnumDifficulty.NORMAL);
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
            player.addPotionEffect(new PotionEffect(MobEffects.NIGHT_VISION, 1_000_000, 0, false, false));
            player.capabilities.isFlying = true;
            player.sendPlayerAbilities();
            player.setPositionAndUpdate(this.batches * BATCH_SPACING + SPACING + 8, Y + 30, SPACING + 8);
        }
    }

    private void start(WorldServer world) {
        for (int i = 0; i < this.batch.size(); i++) {
            GameTest test = this.batch.get(i);
            BlockPos origin = new BlockPos(this.batches * BATCH_SPACING + i % COLUMNS * SPACING, Y,
                i / COLUMNS * SPACING);
            try {
                ModernStructure structure = ModernStructure.load(
                    new File(this.structures, test.structure() + ".nbt"));
                structure.place(world, origin);
                this.running.add(new Running(test, new GameTestHelper(world, origin), structure));
            } catch (IOException | RuntimeException e) {
                LOGGER.error("could not set up {}", test.structure(), e);
                this.fail(test, "setup threw " + e, null);
            }
        }
        this.batch.clear();
        this.batches++;
        this.ticks = 0;
    }

    private void tick() {
        // The bodies run a tick after placing, once the block entities have loaded.
        boolean first = this.ticks++ == 0;
        this.running.removeIf(running -> {
            GameTest test = running.test();
            try {
                if (first) {
                    test.body().accept(running.helper());
                    return false;
                }
                // Create's limits are too tight for some of these tests here, so each gets twice as long.
                String result = running.helper().tick(test.timeout() * 2);
                if (result == null) {
                    return false;
                }
                if (result.isEmpty()) {
                    LOGGER.info("PASS {}", test.structure());
                } else {
                    this.fail(test, result, running.structure());
                }
            } catch (GameTestHelper.Failure failure) {
                this.fail(test, "at the start, " + failure.getMessage(), running.structure());
            } catch (RuntimeException e) {
                LOGGER.error("{} broke", test.structure(), e);
                this.fail(test, "threw " + e, running.structure());
            }
            if (this.pictures) {
                this.unseen.add(running);
            }
            return true;
        });
    }

    /** Looks down at a finished test and, once the client has caught up, has it take the picture. */
    private void photograph(EntityPlayerMP player) {
        Running running = this.unseen.element();
        if (this.posing++ == 0) {
            Minecraft.getMinecraft().gameSettings.hideGUI = true;
            Minecraft.getMinecraft().gameSettings.clouds = 0;
            BlockPos size = running.structure().schematic.size();
            BlockPos corner = running.helper().absolute(new BlockPos(0, 1, 0));
            double reach = Math.max(size.getX(), size.getZ()) * 0.6D + 2.0D;
            double x = corner.getX() + size.getX() / 2.0D;
            double z = corner.getZ() + size.getZ() / 2.0D;
            double eye = corner.getY() + size.getY() + reach * 0.6D;
            double drop = eye - (corner.getY() + size.getY() / 3.0D);
            float pitch = (float) Math.toDegrees(Math.atan2(drop, reach * Math.sqrt(2.0D)));
            player.connection.setPlayerLocation(x - reach, eye - player.getEyeHeight(), z - reach,
                -45.0F, pitch);
        } else if (this.posing == 40) {
            shot = "gametest-" + running.test().structure().replace('/', '-') + ".png";
        } else if (this.posing == 50) {
            this.unseen.remove();
            this.posing = 0;
        }
    }

    private void fail(GameTest test, String why, ModernStructure structure) {
        this.failed++;
        LOGGER.error("FAIL {}: {}{}", test.structure(), why,
            structure == null || structure.missing.isEmpty() ? "" : " [missing here: " + structure.missing + "]");
    }

    private void report() {
        if (this.failed == 0) {
            LOGGER.info("game test self-check passed, {} tests", this.total);
        } else {
            LOGGER.error("game test self-check FAILED: {} of {} tests", this.failed, this.total);
        }
        MinecraftForge.EVENT_BUS.unregister(this);
        finished = true;
    }
}
