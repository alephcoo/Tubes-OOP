package com.nangorblast.input;

import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.jline.utils.NonBlockingReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * InputHandler: membaca penekanan tombol keyboard secara real-time menggunakan JLine
 * dan mengubahnya menjadi objek {@link Command} di dalam antrean thread-safe.
 *
 * PIC: Kyan Saktya Diraya (18224105)
 * Pattern: Command Pattern
 * Fitur: F09.3
 */
public class InputHandler implements Runnable {

    private static final Logger log = LoggerFactory.getLogger(InputHandler.class);
    private static final long READ_TIMEOUT_MS = 50L;
    private static final long ESC_SEQ_TIMEOUT_MS = 25L;

    private final BlockingQueue<Command> commandQueue = new LinkedBlockingQueue<>();
    private final Terminal terminal;
    private final boolean ownsTerminal;
    private volatile boolean running = false;

    public InputHandler() {
        this(createDefaultTerminal(), true);
    }

    public InputHandler(Terminal sharedTerminal) {
        this(sharedTerminal, false);
    }

    private InputHandler(Terminal terminal, boolean ownsTerminal) {
        this.terminal = terminal;
        this.ownsTerminal = ownsTerminal;
        if (this.terminal != null) {
            try {
                this.terminal.enterRawMode();
            } catch (Exception e) {
                log.warn("Gagal mengaktifkan raw mode pada terminal: {}", e.getMessage());
            }
        }
    }

    private static Terminal createDefaultTerminal() {
        try {
            return TerminalBuilder.builder()
                    .system(true)
                    .dumb(true)
                    .build();
        } catch (IOException e) {
            log.error("Gagal menginisialisasi terminal JLine: {}", e.getMessage());
            return null;
        }
    }

    @Override
    public void run() {
        Thread.currentThread().setName("input-thread");
        log.info("Input thread dimulai");
        running = true;

        if (terminal == null) {
            log.warn("Terminal null, input thread berhenti");
            running = false;
            return;
        }

        NonBlockingReader reader = terminal.reader();
        while (running) {
            try {
                int key = reader.read(READ_TIMEOUT_MS);
                if (key == NonBlockingReader.READ_EXPIRED) {
                    continue;
                }
                if (key == NonBlockingReader.EOF) {
                    break;
                }

                Command cmd = decodeKey(key, reader);
                if (cmd != Command.NONE) {
                    commandQueue.offer(cmd);
                    log.debug("Input key={} dipetakan menjadi Command={}", key, cmd);
                }
            } catch (IOException e) {
                if (running) {
                    log.error("Kesalahan saat membaca input keyboard: {}", e.getMessage());
                }
                break;
            }
        }

        running = false;
        log.info("Input thread berhenti");
    }

    private Command decodeKey(int key, NonBlockingReader reader) throws IOException {
        if (key == 27) { // ESC atau awal urutan Arrow Keys (ESC [ A/B/C/D)
            int next1 = reader.read(ESC_SEQ_TIMEOUT_MS);
            if (next1 == '[' || next1 == 'O') {
                int next2 = reader.read(ESC_SEQ_TIMEOUT_MS);
                return switch (next2) {
                    case 'A' -> Command.MOVE_UP;
                    case 'B' -> Command.MOVE_DOWN;
                    case 'C' -> Command.MOVE_RIGHT;
                    case 'D' -> Command.MOVE_LEFT;
                    default -> Command.NONE;
                };
            }
            return Command.QUIT;
        }

        return mapKeyToCommand(key);
    }

    /**
     * Memetakan kode karakter ASCII tunggal menjadi Command sesuai kontrak kontrol tim & spesifikasi.
     */
    public Command mapKeyToCommand(int key) {
        return switch (key) {
            case 'w', 'W' -> Command.MOVE_UP;
            case 's', 'S' -> Command.MOVE_DOWN;
            case 'a', 'A' -> Command.MOVE_LEFT;
            case 'd', 'D' -> Command.MOVE_RIGHT;
            case ' ', 'b', 'B' -> Command.PLACE_BOMB;
            case '1' -> Command.SELECT_NORMAL_BOMB;
            case '2' -> Command.SELECT_PUMPED_BOMB;
            case '3', 't', 'T' -> Command.SELECT_REMOTE_BOMB;
            case 'f', 'F' -> Command.DETONATE_REMOTE;
            case 'e', 'E' -> Command.KEY_E;
            case 'r', 'R' -> Command.KEY_R;
            case 'q', 'Q' -> Command.KEY_Q;
            case 'p', 'P' -> Command.PAUSE;
            case '\r', '\n' -> Command.CONFIRM;
            case 3 -> Command.QUIT; // Ctrl+C
            default -> (key > 32 && key < 127) ? Command.INVALID : Command.NONE;
        };
    }

    public Command poll() {
        Command cmd = commandQueue.poll();
        return (cmd != null) ? cmd : Command.NONE;
    }

    public void enqueueCommand(Command cmd) {
        if (cmd != null && cmd != Command.NONE) {
            commandQueue.offer(cmd);
        }
    }

    public void clearQueue() {
        commandQueue.clear();
    }

    public Terminal getTerminal() {
        return terminal;
    }

    public boolean isRunning() {
        return running;
    }

    public void stop() {
        running = false;
        if (ownsTerminal && terminal != null) {
            try {
                terminal.close();
            } catch (IOException e) {
                log.warn("Gagal menutup terminal: {}", e.getMessage());
            }
        }
    }
}
