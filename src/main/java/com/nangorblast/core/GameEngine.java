package com.nangorblast.core;

import com.nangorblast.block.Block;
import com.nangorblast.entity.Entity;
import com.nangorblast.entity.bomb.Bomb;
import com.nangorblast.entity.bomb.BombManager;
import com.nangorblast.entity.bomb.BombType;
import com.nangorblast.entity.bomb.Explosion;
import com.nangorblast.entity.enemy.AttackPattern;
import com.nangorblast.entity.enemy.Bite;
import com.nangorblast.entity.enemy.BossEnemy;
import com.nangorblast.entity.enemy.ChaseEnemy;
import com.nangorblast.entity.enemy.Draco;
import com.nangorblast.entity.enemy.Enemy;
import com.nangorblast.entity.enemy.FireBreath;
import com.nangorblast.entity.enemy.PatrolEnemy;
import com.nangorblast.entity.enemy.Swoop;
import com.nangorblast.entity.enemy.WingGust;
import com.nangorblast.entity.player.Player;
import com.nangorblast.event.EventBus;
import com.nangorblast.event.GameEvent;
import com.nangorblast.exception.InvalidMapException;
import com.nangorblast.exception.InvalidMenuInputException;
import com.nangorblast.input.Command;
import com.nangorblast.input.InputHandler;
import com.nangorblast.powerup.PowerUp;
import com.nangorblast.render.GameStateSnapshot;
import com.nangorblast.render.HowToPlayView;
import com.nangorblast.render.MainMenuView;
import com.nangorblast.render.Renderer;
import com.nangorblast.score.ScoreManager;
import com.nangorblast.world.Direction;
import com.nangorblast.world.Grid;
import com.nangorblast.world.Map;
import com.nangorblast.world.MapLoader;
import com.nangorblast.world.Position;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.LockSupport;
import java.util.concurrent.locks.ReentrantLock;

/**
 * GameEngine: pusat koordinasi state permainan, entitas, konkurensi, skor, input, dan rendering.
 *
 * PIC: Kyan Saktya Diraya (18224105)
 * Pattern: State Pattern (GameState), Command Pattern (Command), Observer Pattern (EventBus)
 * Fitur: F00, F08, F09
 */
public class GameEngine {

    private static final Logger log = LoggerFactory.getLogger(GameEngine.class);

    public static final String DEFAULT_MAP_PATH = "config/map_a.txt";
    private static final String FALLBACK_MAP_PATH = "config/map_green_garden.txt";
    private static final double NORMAL_ENEMY_SPEED = 2.0;

    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";
    private static final String BRIGHT_GREEN = "\u001B[92m";
    private static final String BRIGHT_RED = "\u001B[91m";
    private static final String BRIGHT_YELLOW = "\u001B[93m";
    private static final String BRIGHT_CYAN = "\u001B[96m";
    private static final String CLEAR_SCREEN = "\u001B[2J\u001B[H";

    // Satu lock dunia permainan untuk mencegah race condition & menjamin bebas deadlock
    private final ReentrantLock worldLock = new ReentrantLock();

    // EventBus generik (Observer Pattern)
    private final EventBus<GameEvent> eventBus = new EventBus<>();

    // ─── Atribut Wajib Sistem Permainan Sesuai Tabel F00.1 ───────────────────
    private Map currentMap;
    private Player player;
    private final List<Enemy> enemies = new ArrayList<>();
    private Collection<Bomb> bombs = List.of();
    private Collection<Explosion> explosions = List.of();
    private final List<Block> blocks = new ArrayList<>();
    private final List<PowerUp> powerUps = new ArrayList<>();
    private int score = 0;
    private int timer = GameTimer.TOTAL_SECONDS;
    private volatile GameState gameState = GameState.MENU;

    // Pengelola domain
    private final BombManager bombManager = new BombManager();
    private final ScoreManager scoreManager = new ScoreManager();
    private final GameTimer gameTimer;

    // Cooldown pergerakan Player sesuai atribut speed (F01.2.1.3 & F01.2.3)
    private double playerMoveCooldown = 0.0;

    // Pelacak musuh yang sudah dihitung skornya
    private final Set<Enemy> scoredEnemies = Collections.newSetFromMap(new IdentityHashMap<>());
    private int lastRecordedLives = Player.INITIAL_LIVES;

    // I/O, View, dan Thread pekerja
    private final String mapFilePath;
    private final Terminal terminal;
    private final InputHandler inputHandler;
    private final Renderer renderer;
    private final MainMenuView mainMenuView = new MainMenuView();
    private final HowToPlayView howToPlayView = new HowToPlayView();

