package jhunt.ui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.JPanel;

/**
 * The pictures behind the window.
 *
 * <p>Each era has a full-window plate and a small banner in the entry panel.
 * Era 0 is the sea, 1 the Cvstodia nave, 2 the silver plate, 3 the turquoise wood.
 * Java can read jpg and png, so the plates are stored that way.
 */
final class ChapelArt {
  private static BufferedImage vigil;
  private static BufferedImage chapel;
  private static BufferedImage miracle;
  private static BufferedImage second;
  private static BufferedImage silverBg;
  private static BufferedImage silverBanner;
  private static BufferedImage tideBg;
  private static BufferedImage penitent;
  private static BufferedImage blade;
  private static BufferedImage logo;
  private static BufferedImage medal;
  private static BufferedImage flask;

  private ChapelArt() {}

  static void load(Path root) {
    vigil = read(root.resolve("img").resolve("vigil.jpg"));
    chapel = read(root.resolve("img").resolve("chapel.jpg"));
    miracle = read(root.resolve("img").resolve("miracle.jpg"));
    second = read(root.resolve("img").resolve("second.jpg"));
    silverBg = read(root.resolve("img").resolve("silver-bg.jpg"));
    silverBanner = read(root.resolve("img").resolve("silver-banner.jpg"));
    tideBg = read(root.resolve("img").resolve("tide-bg.jpg"));
    penitent = read(root.resolve("img").resolve("penitent.png"));
    blade = read(root.resolve("img").resolve("blade.jpg"));
    logo = read(root.resolve("img").resolve("logo.jpg"));
    // img/Bar is a webp the JDK cannot read. bar.png is the same picture.
    BufferedImage hud = read(root.resolve("img").resolve("bar.png"));
    if (hud != null) {
      medal = keyed(hud.getSubimage(0, 0, Math.min(150, hud.getWidth()), hud.getHeight()));
      if (hud.getWidth() >= 225 && hud.getHeight() >= 41) flask = keyed(hud.getSubimage(199, 15, 26, 26));
    }
  }

  /** Drops the near-black backdrop so the sprite can sit on the window. */
  private static BufferedImage keyed(BufferedImage src) {
    BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
    for (int y = 0; y < src.getHeight(); y++) {
      for (int x = 0; x < src.getWidth(); x++) {
        int rgb = src.getRGB(x, y);
        int r = (rgb >> 16) & 0xff;
        int g = (rgb >> 8) & 0xff;
        int b = rgb & 0xff;
        out.setRGB(x, y, r + g + b < 42 ? 0 : (rgb | 0xff000000));
      }
    }
    return out;
  }

  static BufferedImage vigil() {
    return vigil;
  }

  static BufferedImage chapel() {
    return chapel;
  }

  static BufferedImage penitent() {
    return penitent;
  }

  static BufferedImage logo() {
    return logo;
  }

  /** The round reliquary from the health-bar sprite. */
  static BufferedImage medal() {
    return medal;
  }

  /** One red flask from the health-bar sprite. Ten of these fill a decade. */
  static BufferedImage flask() {
    return flask;
  }

  static BufferedImage blade() {
    return blade;
  }

  /** The full-window picture for this era. */
  private static BufferedImage plateFor(int era) {
    return switch (era) {
      case 1 -> chapel;
      case 2 -> silverBg != null ? silverBg : chapel;
      case 3 -> tideBg != null ? tideBg : vigil;
      default -> vigil;
    };
  }

  /** The strip above "The entry". Kept short so the status buttons stay on screen. */
  private static BufferedImage bannerFor(int era) {
    return switch (era) {
      case 1 -> second;
      case 2 -> silverBanner != null ? silverBanner : second;
      case 3 -> penitent != null ? penitent : blade;
      default -> miracle;
    };
  }

  private static BufferedImage read(Path file) {
    if (!Files.isRegularFile(file)) return null;
    try {
      return ImageIO.read(file.toFile());
    } catch (IOException ex) {
      return null;
    }
  }

  /** Scale the picture until it covers the whole area, then crop the overflow. */
  static void cover(Graphics2D g, BufferedImage image, int w, int h) {
    if (image == null || w <= 0 || h <= 0) return;
    double scale = Math.max(w / (double) image.getWidth(), h / (double) image.getHeight());
    int dw = Math.max(1, (int) Math.round(image.getWidth() * scale));
    int dh = Math.max(1, (int) Math.round(image.getHeight() * scale));
    int x = (w - dw) / 2;
    int y = (h - dh) / 2;
    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    g.drawImage(image, x, y, dw, dh, null);
  }

