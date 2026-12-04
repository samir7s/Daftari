package daftar;
import java.awt.Frame;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;
import javax.swing.*;

/** Exercises the real second launch in another JVM against a held data lock. */
public class SingleInstanceTest {
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("daftari-activation-");
        try (SingleInstance owner = SingleInstance.acquire(root)) {
            JFrame[] f = new JFrame[1];
            SwingUtilities.invokeAndWait(() -> {
                f[0] = new JFrame("Activation test");
                f[0].setSize(400, 300); f[0].setVisible(true);
                f[0].setExtendedState(Frame.ICONIFIED); owner.start();
            });
            try {
                String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
                for (int i=0;i<2;i++) {
                    String old = Files.exists(root.resolve("activate.request")) ? Files.readString(root.resolve("activate.request")) : "";
                    Process p = new ProcessBuilder(java, "-Ddaftar.dir="+root, "-cp", System.getProperty("java.class.path"), "daftar.App").inheritIO().start();
                    if (!p.waitFor(10, TimeUnit.SECONDS)) {p.destroyForcibly(); throw new AssertionError("second launch hung");}
                    if (p.exitValue()!=0 || old.equals(Files.readString(root.resolve("activate.request")))) throw new AssertionError("activation request missing");
                    Thread.sleep(700);
                    SwingUtilities.invokeAndWait(() -> {
                        if (!f[0].isShowing() || (f[0].getExtendedState() & Frame.ICONIFIED)!=0) throw new AssertionError("window not restored");
                        f[0].setExtendedState(Frame.ICONIFIED);
                    });
                }
                System.out.println("PASS: two repeat launches signal existing process, return exit 0, restore window; no duplicate database writer");
            } finally { SwingUtilities.invokeAndWait(f[0]::dispose); }
        }
        try (SingleInstance restarted = SingleInstance.acquire(root)) {
            if (restarted==null) throw new AssertionError("lock not released");
            System.out.println("PASS: normal relaunch after lock release");
        }
    }
}