    private GameLoop gameLoop;
    private EnemyLoop enemyLoop;
    private Thread inputThread;
    private Thread loopThread;
    private Thread enemyThread;
    private Thread timerThread;

    private final AtomicBoolean renderDirty = new AtomicBoolean(true);
    private volatile boolean restartRequested = false;

    public GameEngine() {
        this(resolveDefaultMapPath(), true);
    }

    public GameEngine(String mapFilePath, boolean interactiveTerminal) {
        this.mapFilePath = (mapFilePath == null || mapFilePath.isBlank())
                ? resolveDefaultMapPath()
                : mapFilePath;
        this.terminal = interactiveTerminal ? buildSharedTerminal() : null;
        this.inputHandler = new InputHandler(this.terminal);
        this.renderer = interactiveTerminal ? new Renderer(this.terminal) : null;
        this.gameTimer = new GameTimer(this::onTimeUp);

        this.eventBus.subscribe(this.scoreManager::onGameEvent);
        log.info("GameEngine berhasil dibuat (mapPath={})", this.mapFilePath);
    }

    private static String resolveDefaultMapPath() {
        if (Files.exists(Path.of(DEFAULT_MAP_PATH))) {
            return DEFAULT_MAP_PATH;
        }
        return FALLBACK_MAP_PATH;
    }

    private static Terminal buildSharedTerminal() {
        try {
            return TerminalBuilder.builder()
                    .system(true)
                    .dumb(true)
                    .build();
        } catch (IOException e) {
            log.error("Gagal membuat terminal bersama: {}", e.getMessage());
            return null;
        }
    }

    // ─── Alur Aplikasi Interaktif (F09.1 Menu -> Playing -> End) ─────────────

    public void start() {
        runApplication();
    }

    public void runApplication() {
        log.info("Aplikasi Nangor Blast dijalankan");
        startInputThreadIfNeeded();

        try {
            boolean appRunning = true;
            boolean needMenuRedraw = true;

            while (appRunning) {
                if (needMenuRedraw) {
                    writeConsole(CLEAR_SCREEN);
                    mainMenuView.display();
                    needMenuRedraw = false;
                }

                Command cmd = inputHandler.poll();
                if (cmd == Command.NONE) {
                    LockSupport.parkNanos(30_000_000L);
                    continue;
                }

                try {
                    int chosenOption = resolveMenuAction(cmd);
                    if (chosenOption == 0) {
                        needMenuRedraw = true;
                        continue;
                    }

                    switch (chosenOption) {
                        case 1 -> {
                            runMatchWithRestarts();
                            needMenuRedraw = true;
                        }
                        case 2 -> {
                            showHowToPlayScreen();
                            needMenuRedraw = true;
                        }
                        case 3 -> {
                            log.info("Pemain memilih Exit dari menu utama");
                            writeConsole("\nTerima kasih telah bermain Nangor Blast!\n");
                            appRunning = false;
                        }
                        default -> throw new InvalidMenuInputException(
                                "Pilihan menu tidak dikenali. Gunakan tombol [1], [2], atau [3].");
                    }
                } catch (InvalidMenuInputException ex) {
                    log.warn("Input menu tidak valid: {}", ex.getMessage());
                    writeConsole("\n");
                    if (renderer != null) {
                        renderer.renderWarning(ex.getMessage());
                    } else {
                        writeConsole("[!] " + ex.getMessage() + "\n");
                    }
                    mainMenuView.display();
                }
            }
        } finally {
            shutdownApplication();
        }
    }

    /**
     * Memvalidasi perintah pada Menu Utama.
     * Mengembalikan 1..3 bila opsi dipilih, 0 bila navigasi kursor,
     * atau melempar {@link InvalidMenuInputException} bila input tidak sesuai (F09.1.2 poin 6).
     */
    public int resolveMenuAction(Command cmd) throws InvalidMenuInputException {
        return switch (cmd) {
            case SELECT_NORMAL_BOMB -> {
                mainMenuView.setSelectedOption(1);
                yield 1;
            }
            case SELECT_PUMPED_BOMB -> {
                mainMenuView.setSelectedOption(2);
                yield 2;
            }
            case SELECT_REMOTE_BOMB, QUIT, KEY_Q -> {
                mainMenuView.setSelectedOption(3);
                yield 3;
            }
            case MOVE_UP -> {
                int prev = mainMenuView.getSelectedOption();
                mainMenuView.setSelectedOption(prev <= 1 ? 3 : prev - 1);
                yield 0;
            }
            case MOVE_DOWN -> {
                int prev = mainMenuView.getSelectedOption();
                mainMenuView.setSelectedOption(prev >= 3 ? 1 : prev + 1);
                yield 0;
            }
            case CONFIRM -> mainMenuView.getSelectedOption();
            default -> throw new InvalidMenuInputException(
                    "Input tidak sesuai pilihan menu! Masukkan [1] Start Game, [2] How to Play, atau [3] Exit.");
        };
    }

