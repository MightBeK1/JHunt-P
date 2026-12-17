package jhunt.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;
import javax.swing.JPanel;
import jhunt.model.Petition;
import jhunt.model.Status;

/**
 * One application in the list: company, role, place and date, and the status
 * in the corner. The coloured spine on the left follows the current chapel era.
 */
final class PetitionCard extends JPanel {
  private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE;
  private final Petition petition;
  private final Runnable onPick;
  private boolean selected;
  private boolean hover;

  PetitionCard(Petition petition, Runnable onPick) {
    this.petition = petition;
    this.onPick = onPick;
    setOpaque(false);
    setDoubleBuffered(true);
    int height = petition.next().isBlank() ? 102 : 126;
    setPreferredSize(new Dimension(360, height));
    setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
    setMinimumSize(new Dimension(80, height));
    setAlignmentX(LEFT_ALIGNMENT);
    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    addMouseListener(new MouseAdapter() {
      @Override
      public void mouseEntered(MouseEvent e) {
        hover = true;
        repaint();
      }

      @Override
      public void mouseExited(MouseEvent e) {
        hover = false;
        repaint();
      }

      @Override
      public void mousePressed(MouseEvent e) {
        onPick.run();
      }
    });
  }

  String id() {
    return petition.id();
  }

  void setSelected(boolean selected) {
    this.selected = selected;
    repaint();
  }

  @Override
  protected void paintComponent(Graphics g) {
    Graphics2D g2 = (Graphics2D) g.create();
    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    boolean open = Theme.ascended();
    g2.setColor(selected
        ? new Color(36, 28, 22, open ? 214 : 236)
        : new Color(22, 16, 14, open ? 200 : 232));
    g2.fillRect(0, 0, getWidth(), getHeight());
    g2.setColor(Theme.accent());
    g2.fillRect(0, 0, open ? 4 : 3, getHeight());
    if (selected) g2.setColor(Theme.GOLD);
    else if (hover) g2.setColor(new Color(224, 196, 138, 170));
    else g2.setColor(new Color(224, 196, 138, open ? 150 : 80));
    g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);

    g2.setFont(Theme.display(12f));
    FontMetrics statusFm = g2.getFontMetrics();
    String status = petition.status().label().toUpperCase();
    int statusW = statusFm.stringWidth(status);
    int right = getWidth() - 16;
    g2.setColor(statusColor(petition.status()));
    g2.drawString(status, right - statusW, 28);

    int textW = Math.max(40, right - statusW - 36);
    g2.setFont(Theme.displayBold(16f));
    g2.setColor(Theme.GOLD);
    g2.drawString(Widgets.clip(g2.getFontMetrics(), petition.company(), textW), 16, 28);

    g2.setFont(Theme.body(18f));
    g2.setColor(Theme.BONE);
    g2.drawString(Widgets.clip(g2.getFontMetrics(), petition.role(), getWidth() - 32), 16, 54);

    g2.setFont(Theme.body(15f));
    g2.setColor(Theme.ASH);
    g2.drawString(Widgets.clip(g2.getFontMetrics(), meta(), getWidth() - 32), 16, 78);

    if (!petition.next().isBlank()) {
      g2.setFont(Theme.bodyItalic(16f));
      g2.setColor(Theme.ASH);
      String next = "Next  " + petition.next();
      g2.drawString(Widgets.clip(g2.getFontMetrics(), next, getWidth() - 32), 16, 102);
    }
    g2.dispose();
  }

  private String meta() {
    String place = petition.location().isBlank() ? "" : petition.location();
    String when = pretty(petition.applied());
    if (place.isEmpty()) return when;
    if (when.isEmpty()) return place;
    return place + "   ·   " + when;
  }

  private static String pretty(String raw) {
    if (raw == null || raw.isBlank()) return "";
    try {
      LocalDate date = LocalDate.parse(raw.strip(), ISO);
      String month = date.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
      return date.getDayOfMonth() + " " + month + " " + date.getYear();
    } catch (RuntimeException ex) {
      return raw.strip();
    }
  }

  private static Color statusColor(Status status) {
    return switch (status) {
      case OFFER -> Theme.GOLD;
      case INTERVIEW -> Theme.BONE;
      case DECLINED -> Theme.ROSE;
      case WITHDRAWN -> Theme.GOLD_DIM;
      case APPLIED -> Theme.GOLD;
      case WATCHING -> Theme.ASH;
    };
  }
}
