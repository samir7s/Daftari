package daftar;

import java.awt.*;
import java.io.IOException;
import java.nio.channels.*;
import java.nio.file.*;
import java.util.UUID;
import javax.swing.*;

/** One writer per data directory; a second launch requests focus instead. */
final class SingleInstance implements AutoCloseable {
    private final FileChannel channel;
    private final FileLock lock;
    private final Path request;
    private final Timer timer;
    private String last = "";

    static SingleInstance acquire(Path root) throws IOException {
        Files.createDirectories(root);
        Path request = root.resolve("activate.request");
        FileChannel ch = FileChannel.open(root.resolve("daftar.lock"),
                StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        FileLock lock;
        try { lock = ch.tryLock(); }
        catch (OverlappingFileLockException e) { lock = null; }
        catch (IOException | RuntimeException e) { ch.close(); throw e; }
        if (lock == null) {
            ch.close();
            // Publish atomically, so the running process sees a complete token.
            Path tmp = Files.createTempFile(root, "activate-", ".tmp");
            try {
                Files.writeString(tmp, UUID.randomUUID().toString());
                try { Files.move(tmp, request, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
                catch (AtomicMoveNotSupportedException e) { Files.move(tmp, request, StandardCopyOption.REPLACE_EXISTING); }
            } finally { Files.deleteIfExists(tmp); }
            return null;
        }
        return new SingleInstance(ch, lock, request);
    }

    private SingleInstance(FileChannel ch, FileLock lock, Path request) {
        this.channel = ch; this.lock = lock; this.request = request;
        timer = new Timer(300, e -> poll());
    }
    void start() { timer.start(); }
    private void poll() {
        try {
            if (!Files.exists(request)) return;
            String token = Files.readString(request);
            if (token.isEmpty() || token.equals(last)) return;
            // Keep the request pending until a window is ready, even during login.
            if (raiseWindow()) last = token;
        } catch (IOException ignored) { /* retry next tick */ }
    }
    static boolean raiseWindow() {
        Window target = KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow();
        if (target == null || !target.isShowing()) {
            target = null;
            Window[] windows = Window.getWindows();
            // Prefer the visible modal login or confirmation dialog; never unlock the app.
            for (int i = windows.length - 1; i >= 0; i--) {
                if (windows[i] instanceof Dialog && windows[i].isShowing()) { target = windows[i]; break; }
            }
            if (target == null) for (int i = windows.length - 1; i >= 0; i--) {
                if (windows[i] instanceof Frame && windows[i].isShowing()) { target = windows[i]; break; }
            }
        }
        if (target == null) return false;
        if (target instanceof Frame frame) frame.setExtendedState(frame.getExtendedState() & ~Frame.ICONIFIED);
        target.toFront();
        target.requestFocus();
        return true;
    }
    @Override public void close() throws IOException {
        timer.stop();
        try { lock.release(); } finally { channel.close(); }
    }
}