    private void showHowToPlayScreen() {
        writeConsole(CLEAR_SCREEN);
        howToPlayView.display();
        writeConsole(BOLD + BRIGHT_YELLOW
                + "\nTekan [ENTER] atau [Q] untuk kembali ke Menu Utama..." + RESET + "\n");
        inputHandler.clearQueue();

        while (true) {
            Command cmd = inputHandler.poll();
            if (cmd == Command.CONFIRM || cmd == Command.QUIT || cmd == Command.KEY_Q
                    || cmd == Command.SELECT_NORMAL_BOMB || cmd == Command.PLACE_BOMB) {
                break;
            }
            LockSupport.parkNanos(30_000_000L);
        }
        inputHandler.clearQueue();
    }

    private void runMatchWithRestarts() {
        do {
            restartRequested = false;
            try {
                initializeGame();
            } catch (InvalidMapException e) {
                log.error("Validasi map gagal: {}", e.getMessage());
                if (renderer != null) {
                    renderer.renderWarning("Map tidak valid: " + e.getMessage());
                } else {
                    writeConsole("[!] Map tidak valid: " + e.getMessage() + "\n");
                }
                waitForReturnToMenu();
                transitionTo(GameState.MENU);
                return;
            }

            startMatchThreads();
            joinMatchThreads();
            stopMatchThreads();

            if (restartRequested) {
                log.info("Memulai ulang permainan (Restart F00.4)");
                continue;
            }

            if (gameState == GameState.WIN || gameState == GameState.LOSE) {
                renderEndScreen();
                waitForPostGameDecision();
            }
        } while (restartRequested);

        worldLock.lock();
        try {
            if (gameState != GameState.MENU) {
                transitionTo(GameState.MENU);
            }
        } finally {
            worldLock.unlock();
        }
    }

    private void waitForReturnToMenu() {
        writeConsole(BRIGHT_YELLOW + "Tekan [ENTER] atau [Q] untuk kembali ke Menu Utama..." + RESET + "\n");
        inputHandler.clearQueue();
        while (true) {
            Command cmd = inputHandler.poll();
            if (cmd != Command.NONE) {
                break;
            }
            LockSupport.parkNanos(30_000_000L);
        }
    }

    private void waitForPostGameDecision() {
        inputHandler.clearQueue();
        while (true) {
            Command cmd = inputHandler.poll();
            if (cmd == Command.RESTART || cmd == Command.KEY_R) {
                restartRequested = true;
                break;
            }
            if (cmd == Command.QUIT || cmd == Command.KEY_Q || cmd == Command.CONFIRM) {
                restartRequested = false;
                break;
            }
            LockSupport.parkNanos(30_000_000L);
        }
        inputHandler.clearQueue();
    }

    // ─── F00.2 Inisialisasi & F00.4 Restart ──────────────────────────────────

    public void initializeGame() throws InvalidMapException {
        initializeGame(this.mapFilePath);
    }

    public void initializeGame(String customMapPath) throws InvalidMapException {
        Map loadedMap = MapLoader.loadMap(customMapPath);

        worldLock.lock();
        try {
            this.currentMap = loadedMap;
            this.currentMap.addBlockDestroyedListener(pos ->
                    eventBus.publish(new GameEvent.BlockDestroyed(pos)));

            this.player = new Player(loadedMap.getPlayerSpawn());
            this.lastRecordedLives = this.player.getLives();
            this.playerMoveCooldown = 0.0;

            this.bombManager.clear();
            this.powerUps.clear();
            this.enemies.clear();
            this.scoredEnemies.clear();

            // Tempatkan tepat 5 Normal Enemy (F00.3.2 & F05.2) + 1 Boss Draco
            List<Position> spawns = loadedMap.getEnemySpawns();
            for (int i = 0; i < spawns.size(); i++) {
                Position spawnPos = spawns.get(i);
                if (i % 2 == 0) {
                    List<Position> patrolRoute = buildPatrolRoute(loadedMap, spawnPos);
                    this.enemies.add(new PatrolEnemy(spawnPos, 1, NORMAL_ENEMY_SPEED, patrolRoute));
                } else {
                    this.enemies.add(new ChaseEnemy(spawnPos, 1, NORMAL_ENEMY_SPEED));
                }
            }

            if (loadedMap.getBossSpawn() != null) {
                this.enemies.add(new Draco(loadedMap.getBossSpawn()));
            }

            this.scoreManager.reset();
            this.gameTimer.reset();
            syncF00AttributesInternal();

            this.inputHandler.clearQueue();
            this.renderDirty.set(true);

            transitionTo(GameState.PLAYING);
            log.info("Inisialisasi permainan selesai: {} normal enemy + boss siap, timer={}s",
                    spawns.size(), this.timer);
        } finally {
            worldLock.unlock();
        }
    }

