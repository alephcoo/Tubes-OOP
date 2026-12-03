package com.nangorblast.gui;

import com.nangorblast.core.GameEngine;
import com.nangorblast.core.GameState;
import com.nangorblast.exception.InvalidMapException;
import com.nangorblast.input.Command;
import com.nangorblast.render.GameStateSnapshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class GameWindow extends JFrame {

    private static final Logger log = LoggerFactory.getLogger(GameWindow.class);

    public static final String CARD_MENU = "MENU";
    public static final String CARD_HOW_TO_PLAY = "HOW_TO_PLAY";
    public static final String CARD_GAME = "GAME";

    private final GameEngine engine;
    private final SpriteAssets assets;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel rootPanel = new JPanel(cardLayout);

    private final MainMenuPanel mainMenuPanel;
    private final HowToPlayPanel howToPlayPanel;
    private final HudPanel hudPanel;
    private final BoardPanel boardPanel;
    private final JPanel gameFooterBar;
    private final JPanel stateActionBar;
    private final JButton resumeBtn;
    private final Timer gameRenderTimer;

    private String currentCard = CARD_MENU;
    private int animTick = 0;

    public GameWindow() {
        this(GameEngine.DEFAULT_MAP_PATH);
    }

    public GameWindow(String mapPath) {
        super("Nangor Blast — Map Type A: Green Garden");
        FontManager.init();
        this.engine = new GameEngine(mapPath, false);
        this.assets = SpriteAssets.getInstance();

        this.mainMenuPanel = new MainMenuPanel(
                assets,
                this::startGame,
                this::showHowToPlay,
                this::exitApplication
        );
        this.howToPlayPanel = new HowToPlayPanel(assets, this::showMainMenu);
        this.hudPanel = new HudPanel(assets);
        this.boardPanel = new BoardPanel(assets);

        this.resumeBtn = createMiniRetroButton("RESUME [P]", new Color(46, 128, 76), () -> {
            if (engine.getState() == GameState.PAUSED) {
                engine.getInputHandler().enqueueCommand(Command.RESUME);
            }
        });
        JButton restartBtn = createMiniRetroButton("RESTART [R]", new Color(178, 122, 34), this::handleRestartKey);
        JButton menuBtn = createMiniRetroButton("MENU UTAMA [Q]", new Color(138, 52, 52), this::showMainMenu);

        this.stateActionBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 5));
        this.stateActionBar.setBackground(new Color(18, 34, 26));
        this.stateActionBar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(255, 212, 74)));
        this.stateActionBar.add(resumeBtn);
        this.stateActionBar.add(restartBtn);
        this.stateActionBar.add(menuBtn);
        this.stateActionBar.setVisible(false);

        this.gameFooterBar = buildGameFooterBar();

        JPanel southStack = new JPanel(new BorderLayout());
        southStack.setBackground(new Color(14, 24, 19));
        southStack.add(stateActionBar, BorderLayout.NORTH);
        southStack.add(gameFooterBar, BorderLayout.SOUTH);

        JPanel gameContainer = new JPanel(new BorderLayout());
        gameContainer.setBackground(new Color(14, 24, 19));
        gameContainer.add(hudPanel, BorderLayout.NORTH);
        gameContainer.add(boardPanel, BorderLayout.CENTER);
        gameContainer.add(southStack, BorderLayout.SOUTH);

        rootPanel.add(mainMenuPanel, CARD_MENU);
        rootPanel.add(howToPlayPanel, CARD_HOW_TO_PLAY);
        rootPanel.add(gameContainer, CARD_GAME);

        setContentPane(rootPanel);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setResizable(false);

        setupGameplayKeyBindings(gameContainer);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exitApplication();
            }
        });

        // ~30 FPS Swing timer untuk sinkronisasi snapshot gameplay & overlay state
        this.gameRenderTimer = new Timer(33, e -> onGameplayUiTick());
        this.gameRenderTimer.start();

        pack();
        setLocationRelativeTo(null);
        showMainMenu();
    }

    public void showMainMenu() {
        engine.returnToMenu();
        stateActionBar.setVisible(false);
        currentCard = CARD_MENU;
        cardLayout.show(rootPanel, CARD_MENU);
        mainMenuPanel.requestFocusInWindow();
    }

    public void showHowToPlay() {
        currentCard = CARD_HOW_TO_PLAY;
        cardLayout.show(rootPanel, CARD_HOW_TO_PLAY);
        howToPlayPanel.requestFocusInWindow();
    }

    public void startGame() {
        try {
            boardPanel.resetTracking();
            engine.startMatchAsync();
            currentCard = CARD_GAME;
            stateActionBar.setVisible(false);
            cardLayout.show(rootPanel, CARD_GAME);

            GameStateSnapshot snap = engine.captureSnapshot();
            hudPanel.updateState(snap, animTick);
            boardPanel.updateFrame(snap, engine.getState(), engine.areAllEnemiesDefeated(), animTick);
            boardPanel.requestFocusInWindow();
        } catch (InvalidMapException ex) {
            log.error("Gagal memuat map pada mode GUI: {}", ex.getMessage());
            JOptionPane.showMessageDialog(
                    this,
                    "Map tidak valid:\n" + ex.getMessage(),
                    "Error Validasi Map",
                    JOptionPane.ERROR_MESSAGE
            );
            showMainMenu();
        }
    }

    public void exitApplication() {
        gameRenderTimer.stop();
        mainMenuPanel.stopAnimation();
        engine.shutdownApplication();
        dispose();
    }

    public GameEngine getEngine() {
        return engine;
    }

    public String getCurrentCard() {
        return currentCard;
    }

    private JPanel buildGameFooterBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(14, 26, 20));
        bar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(48, 86, 68)));
        bar.setPreferredSize(new Dimension(728, 36));

        JLabel footer = new JLabel(
                "[WASD/Arrow] Gerak  |  [SPACE/B] Bomb  |  [1/2/3] Pilih  |  [E/F] Detonate  |  [P] Pause  |  [R] Restart  |  [Q/ESC] Menu",
                SwingConstants.CENTER
        );
        footer.setForeground(new Color(180, 214, 192));
        footer.setFont(FontManager.getBodyFont(18f));
        bar.add(footer, BorderLayout.CENTER);
        return bar;
    }

    private JButton createMiniRetroButton(String text, Color bg, Runnable action) {
        JButton btn = new JButton(text);
        btn.setFont(FontManager.getUiFont(11f));
        btn.setForeground(Color.WHITE);
        btn.setBackground(bg);
        btn.setOpaque(true);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(255, 212, 74), 1),
                BorderFactory.createEmptyBorder(5, 12, 5, 12)
        ));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> action.run());
        return btn;
    }

    private void onGameplayUiTick() {
        if (!CARD_GAME.equals(currentCard)) {
            return;
        }
        animTick++;

        if (engine.consumeRestartRequested()) {
            startGame();
            return;
        }

        GameState state = engine.getState();
        if (state == GameState.MENU) {
            showMainMenu();
            return;
        }

        boolean showActions = (state == GameState.PAUSED || state == GameState.WIN || state == GameState.LOSE);
        if (stateActionBar.isVisible() != showActions || resumeBtn.isVisible() != (state == GameState.PAUSED)) {
            resumeBtn.setVisible(state == GameState.PAUSED);
            stateActionBar.setVisible(showActions);
            stateActionBar.revalidate();
        }

        GameStateSnapshot snapshot = engine.captureSnapshot();
        hudPanel.updateState(snapshot, animTick);
        boardPanel.updateFrame(snapshot, state, engine.areAllEnemiesDefeated(), animTick);
    }

    private void setupGameplayKeyBindings(JComponent target) {
        InputMap im = target.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = target.getActionMap();

        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_W, 0), "UP_W", () -> sendGameCommand(Command.MOVE_UP));
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_UP, 0), "UP_ARR", () -> sendGameCommand(Command.MOVE_UP));
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_S, 0), "DOWN_S", () -> sendGameCommand(Command.MOVE_DOWN));
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0), "DOWN_ARR", () -> sendGameCommand(Command.MOVE_DOWN));
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_A, 0), "LEFT_A", () -> sendGameCommand(Command.MOVE_LEFT));
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "LEFT_ARR", () -> sendGameCommand(Command.MOVE_LEFT));
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_D, 0), "RIGHT_D", () -> sendGameCommand(Command.MOVE_RIGHT));
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "RIGHT_ARR", () -> sendGameCommand(Command.MOVE_RIGHT));

        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "BOMB_SP", () -> sendGameCommand(Command.PLACE_BOMB));
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_B, 0), "BOMB_B", () -> sendGameCommand(Command.PLACE_BOMB));

        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_1, 0), "BOMB_1", () -> sendGameCommand(Command.SELECT_NORMAL_BOMB));
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_2, 0), "BOMB_2", () -> sendGameCommand(Command.SELECT_PUMPED_BOMB));
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_3, 0), "BOMB_3", () -> sendGameCommand(Command.SELECT_REMOTE_BOMB));

        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_E, 0), "DET_E", () -> sendGameCommand(Command.KEY_E));
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_F, 0), "DET_F", () -> sendGameCommand(Command.DETONATE_REMOTE));
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_P, 0), "PAUSE_P", () -> sendGameCommand(Command.PAUSE));
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_R, 0), "RESTART_R", this::handleRestartKey);
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_Q, 0), "QUIT_Q", this::handleQuitKey);
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "QUIT_ESC", this::handleQuitKey);
        bindKey(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "END_ENTER", this::handleEndConfirmKey);
    }

    private void sendGameCommand(Command cmd) {
        if (!CARD_GAME.equals(currentCard)) {
            return;
        }
        GameState state = engine.getState();
        if (state == GameState.PLAYING || state == GameState.PAUSED) {
            engine.getInputHandler().enqueueCommand(cmd);
        }
    }

    private void handleRestartKey() {
        if (!CARD_GAME.equals(currentCard)) {
            return;
        }
        GameState state = engine.getState();
        if (state == GameState.WIN || state == GameState.LOSE) {
            startGame();
        } else if (state == GameState.PLAYING || state == GameState.PAUSED) {
            engine.getInputHandler().enqueueCommand(Command.RESTART);
        }
    }

    private void handleQuitKey() {
        if (!CARD_GAME.equals(currentCard)) {
            return;
        }
        GameState state = engine.getState();
        if (state == GameState.WIN || state == GameState.LOSE) {
            showMainMenu();
        } else if (state == GameState.PLAYING || state == GameState.PAUSED) {
            engine.getInputHandler().enqueueCommand(Command.KEY_Q);
        }
    }

    private void handleEndConfirmKey() {
        if (!CARD_GAME.equals(currentCard)) {
            return;
        }
        GameState state = engine.getState();
        if (state == GameState.WIN || state == GameState.LOSE) {
            showMainMenu();
        }
    }

    private static void bindKey(InputMap im, ActionMap am, KeyStroke stroke, String name, Runnable action) {
        im.put(stroke, name);
        am.put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    public static void main(String[] args) {
        String mapPath = (args != null && args.length > 0 && !args[0].isBlank())
                ? args[0]
                : GameEngine.DEFAULT_MAP_PATH;
        SwingUtilities.invokeLater(() -> {
            GameWindow window = new GameWindow(mapPath);
            window.setVisible(true);
        });
    }
}
