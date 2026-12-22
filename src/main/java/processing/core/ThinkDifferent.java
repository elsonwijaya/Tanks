package processing.core;

import java.awt.Image;

/**
 * Replaces the class of the same name in Processing 3.3.7, which Processing loads only on a Mac.
 * The original uses com.apple.eawt.QuitHandler, which Java 9 removed, so the game crashed on launch.
 * Java's own handling of Quit and the Dock icon is enough. Delete this when moving to Processing 4.
 */
public class ThinkDifferent {
    public static void init(PApplet sketch) {
    }

    public static void cleanup() {
    }

    public static void setIconImage(Image image) {
    }
}