    private List<Position> buildPatrolRoute(Map map, Position origin) {
        List<Position> route = new ArrayList<>();
        route.add(origin);

        List<Position> bestLeg = List.of();
        for (Direction dir : Direction.values()) {
            List<Position> leg = new ArrayList<>();
            Position cursor = origin;
            for (int step = 1; step <= 3; step++) {
                Position next = cursor.move(dir);
                if (map.isWalkable(next)) {
                    leg.add(next);
                    cursor = next;
                } else {
                    break;
                }
            }
            if (leg.size() > bestLeg.size()) {
                bestLeg = leg;
            }
        }

        route.addAll(bestLeg);
        for (int i = bestLeg.size() - 2; i >= 0; i--) {
            route.add(bestLeg.get(i));
        }
        return route;
    }

    public void restart() {
        log.info("Perintah Restart diterima");
        worldLock.lock();
        try {
            restartRequested = true;
            stopMatchLoopsInternal();
        } finally {
            worldLock.unlock();
        }
    }

    /**
     * Restart langsung secara sinkron (F00.4).
     */
    public void restartImmediate() throws InvalidMapException {
        stopMatchThreads();
        initializeGame(this.mapFilePath);
    }

    // ─── F09.3 Pembaruan Dunia Permainan per Tick ────────────────────────────

    public void updateWorldTick(double dt) {
        worldLock.lock();
        try {
            if (gameState != GameState.PLAYING || currentMap == null || player == null) {
                return;
            }

            if (dt > 0.0 && playerMoveCooldown > 0.0) {
                playerMoveCooldown = Math.max(0.0, playerMoveCooldown - dt);
            }

            int livesBefore = player.getLives();
            int bombsBefore = bombManager.getBombs().size();
            int explosionsBefore = bombManager.getExplosions().size();

            // 1. Update status invulnerability & respawn Player
            player.update(dt, currentMap, bombManager.getBombs(), enemies);

            // 2. Update seluruh Bomb aktif, Explosion, chain reaction, dan kehancuran Block
            bombManager.update(dt, currentMap, player, enemies);

            // 3. Ambil Power-Up baru yang jatuh dari DestructibleBlock yang hancur
            List<PowerUp> newlyDropped = currentMap.consumeDroppedPowerUps();
            if (!newlyDropped.isEmpty()) {
                powerUps.addAll(newlyDropped);
                renderDirty.set(true);
            }

            // 4. Cek pengambilan Power-Up oleh Player (F06.3)
            if (player.isActive() && player.getPosition() != null) {
                Iterator<PowerUp> puIt = powerUps.iterator();
                while (puIt.hasNext()) {
                    PowerUp pu = puIt.next();
                    if (!pu.isActive()) {
                        puIt.remove();
                        continue;
                    }
                    if (player.getPosition().equals(pu.getPosition())) {
                        pu.applyTo(player);
                        eventBus.publish(new GameEvent.PowerUpCollected(pu.getType().name()));
                        puIt.remove();
                        renderDirty.set(true);
                        log.info("Player mengambil PowerUp: {}", pu.getType());
                    }
                }
            }

            // 5. Cek damage kontak dengan musuh aktif
            if (player.isActive() && player.getPosition() != null) {
                for (Enemy enemy : enemies) {
                    if (enemy != null && enemy.isAlive() && player.getPosition().equals(enemy.getPosition())) {
                        player.takeDamage(1);
                    }
                }
            }

            // 6. Cek event perubahan nyawa Player
            if (player.getLives() < lastRecordedLives) {
                lastRecordedLives = player.getLives();
                eventBus.publish(new GameEvent.PlayerLostLife(lastRecordedLives));
                renderDirty.set(true);
            } else if (player.getLives() > lastRecordedLives) {
                lastRecordedLives = player.getLives();
                renderDirty.set(true);
            }

            // 7. Berikan skor untuk setiap musuh yang baru dikalahkan (F08)
            for (Enemy enemy : enemies) {
                if (enemy != null && !enemy.isAlive() && scoredEnemies.add(enemy)) {
                    if (enemy instanceof BossEnemy) {
                        eventBus.publish(new GameEvent.BossDefeated(ScoreManager.SCORE_BOSS));
                    } else {
                        eventBus.publish(new GameEvent.EnemyDefeated(ScoreManager.SCORE_NORMAL_ENEMY));
                    }
                    renderDirty.set(true);
                }
            }

            syncF00AttributesInternal();

            if (livesBefore != player.getLives()
                    || bombsBefore != bombManager.getBombs().size()
                    || explosionsBefore != bombManager.getExplosions().size()) {
                renderDirty.set(true);
            }

            // 8. Evaluasi kondisi berakhirnya permainan WIN / LOSE (F09.4)
            evaluateGameOverInternal();
        } finally {
            worldLock.unlock();
        }
    }

