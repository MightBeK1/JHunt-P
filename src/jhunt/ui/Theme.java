package jhunt.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Colours, fonts, and which chapel era is on screen.
 *
 * <p>Era 0 is the red vigil, 1 the blue nave, 2 silver, 3 turquoise. The era
 * advances when a group of ten applications is handed in. Titles, counts, and
 * body text use the Blasphemous face. {@code blasphemous-covered.ttf} is that
 * same face with a few marks the original file does not draw (&, £, +, ·),
 * so those characters are not empty boxes. Cinzel and EB Garamond are only a
 * fallback if neither Blasphemous file can be read.
 */
public final class Theme {
  public static final Color INK = new Color(0x100c0a);
  public static final Color CHAPEL = new Color(0x1a1411);
  public static final Color PANEL = new Color(0x140f0d);
  public static final Color BLOOD = new Color(0x8d2433);
  public static final Color ROSE = new Color(0xf0c2c6);
  public static final Color GOLD = new Color(0xe0c48a);
  public static final Color GOLD_DIM = new Color(0x8d6d38);
  public static final Color BONE = new Color(0xf4ead8);
  public static final Color ASH = new Color(0xcbbfaa);
  public static final Color FIELD = new Color(0x0c0908);
  public static final Color LINE = new Color(224, 196, 138, 80);

  private static Font cinzel = new Font("Palatino Linotype", Font.PLAIN, 16);
  private static Font cinzelBold = new Font("Palatino Linotype", Font.BOLD, 16);
  private static Font decorative = cinzelBold;
  private static Font garamond = new Font("Georgia", Font.PLAIN, 18);
  private static Font garamondItalic = new Font("Georgia", Font.ITALIC, 18);
  private static Font garamondSemi = new Font("Georgia", Font.BOLD, 18);
  private static Path root = Paths.get("").toAbsolutePath();
  /** 0 red vigil, 1 blue nave, 2 silver, 3 turquoise. Advances every ten handed in. */
  private static int era;

  private Theme() {}

  public static void install() {
    root = findRoot();
    ChapelArt.load(root);
    Font blasphemous = load("blasphemous-covered.ttf", null);
    if (blasphemous == null) blasphemous = load("blasphemous.ttf", null);
    if (blasphemous != null) {
      cinzel = blasphemous;
      cinzelBold = blasphemous;
      decorative = blasphemous;
      garamond = blasphemous;
      garamondItalic = blasphemous;
      garamondSemi = blasphemous;
    } else {
      cinzel = load("Cinzel-Medium.ttf", cinzel);
      cinzelBold = load("Cinzel-Bold.ttf", cinzelBold);
      decorative = load("CinzelDecorative-Bold.ttf", cinzelBold);
      garamond = load("EBGaramond-Medium.ttf", garamond);
      garamondItalic = load("EBGaramond-Italic.ttf", garamondItalic);
      garamondSemi = load("EBGaramond-Semibold.ttf", garamondSemi);
    }
  }

  public static Path root() {
    return root;
  }

  /** The chapel art follows how many groups of ten have been completed. */
  public static void setEra(int value) {
    era = Math.max(0, Math.min(3, value));
  }

  public static int era() {
    return era;
  }

  public static boolean ascended() {
    return era > 0;
  }

  /** Spine and glow colour for the chapel era now on screen. */
  public static Color accent() {
    return switch (era) {
      case 1 -> new Color(0x3d6ea8);
      case 2 -> new Color(0xd5d8de);
      case 3 -> new Color(0x2f9e96);
      default -> BLOOD;
    };
  }

  public static boolean platesLoaded() {
    return ChapelArt.chapel() != null && ChapelArt.vigil() != null && ChapelArt.penitent() != null;
  }

  public static Color veil() {
    return era == 0 ? new Color(10, 8, 7, 210) : new Color(14, 10, 9, 170);
  }

  public static Color headerVeil() {
    return era == 0 ? new Color(16, 10, 12, 196) : new Color(12, 10, 14, 140);
  }

  /** Blasphemous. Used for titles, buttons, and labels. */
  public static Font display(float size) {
    return cinzel.deriveFont(size);
  }

  public static Font displayBold(float size) {
    return cinzelBold.deriveFont(size);
  }

  /** Blasphemous, at the size used for the JHUNT name. */
  public static Font brand(float size) {
    return decorative.deriveFont(size);
  }

  /** Blasphemous. Used for counts, fields, and longer text. Digits stay digits. */
  public static Font body(float size) {
    return garamond.deriveFont(size);
  }

  public static Font bodyItalic(float size) {
    return garamondItalic.deriveFont(size);
  }

  public static Font bodyStrong(float size) {
    return garamondSemi.deriveFont(size);
  }

  /** Returns the face in the file, or {@code fallback} when the file is missing. A null fallback means the file is required. */
  private static Font load(String name, Font fallback) {
    Path file = root.resolve("fonts").resolve(name);
    if (!Files.isRegularFile(file)) return fallback;
    try {
      Font font = Font.createFont(Font.TRUETYPE_FONT, file.toFile());
      GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
      return font;
    } catch (FontFormatException | IOException ex) {
      return fallback;
    }
  }

  /** The folder that holds fonts, img, data, and Keyword.txt. */
  private static Path findRoot() {
    Path cwd = Paths.get("").toAbsolutePath();
    if (Files.isDirectory(cwd.resolve("fonts"))) return cwd;
    try {
      Path code = Path.of(Theme.class.getProtectionDomain().getCodeSource().getLocation().toURI());
      if (Files.isRegularFile(code)) code = code.getParent();
      if (code != null && Files.isDirectory(code.resolve("fonts"))) return code;
      if (code != null && code.getParent() != null && Files.isDirectory(code.getParent().resolve("fonts"))) {
        return code.getParent();
      }
    } catch (Exception ignored) {
      // The working directory is the fallback.
    }
    return cwd;
  }
}