  static void contain(Graphics2D g, BufferedImage image, int w, int h) {
    if (image == null || w <= 0 || h <= 0) return;
    double scale = Math.min(w / (double) image.getWidth(), h / (double) image.getHeight());
    int dw = Math.max(1, (int) Math.round(image.getWidth() * scale));
    int dh = Math.max(1, (int) Math.round(image.getHeight() * scale));
    int x = (w - dw) / 2;
    int y = (h - dh) / 2;
    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    g.drawImage(image, x, y, dw, dh, null);
  }

  /** The window background. The plate is cached and only redrawn when the era or the size changes. */
  static final class Root extends JPanel {
    private BufferedImage scaled;
    private int cachedW;
    private int cachedH;
    private int cachedEra = -1;

    Root(LayoutManager layout) {
      super(layout);
      setOpaque(true);
      setBackground(Theme.INK);
    }

    @Override
    protected void paintComponent(Graphics g) {
      super.paintComponent(g);
      Graphics2D g2 = (Graphics2D) g.create();
      int era = Theme.era();
      BufferedImage plate = plateFor(era);
      int w = getWidth();
      int h = getHeight();
      if (plate != null && w > 0 && h > 0) {
        if (scaled == null || cachedEra != era || Math.abs(cachedW - w) > 20 || Math.abs(cachedH - h) > 20) {
          scaled = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
          Graphics2D sg = scaled.createGraphics();
          cover(sg, plate, w, h);
          sg.dispose();
          cachedW = w;
          cachedH = h;
          cachedEra = era;
        }
        g2.drawImage(scaled, 0, 0, null);
      }
      Color glow = Theme.accent();
      g2.setPaint(new java.awt.GradientPaint(0, 0, new Color(8, 6, 5, era == 0 ? 150 : 200), 0, 160, new Color(8, 6, 5, 60)));
      g2.fillRect(0, 0, w, 180);
      g2.setPaint(new java.awt.GradientPaint(0, h - 200, new Color(8, 6, 5, 20), 0, h, new Color(8, 6, 5, 200)));
      g2.fillRect(0, Math.max(0, h - 200), w, 200);
      float radius = Math.max(180f, w * 0.4f);
      g2.setPaint(new RadialGradientPaint(w / 2f, 0f, radius, new float[] {0f, 1f}, new Color[] {
          new Color(glow.getRed(), glow.getGreen(), glow.getBlue(), era == 0 ? 70 : 120),
          new Color(glow.getRed(), glow.getGreen(), glow.getBlue(), 0)
      }));
      g2.fillRect(0, 0, w, (int) radius);
      g2.setColor(new Color(0, 0, 0, era == 0 ? 90 : 60));
      g2.fillRect(0, 0, 18, h);
      g2.fillRect(Math.max(0, w - 18), 0, 18, h);
      g2.dispose();
    }
  }

  static final class Banner extends JComponent {
    Banner() {
      setOpaque(false);
      setPreferredSize(new java.awt.Dimension(320, 88));
    }

    @Override
    protected void paintComponent(Graphics g) {
      Graphics2D g2 = (Graphics2D) g.create();
      BufferedImage image = bannerFor(Theme.era());
      g2.setColor(Theme.FIELD);
      g2.fillRect(0, 0, getWidth(), getHeight());
      cover(g2, image, getWidth(), getHeight());
      g2.setPaint(new java.awt.GradientPaint(0, getHeight() * 0.55f, new java.awt.Color(0, 0, 0, 0), 0, getHeight(), new java.awt.Color(12, 9, 8, 170)));
      g2.fillRect(0, 0, getWidth(), getHeight());
      g2.setColor(Theme.ascended() ? Theme.GOLD : Theme.GOLD_DIM);
      g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
      g2.dispose();
    }
  }

  static final class Mark extends JComponent {
    Mark() {
      setOpaque(false);
      setPreferredSize(new java.awt.Dimension(46, 58));
    }

    @Override
    protected void paintComponent(Graphics g) {
      if (logo == null) return;
      Graphics2D g2 = (Graphics2D) g.create();
      contain(g2, logo, getWidth(), getHeight());
      g2.dispose();
    }
  }

  static final class Portrait extends JComponent {
    Portrait() {
      setOpaque(false);
      setPreferredSize(new java.awt.Dimension(280, 168));
      setMaximumSize(new java.awt.Dimension(360, 168));
    }

    @Override
    protected void paintComponent(Graphics g) {
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setColor(new java.awt.Color(12, 9, 8, 180));
      g2.fillRect(0, 0, getWidth(), getHeight());
      BufferedImage image = penitent != null ? penitent : blade;
      contain(g2, image, getWidth() - 2, getHeight() - 2);
      g2.setColor(Theme.GOLD_DIM);
      g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
      g2.dispose();
    }
  }

  static JPanel veil(LayoutManager layout) {
    return new JPanel(layout) {
      {
        setOpaque(false);
      }

      @Override
      public void paint(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setColor(Theme.veil());
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
        super.paint(g);
      }
    };
  }
}