    private void syncF00AttributesInternal() {
        this.bombs = bombManager.getBombs();
        this.explosions = bombManager.getExplosions();
        this.score = scoreManager.getScore();
        this.timer = gameTimer.getSecondsRemaining();

        this.blocks.clear();
        if (currentMap != null && currentMap.getGrid() != null) {
            Grid<Block> grid = currentMap.getGrid();
            for (int r = 0; r < grid.getRows(); r++) {
                for (int c = 0; c < grid.getCols(); c++) {
                    Block b = grid.get(new Position(r, c));
                    if (b != null && b.isActive()) {
                        this.blocks.add(b);
                    }
                }
            }
        }
    }

    private void evaluateGameOverInternal() {
        if (gameState != GameState.PLAYING) {
            return;
        }

        if (player.isDead() || gameTimer.getSecondsRemaining() <= 0) {
            onPlayerDeadInternal();
            return;
        }

        if (areAllEnemiesDefeatedInternal()
                && player.isActive()
                && currentMap.getExitPosition() != null
                && currentMap.getExitPosition().equals(player.getPosition())) {
            onAllEnemiesDefeatedInternal(player.getLives());
        }
    }

    private boolean areAllEnemiesDefeatedInternal() {
        for (Enemy enemy : enemies) {
            if (enemy != null && enemy.isAlive()) {
                return false;
            }
        }
        return true;
    }

    // ─── F09.5 Pause & Resume ────────────────────────────────────────────────

    public void pause() {
        boolean transitioned = false;
        GameStateSnapshot pausedSnapshot = null;

        worldLock.lock();
        try {
            if (gameState == GameState.PLAYING) {
                transitionTo(GameState.PAUSED);
                gameTimer.pause();
                if (gameLoop != null) {
                    gameLoop.pause();
                }
                if (enemyLoop != null) {
                    enemyLoop.pause();
                }
                pausedSnapshot = captureSnapshotInternal();
                transitioned = true;
            }
        } finally {
            worldLock.unlock();
        }

        if (transitioned) {
            if (renderer != null && pausedSnapshot != null) {
                renderer.renderGame(pausedSnapshot);
            }
            writeConsole(BOLD + BRIGHT_YELLOW
                    + "\n=== [PAUSED] Permainan Dijeda ===\n"
                    + "Tekan [P] Lanjutkan | [R] Restart | [Q / ESC] Kembali ke Menu Utama\n"
                    + RESET);
        }
    }

    public void resume() {
        worldLock.lock();
        try {
            if (gameState == GameState.PAUSED) {
                transitionTo(GameState.PLAYING);
                gameTimer.resume();
                if (enemyLoop != null) {
                    enemyLoop.resume();
                }
                if (gameLoop != null) {
                    gameLoop.resume();
                }
                renderDirty.set(true);
            }
        } finally {
            worldLock.unlock();
        }
    }

    // ─── F09.4 Handler Kondisi WIN & LOSE ────────────────────────────────────

    public void onAllEnemiesDefeated(int livesRemaining) {
        worldLock.lock();
        try {
            onAllEnemiesDefeatedInternal(livesRemaining);
        } finally {
            worldLock.unlock();
        }
    }

