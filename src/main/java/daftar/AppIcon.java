package daftar;

import java.awt.Window;
import java.awt.Image;
import java.util.List;
import javax.swing.ImageIcon;

/** Shared icon for application windows. */
final class AppIcon {
    private AppIcon() {}
    static void apply(Window window) {
        var url = AppIcon.class.getResource("/daftar/icon.png");
        if (url == null) return;
        Image image = new ImageIcon(url).getImage();
        window.setIconImages(List.of(image, image.getScaledInstance(48, 48, Image.SCALE_SMOOTH),
                image.getScaledInstance(32, 32, Image.SCALE_SMOOTH), image.getScaledInstance(16, 16, Image.SCALE_SMOOTH)));
    }
}
