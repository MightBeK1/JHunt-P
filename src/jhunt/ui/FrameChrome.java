package jhunt.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.border.AbstractBorder;

/**
 * The window's own frame: a gold double rule, a title strip, and edges that resize.
 * The operating-system title bar is not used, so the chapel colours run to the edge.
 */
final class FrameChrome extends JPanel {
  private static final int EDGE = 8;
  private static final int NORTH = 1;
  private static final int SOUTH = 2;
  private static final int WEST = 4;
  private static final int EAST = 8;

  private Rectangle restored;

  FrameChrome(JFrame frame, JComponent content, JComponent search) {
    setLayout(new BorderLayout());
    setBackground(Theme.INK);
    setBorder(new ChapelBorder());
    add(title(frame, search), BorderLayout.NORTH);
    add(content, BorderLayout.CENTER);
    installResize(frame);
  }

  private JComponent title(JFrame frame, JComponent search) {
    JPanel bar = new JPanel(new BorderLayout(12, 0)) {
      @Override
      protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setColor(new Color(16, 12, 10, 230));
        g2.fillRect(0, 0, getWidth(), getHeight());
        Color accent = Theme.accent();
        g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), Theme.ascended() ? 140 : 70));
        g2.fillRect(0, getHeight() - 2, getWidth(), 2);
        g2.dispose();
      }
    };
    bar.setOpaque(false);
    bar.setPreferredSize(new Dimension(400, 58));

    JPanel brand = new JPanel(new BorderLayout(10, 0));
    brand.setOpaque(false);
    brand.add(new ChapelArt.Mark(), BorderLayout.WEST);
    brand.add(new TitleMark(), BorderLayout.CENTER);
    bar.add(brand, BorderLayout.WEST);

    JPanel tools = new JPanel(new BorderLayout(16, 0));
    tools.setOpaque(false);
    search.setPreferredSize(new Dimension(240, 36));
    JPanel seek = new JPanel(new java.awt.GridBagLayout());
    seek.setOpaque(false);
    seek.add(search);
    tools.add(seek, BorderLayout.CENTER);
    tools.add(buttons(frame), BorderLayout.EAST);
    bar.add(tools, BorderLayout.CENTER);

    MouseAdapter drag = new MouseAdapter() {
      private Point origin;
      private Point start;

      @Override
      public void mousePressed(MouseEvent e) {
        origin = e.getLocationOnScreen();
        start = frame.getLocation();
      }

      @Override
      public void mouseDragged(MouseEvent e) {
        if (origin == null || frame.getExtendedState() == JFrame.MAXIMIZED_BOTH) return;
        Point now = e.getLocationOnScreen();
        frame.setLocation(start.x + now.x - origin.x, start.y + now.y - origin.y);
      }

      @Override
      public void mouseClicked(MouseEvent e) {
        if (e.getClickCount() == 2) toggle(frame);
      }
    };
    bar.addMouseListener(drag);
    bar.addMouseMotionListener(drag);
    attachDrag(bar, drag);
    return bar;
  }

  /** The title text sits on top of the bar, so the drag has to be on those pieces too. */
  private static void attachDrag(java.awt.Container target, MouseAdapter adapter) {
    for (java.awt.Component child : target.getComponents()) {
      if (child instanceof javax.swing.AbstractButton || child instanceof javax.swing.text.JTextComponent) continue;
      if (child instanceof JComponent piece) {
        piece.addMouseListener(adapter);
        piece.addMouseMotionListener(adapter);
        attachDrag(piece, adapter);
      }
    }
  }

  private JPanel buttons(JFrame frame) {
    JPanel box = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 6, 12));
    box.setOpaque(false);
    box.add(glyph(frame, "–", false, () -> frame.setExtendedState(JFrame.ICONIFIED)));
    box.add(glyph(frame, "□", false, () -> toggle(frame)));
    box.add(glyph(frame, "×", true, () -> {
      frame.dispose();
      System.exit(0);
    }));
    return box;
  }

  private void toggle(JFrame frame) {
    if (frame.getExtendedState() == JFrame.MAXIMIZED_BOTH) {
      frame.setExtendedState(JFrame.NORMAL);
      if (restored != null) frame.setBounds(restored);
    } else {
      restored = frame.getBounds();
      frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
    }
  }

  private Widgets.ChapelButton glyph(JFrame frame, String text, boolean danger, Runnable action) {
    Widgets.ChapelButton button = new Widgets.ChapelButton(text);
    button.setFont(Theme.display(16f));
    button.setPreferredSize(new Dimension(36, 32));
    button.setDanger(danger);
    button.addActionListener(event -> action.run());
    return button;
  }

  /** Dragging an outer edge resizes the window. The title strip is left to moving it. */
  private void installResize(JFrame frame) {
    MouseAdapter adapter = new MouseAdapter() {
      private int edge;
      private Point press;
      private Rectangle start;

      @Override
      public void mousePressed(MouseEvent e) {
        edge = edgeAt(e);
        press = e.getLocationOnScreen();
        start = frame.getBounds();
      }

      @Override
      public void mouseReleased(MouseEvent e) {
        edge = 0;
      }

      @Override
      public void mouseMoved(MouseEvent e) {
        setCursor(cursor(edgeAt(e)));
      }

      @Override
      public void mouseDragged(MouseEvent e) {
        if (edge == 0 || press == null || frame.getExtendedState() == JFrame.MAXIMIZED_BOTH) return;
        Point now = e.getLocationOnScreen();
        int dx = now.x - press.x;
        int dy = now.y - press.y;
        Rectangle next = new Rectangle(start);
        if ((edge & WEST) != 0) {
          next.x += dx;
          next.width -= dx;
        }
        if ((edge & EAST) != 0) next.width += dx;
        if ((edge & NORTH) != 0) {
          next.y += dy;
          next.height -= dy;
        }
        if ((edge & SOUTH) != 0) next.height += dy;
        Dimension min = frame.getMinimumSize();
        if (next.width < min.width) {
          if ((edge & WEST) != 0) next.x -= min.width - next.width;
          next.width = min.width;
        }
        if (next.height < min.height) {
          if ((edge & NORTH) != 0) next.y -= min.height - next.height;
          next.height = min.height;
        }
        frame.setBounds(next);
      }
    };
    addMouseListener(adapter);
    addMouseMotionListener(adapter);
  }

  private int edgeAt(MouseEvent e) {
    Insets insets = getInsets();
    int edge = 0;
    if (e.getX() <= insets.left) edge |= WEST;
    if (e.getX() >= getWidth() - insets.right) edge |= EAST;
    if (e.getY() <= insets.top) edge |= NORTH;
    if (e.getY() >= getHeight() - insets.bottom) edge |= SOUTH;
    return edge;
  }

  private static Cursor cursor(int edge) {
    int kind = switch (edge) {
      case NORTH, SOUTH -> Cursor.N_RESIZE_CURSOR;
      case WEST, EAST -> Cursor.E_RESIZE_CURSOR;
      case NORTH | WEST, SOUTH | EAST -> Cursor.NW_RESIZE_CURSOR;
      case NORTH | EAST, SOUTH | WEST -> Cursor.NE_RESIZE_CURSOR;
      default -> Cursor.DEFAULT_CURSOR;
    };
    return Cursor.getPredefinedCursor(kind);
  }

  /** The name and the line that changes with the chapel era. */
  private static final class TitleMark extends JComponent {
    TitleMark() {
      setPreferredSize(new Dimension(240, 52));
      setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      g2.setFont(Theme.brand(24f));
      g2.setColor(Theme.GOLD);
      g2.drawString("JHUNT", 0, 26);
      g2.setFont(Theme.bodyItalic(15f));
      g2.setColor(Theme.ASH);
      g2.drawString(switch (Theme.era()) {
        case 1 -> "The nave, open";
        case 2 -> "The silver hour";
        case 3 -> "The turquoise";
        default -> "Applications, kept";
      }, 2, 46);
      g2.dispose();
    }
  }

  /** Two gold rules and a small square at each corner. */
  private static final class ChapelBorder extends AbstractBorder {
    @Override
    public Insets getBorderInsets(java.awt.Component c) {
      return new Insets(10, 10, 10, 10);
    }

    @Override
    public void paintBorder(java.awt.Component c, Graphics g, int x, int y, int w, int h) {
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setColor(Theme.GOLD_DIM);
      g2.drawRect(x + 2, y + 2, w - 5, h - 5);
      g2.setColor(Theme.GOLD);
      g2.drawRect(x + 6, y + 6, w - 13, h - 13);
      g2.setColor(Theme.GOLD);
      for (int cx : new int[] {x + 2, x + w - 8}) {
        for (int cy : new int[] {y + 2, y + h - 8}) g2.fillRect(cx, cy, 6, 6);
      }
      g2.dispose();
    }
  }
}