    private void onAllEnemiesDefeatedInternal(int livesRemaining) {
        scoreManager.applyWinBonus(livesRemaining, gameTimer.getSecondsRemaining());
        this.score = scoreManager.getScore();
        transitionTo(GameState.WIN);
        stopMatchLoopsInternal();
        log.info("WIN! Skor akhir={}", this.score);
    }

    public void onPlayerDead() {
        worldLock.lock();
        try {
            onPlayerDeadInternal();
        } finally {
            worldLock.unlock();
        }
    }

    private void onPlayerDeadInternal() {
        this.score = scoreManager.getScore();
        transitionTo(GameState.LOSE);
        stopMatchLoopsInternal();
        log.info("LOSE! Skor akhir={}", this.score);
    }

    private void onTimeUp() {
        worldLock.lock();
        try {
            if (gameState == GameState.PLAYING || gameState == GameState.PAUSED) {
                log.info("Waktu habis -> Game Over (LOSE)");
                onPlayerDeadInternal();
            }
        } finally {
            worldLock.unlock();
        }
    }

    // ─── Pemrosesan Command Pemain (Command Pattern) ─────────────────────────

    public void processCommand(Command cmd) {
        if (cmd == null || cmd == Command.NONE) {
            return;
        }

        if (cmd == Command.PAUSE) {
            if (gameState == GameState.PLAYING) {
                pause();
            } else if (gameState == GameState.PAUSED) {
                resume();
            }
            return;
        }
        if (cmd == Command.RESUME) {
            if (gameState == GameState.PAUSED) {
                resume();
            }
            return;
        }
        // Saat PLAYING, tombol ESC menjeda permainan agar pemain bisa memilih Resume / Restart / Menu (F09.5)
        if (cmd == Command.QUIT && gameState == GameState.PLAYING) {
            pause();
            return;
        }

        worldLock.lock();
        try {
            // Saat PAUSED, dukung Restart [R] dan Kembali ke Menu Utama [Q / ESC] sesuai F09.5
            if (gameState == GameState.PAUSED) {
                if (cmd == Command.RESTART || cmd == Command.KEY_R) {
                    restart();
                } else if (cmd == Command.QUIT || cmd == Command.KEY_Q) {
                    transitionTo(GameState.MENU);
                    stopMatchLoopsInternal();
                }
                return;
            }

            if (cmd == Command.RESTART && gameState == GameState.PLAYING) {
                restart();
                return;
            }

            if (gameState != GameState.PLAYING || player == null || currentMap == null) {
                return;
            }

            boolean changed = switch (cmd) {
                case MOVE_UP -> tryMovePlayer(Direction.UP);
                case MOVE_DOWN -> tryMovePlayer(Direction.DOWN);
                case MOVE_LEFT -> tryMovePlayer(Direction.LEFT);
                case MOVE_RIGHT -> tryMovePlayer(Direction.RIGHT);
                case PLACE_BOMB -> player.placeBomb(bombManager) != null;
                case DETONATE_REMOTE, KEY_Q -> player.isRemoteUnlocked()
                        && bombManager.detonateRemoteBombs(player, currentMap, player, enemies);
                case SELECT_NORMAL_BOMB, KEY_R -> player.selectBombType(BombType.NORMAL);
                case SELECT_PUMPED_BOMB -> player.selectBombType(BombType.PUMPED);
                case SELECT_REMOTE_BOMB -> player.selectBombType(BombType.REMOTE);
                case KEY_E -> handleKeyEDuringPlay();
                default -> false;
            };

            if (changed) {
                renderDirty.set(true);
            }

            updateWorldTick(0.0);
        } finally {
            worldLock.unlock();
        }
    }

    /**
     * Menggerakkan Player sesuai kecepatan (F01.2.1.3 & F01.2.3).
     * Cooldown gerak = 1.0 / player.getSpeed() detik ketika game loop real-time berjalan.
     */
    private boolean tryMovePlayer(Direction dir) {
        boolean enforceCooldown = (gameLoop != null && gameLoop.isRunning());
        if (enforceCooldown && playerMoveCooldown > 0.0) {
            return false;
        }
        boolean moved = player.move(dir, currentMap, bombManager.getBombs(), enemies);
        if (moved && enforceCooldown) {
            playerMoveCooldown = 1.0 / Math.max(1.0, player.getSpeed());
        }
        return moved;
    }

