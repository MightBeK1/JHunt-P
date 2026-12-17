package jhunt.ui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * The health bar from {@code img/Bar}.
 *
 * <p>Ten flasks and the fervour line fill across the current group of ten
 * handed-in applications. The first ten are red, then blue, silver, and
 * turquoise. The fill starts again at the beginning of each group.
 */
final class VowBar extends javax.swing.JComponent {
  static final int BAND = 10;

  private int handed;

  VowBar() {
    setOpaque(false);
    setPreferredSize(new Dimension(640, 136));
  }

  void setCount(int handed) {
    this.handed = Math.max(0, handed);
    repaint();
  }

  @Override
  protected void paintComponent(Graphics g) {
    Graphics2D g2 = (Graphics2D) g.create();
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    Band band = Band.of(handed);
    int pad = 14;
    int panelY = 4;
    int panelH = getHeight() - 8;
    g2.setColor(new Color(8, 6, 5, 214));
    g2.fillRoundRect(pad, panelY, getWidth() - pad * 2, panelH, 10, 10);
    g2.setColor(new Color(224, 196, 138, 90));
    g2.drawRoundRect(pad, panelY, getWidth() - pad * 2 - 1, panelH - 1, 10, 10);

    int medalSize = Math.min(96, panelH - 16);
    int medalX = pad + 10;
    int medalY = panelY + (panelH - medalSize) / 2;
    BufferedImage medal = ChapelArt.medal();
    if (medal != null) {
      g2.drawImage(medal, medalX, medalY, medalSize, medalSize, null);
    } else {
      g2.setColor(Theme.BLOOD);
      g2.fillOval(medalX, medalY, medalSize, medalSize);
      g2.setColor(Theme.GOLD);
      g2.drawOval(medalX, medalY, medalSize - 1, medalSize - 1);
    }

    int trackX = medalX + medalSize + 16;
    int trackW = Math.max(80, getWidth() - pad - 12 - trackX);
    int flask = Math.min(28, Math.max(16, trackW / 14));
    int flaskY = panelY + 14;
    for (int i = 0; i < BAND; i++) {
      int x = trackX + (int) Math.round(i * (trackW - flask) / (double) (BAND - 1));
      drawFlask(g2, x, flaskY, flask, i < band.filled, band.color);
      if (i < BAND - 1) {
        int next = trackX + (int) Math.round((i + 1) * (trackW - flask) / (double) (BAND - 1));
        g2.setColor(new Color(0xc6a15a));
        g2.fillRect(x + flask - 1, flaskY + flask / 2 - 1, Math.max(2, next - (x + flask) + 2), 2);
      }
    }

    int barY = flaskY + flask + 10;
    int barH = 12;
    g2.setColor(new Color(12, 9, 8));
    g2.fillRect(trackX, barY, trackW, barH);
    int fillW = (int) Math.round(trackW * (band.filled / (double) BAND));
    if (fillW > 0) {
      g2.setColor(band.color);
      g2.fillRect(trackX, barY, fillW, barH);
      g2.setColor(new Color(255, 255, 255, 90));
      g2.fillRect(trackX, barY + 2, fillW, 2);
    }
    g2.setColor(Theme.GOLD);
    g2.drawRect(trackX, barY, trackW - 1, barH - 1);
    g2.fillRect(trackX - 3, barY - 2, 3, barH + 4);
    g2.fillPolygon(
        new int[] {trackX + trackW, trackX + trackW + 7, trackX + trackW},
        new int[] {barY - 2, barY + barH / 2, barY + barH + 2},
        3);

    g2.setFont(Theme.display(12f));
    FontMetrics label = g2.getFontMetrics();
    int textY = Math.min(getHeight() - 8, barY + barH + 6 + label.getAscent());
    g2.setColor(Theme.ASH);
    g2.drawString(band.caption, trackX, textY);
    g2.setFont(Theme.body(16f));
    FontMetrics numbers = g2.getFontMetrics();
    String right = band.filled + "  /  " + BAND;
    g2.setColor(Theme.GOLD);
    g2.drawString(right, trackX + trackW - numbers.stringWidth(right), textY - 1);
    g2.dispose();
  }

  /** A lit flask uses the decade colour. An empty one is the same sprite, darkened. */
  private static void drawFlask(Graphics2D g2, int x, int y, int size, boolean lit, Color color) {
    BufferedImage sprite = ChapelArt.flask();
    BufferedImage tile = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
    Graphics2D tg = tile.createGraphics();
    tg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    if (sprite != null) {
      tg.drawImage(sprite, 0, 0, size, size, null);
      tg.setComposite(AlphaComposite.SrcAtop);
      if (!lit) tg.setColor(new Color(0, 0, 0, 200));
      else if (color.equals(Theme.BLOOD)) tg.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 40));
      else tg.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 150));
      tg.fillRect(0, 0, size, size);
    } else {
      tg.setColor(lit ? color : new Color(40, 28, 26));
      tg.fillOval(1, 1, size - 3, size - 3);
      tg.setColor(Theme.GOLD);
      tg.drawOval(1, 1, size - 3, size - 3);
    }
    tg.dispose();
    g2.drawImage(tile, x, y, null);
  }

  /** Which colour is filling, and how far along this group of ten we are. */
  static final class Band {
    final int filled;
    final Color color;
    final String caption;
    final int theme;

    private Band(int filled, Color color, String caption, int theme) {
      this.filled = filled;
      this.color = color;
      this.caption = caption;
      this.theme = theme;
    }

    static Band of(int handed) {
      int completed = handed / BAND;
      int into = handed % BAND;
      int filling;
      int filled;
      if (handed == 0) {
        filling = 0;
        filled = 0;
      } else if (into == 0) {
        filling = completed - 1;
        filled = BAND;
      } else {
        filling = completed;
        filled = into;
      }
      int colorIndex = Math.floorMod(filling, 4);
      int theme = Math.min(3, completed);
      return new Band(filled, color(colorIndex), caption(colorIndex), theme);
    }

    private static Color color(int index) {
      return switch (index) {
        case 1 -> new Color(0x3d6ea8);
        case 2 -> new Color(0xd5d8de);
        case 3 -> new Color(0x2f9e96);
        default -> Theme.BLOOD;
      };
    }

    private static String caption(int index) {
      return switch (index) {
        case 1 -> "Handed in  ·  blue";
        case 2 -> "Handed in  ·  silver";
        case 3 -> "Handed in  ·  turquoise";
        default -> "Handed in  ·  red";
      };
    }
  }
}