    /**
     * Mendukung kedua konvensi tombol E di HUD & HowToPlayView:
     * - Jika ada Remote Bomb aktif milik Player, tombol E memicu detonasinya.
     * - Jika tidak, tombol E memilih Pumped Bomb (atau toggle dengan Remote Bomb bila sudah unlocked).
     */
    private boolean handleKeyEDuringPlay() {
        if (player.isRemoteUnlocked()) {
            boolean hasActiveRemote = bombManager.getBombs().stream()
                    .anyMatch(b -> b.isActive() && b.getType() == BombType.REMOTE && b.getOwner() == player);
            if (hasActiveRemote) {
                return bombManager.detonateRemoteBombs(player, currentMap, player, enemies);
            }
        }
        return player.selectBombType(BombType.PUMPED);
    }

    // ─── Snapshot & Rendering Helper ─────────────────────────────────────────

    public GameStateSnapshot captureSnapshot() {
        worldLock.lock();
        try {
            return captureSnapshotInternal();
        } finally {
            worldLock.unlock();
        }
    }

    private GameStateSnapshot captureSnapshotInternal() {
        if (currentMap == null || player == null) {
            return null;
        }

        List<Entity> allEntities = new ArrayList<>();
        allEntities.add(player);
        allEntities.addAll(bombManager.getBombs());
        allEntities.addAll(enemies);
        allEntities.addAll(powerUps);

        Set<Position> explosionTiles = bombManager.getAllExplosionTiles();
        Set<Position> warningTiles = computeBossWarningTilesInternal();

        return new GameStateSnapshot(
                currentMap,
                allEntities,
                explosionTiles,
                warningTiles,
                player.getLives(),
                scoreManager.getScore(),
                gameTimer.getSecondsRemaining(),
                player.getSelectedBombType(),
                player.isRemoteUnlocked()
        );
    }

    private Set<Position> computeBossWarningTilesInternal() {
        Set<Position> warnings = new HashSet<>();
        if (currentMap == null) {
            return warnings;
        }

        for (Enemy enemy : enemies) {
            if (enemy instanceof Draco draco && draco.isAlive() && draco.isWarning()) {
                Position origin = draco.getPosition();
                AttackPattern pattern = draco.getCurrentAttack();
                if (origin == null || pattern == null) {
                    continue;
                }

                if (pattern instanceof FireBreath) {
                    for (Direction dir : Direction.values()) {
                        Position cursor = origin;
                        for (int step = 1; step <= 2; step++) {
                            cursor = cursor.move(dir);
                            if (!currentMap.isWalkable(cursor)) {
                                break;
                            }
                            warnings.add(cursor);
                        }
                    }
                } else if (pattern instanceof Bite) {
                    addManhattanArea(warnings, origin, 1);
                } else if (pattern instanceof Swoop) {
                    addManhattanArea(warnings, origin, 3);
                } else if (pattern instanceof WingGust) {
                    for (int dr = -2; dr <= 2; dr++) {
                        for (int dc = -2; dc <= 2; dc++) {
                            if (dr == 0 && dc == 0) {
                                continue;
                            }
                            Position p = new Position(origin.row() + dr, origin.col() + dc);
                            if (currentMap.isWalkable(p)) {
                                warnings.add(p);
                            }
                        }
                    }
                }
            }
        }
        return warnings;
    }

    private void addManhattanArea(Set<Position> out, Position center, int radius) {
        for (int dr = -radius; dr <= radius; dr++) {
            for (int dc = -radius; dc <= radius; dc++) {
                int dist = Math.abs(dr) + Math.abs(dc);
                if (dist >= 1 && dist <= radius) {
                    Position p = new Position(center.row() + dr, center.col() + dc);
                    if (currentMap.isWalkable(p)) {
                        out.add(p);
                    }
                }
            }
        }
    }

    private void renderEndScreen() {
        GameStateSnapshot finalSnap = captureSnapshot();
        if (renderer != null && finalSnap != null) {
            renderer.renderGame(finalSnap);
        }

        String bannerColor = (gameState == GameState.WIN) ? BRIGHT_GREEN : BRIGHT_RED;
        String title = (gameState == GameState.WIN)
                ? "VICTORY! SELURUH ANOMALI BERHASIL DIKALAHKAN!"
                : "GAME OVER! INVESTIGASI GAGAL!";

        String summary = """
                
                %s%s==============================================================
                  %s
                ==============================================================%s
                  Skor Akhir   : %s%d%s
                  Sisa Nyawa   : %d
                  Sisa Waktu   : %d detik
                --------------------------------------------------------------
                  Tekan %s[R]%s untuk Main Lagi (Restart) atau %s[Q / ENTER]%s ke Menu Utama
                ==============================================================
                """.formatted(
                BOLD, bannerColor, title, RESET,
                BOLD + BRIGHT_YELLOW, scoreManager.getScore(), RESET,
                player != null ? player.getLives() : 0,
                gameTimer.getSecondsRemaining(),
                BOLD + BRIGHT_CYAN, RESET,
                BOLD + BRIGHT_CYAN, RESET
        );
        writeConsole(summary);
    }

    // ─── Manajemen Siklus Thread & Transisi State ────────────────────────────

    private void startInputThreadIfNeeded() {
        if (inputThread == null || !inputThread.isAlive()) {
            inputThread = new Thread(inputHandler, "input-thread");
            inputThread.setDaemon(true);
            inputThread.start();
        }
    }

    private void startMatchThreads() {
        gameLoop = new GameLoop(this);
        enemyLoop = new EnemyLoop(this);

        timerThread = new Thread(gameTimer, "timer-thread");
        enemyThread = new Thread(enemyLoop, "enemy-loop-thread");
        loopThread = new Thread(gameLoop, "game-loop-thread");

        timerThread.setDaemon(true);
        enemyThread.setDaemon(true);

        timerThread.start();
        enemyThread.start();
        loopThread.start();
    }

    private void joinMatchThreads() {
        if (loopThread != null) {
            try {
                loopThread.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void stopMatchLoopsInternal() {
        gameTimer.stop();
        if (enemyLoop != null) {
            enemyLoop.stop();
        }
        if (gameLoop != null) {
            gameLoop.stop();
        }
    }

    public void stopMatchThreads() {
        stopMatchLoopsInternal();
        if (timerThread != null && timerThread.isAlive()) {
            timerThread.interrupt();
        }
    }

    public void shutdownApplication() {
        stopMatchThreads();
        inputHandler.stop();
        if (terminal != null) {
            try {
                terminal.close();
            } catch (IOException e) {
                log.warn("Gagal menutup terminal: {}", e.getMessage());
            }
        }
        log.info("Cleanup GameEngine selesai");
    }

    private void transitionTo(GameState next) {
        if (gameState.canTransitionTo(next)) {
            log.info("Transisi GameState: {} -> {}", gameState, next);
            gameState = next;
        } else {
            log.warn("Transisi GameState ditolak: {} -> {}", gameState, next);
        }
    }

    private void writeConsole(String text) {
        if (terminal != null) {
            PrintWriter writer = terminal.writer();
            writer.print(text);
            writer.flush();
        } else {
            System.out.print(text);
            System.out.flush();
        }
    }

    public void markRenderDirty() {
        renderDirty.set(true);
    }

    public boolean consumeRenderDirty() {
        return renderDirty.getAndSet(false);
    }

    // ─── Getters (Sesuai Atribut F00.1 & Kebutuhan Integrasi) ────────────────

    public ReentrantLock getWorldLock() {
        return worldLock;
    }

    public EventBus<GameEvent> getEventBus() {
        return eventBus;
    }

    public GameState getState() {
        return gameState;
    }

    public GameState getGameState() {
        return gameState;
    }

    public Map getCurrentMap() {
        return currentMap;
    }

    public Player getPlayer() {
        return player;
    }

    public List<Enemy> getEnemies() {
        worldLock.lock();
        try {
            return List.copyOf(enemies);
        } finally {
            worldLock.unlock();
        }
    }

    List<Enemy> getEnemiesInternal() {
        return enemies;
    }

    public List<Bomb> getBombs() {
        worldLock.lock();
        try {
            return List.copyOf(bombs);
        } finally {
            worldLock.unlock();
        }
    }

    public List<Explosion> getExplosions() {
        worldLock.lock();
        try {
            return List.copyOf(explosions);
        } finally {
            worldLock.unlock();
        }
    }

    public List<Block> getBlocks() {
        worldLock.lock();
        try {
            return List.copyOf(blocks);
        } finally {
            worldLock.unlock();
        }
    }

    public List<PowerUp> getPowerUps() {
        worldLock.lock();
        try {
            return List.copyOf(powerUps);
        } finally {
            worldLock.unlock();
        }
    }

    public BombManager getBombManager() {
        return bombManager;
    }

    public ScoreManager getScoreManager() {
        return scoreManager;
    }

    public int getScore() {
        return scoreManager.getScore();
    }

    public GameTimer getTimer() {
        return gameTimer;
    }

    public int getTimeRemaining() {
        return gameTimer.getSecondsRemaining();
    }

    public InputHandler getInputHandler() {
        return inputHandler;
    }

    public Renderer getRenderer() {
        return renderer;
    }
}
