package jhunt.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.text.JTextComponent;

/**
 * Shared pieces of the chapel look: text fields, the gold buttons, and scroll bars.
 * Buttons paint themselves so a long label is clipped instead of spilling out of the box.
 */
final class Widgets {
  private Widgets() {}

  static void styleField(JTextComponent field) {
    styleField(field, false);
  }

  static void styleField(JTextComponent field, boolean bright) {
    field.setForeground(Theme.BONE);
    field.setBackground(Theme.FIELD);
    field.setCaretColor(Theme.GOLD);
    field.setSelectionColor(new Color(0x4c121c));
    field.setSelectedTextColor(Theme.BONE);
    field.setBorder(resting(bright));
    field.addFocusListener(new FocusAdapter() {
      @Override
      public void focusGained(FocusEvent e) {
        field.setBorder(focused());
      }

      @Override
      public void focusLost(FocusEvent e) {
        field.setBorder(resting(bright));
      }
    });
  }

  private static javax.swing.border.Border resting(boolean bright) {
    return BorderFactory.createCompoundBorder(
        new LineBorder(bright ? Theme.GOLD : Theme.GOLD_DIM, 1), new EmptyBorder(7, 10, 7, 10));
  }

  private static javax.swing.border.Border focused() {
    return BorderFactory.createCompoundBorder(
        new LineBorder(Theme.GOLD, 1), new EmptyBorder(7, 10, 7, 10));
  }

  static JTextField text() {
    JTextField field = new JTextField();
    field.setFont(Theme.body(18f));
    styleField(field);
    return field;
  }

  static JTextArea area() {
    JTextArea area = new JTextArea(5, 20);
    area.setFont(Theme.body(18f));
    area.setLineWrap(true);
    area.setWrapStyleWord(true);
    styleField(area);
    return area;
  }

  static JPanel labeled(String name, JComponent field) {
    JPanel row = new JPanel(new BorderLayout(0, 4));
    row.setOpaque(false);
    JLabel label = new JLabel(name.toUpperCase());
    label.setFont(Theme.display(12f));
    label.setForeground(Theme.GOLD);
    label.setLabelFor(field);
    row.add(label, BorderLayout.NORTH);
    row.add(field, BorderLayout.CENTER);
    return row;
  }

  static JScrollPane scroll(JComponent view) {
    JScrollPane pane = new JScrollPane(view);
    pane.setBorder(null);
    pane.getViewport().setBackground(view.getBackground() == null ? Theme.INK : view.getBackground());
    pane.setOpaque(false);
    pane.getViewport().setOpaque(true);
    dress(pane.getVerticalScrollBar());
    dress(pane.getHorizontalScrollBar());
    pane.getVerticalScrollBar().setUnitIncrement(22);
    pane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    return pane;
  }

  private static void dress(JScrollBar bar) {
    bar.setUI(new BasicScrollBarUI() {
      @Override
      protected void configureScrollBarColors() {
        thumbColor = Theme.GOLD_DIM;
        trackColor = Theme.INK;
      }

      @Override
      protected JButton createDecreaseButton(int orientation) {
        return blank();
      }

      @Override
      protected JButton createIncreaseButton(int orientation) {
        return blank();
      }

      private JButton blank() {
        JButton button = new JButton();
        button.setPreferredSize(new Dimension(0, 0));
        return button;
      }
    });
    bar.setPreferredSize(new Dimension(10, 10));
    bar.setOpaque(false);
  }

  static String clip(FontMetrics fm, String text, int max) {
    if (text == null || text.isEmpty() || max <= 0) return "";
    if (fm.stringWidth(text) <= max) return text;
    String ellipsis = "…";
    int end = text.length();
    while (end > 1 && fm.stringWidth(text.substring(0, end) + ellipsis) > max) end--;
    return text.substring(0, Math.max(end, 1)) + ellipsis;
  }

  /** A gold-outlined button. {@code chosen} is the filled state used by the page tabs and the status grid. */
  static final class ChapelButton extends JButton {
    private boolean chosen;
    private boolean danger;

    ChapelButton(String text) {
      super(text);
      setFont(Theme.display(13f));
      setForeground(Theme.GOLD);
      setContentAreaFilled(false);
      setBorderPainted(false);
      setFocusPainted(false);
      setOpaque(false);
      setRolloverEnabled(true);
      setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
      setBorder(new EmptyBorder(8, 12, 8, 12));
      addMouseListener(new MouseAdapter() {
        @Override
        public void mouseEntered(MouseEvent e) {
          repaint();
        }

        @Override
        public void mouseExited(MouseEvent e) {
          repaint();
        }
      });
    }

    void setChosen(boolean chosen) {
      this.chosen = chosen;
      repaint();
    }

    void setDanger(boolean danger) {
      this.danger = danger;
      setForeground(danger ? Theme.ROSE : Theme.GOLD);
      repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      int w = Math.max(0, getWidth() - 1);
      int h = Math.max(0, getHeight() - 1);
      if (chosen || getModel().isPressed()) {
        g2.setColor(danger ? Theme.BLOOD : Theme.GOLD);
        g2.fillRect(0, 0, getWidth(), getHeight());
      } else if (getModel().isRollover() && isEnabled()) {
        g2.setColor(new Color(224, 196, 138, 30));
        g2.fillRect(0, 0, getWidth(), getHeight());
      }
      g2.setColor(!isEnabled() ? Theme.GOLD_DIM : chosen ? Theme.GOLD : danger ? Theme.BLOOD : Theme.GOLD);
      g2.drawRect(0, 0, w, h);
      if (isFocusOwner()) g2.drawRect(2, 2, Math.max(0, w - 4), Math.max(0, h - 4));
      g2.setFont(getFont());
      FontMetrics fm = g2.getFontMetrics();
      String text = getText();
      String shown = text;
      int limit = Math.max(8, getWidth() - 16);
      if (fm.stringWidth(shown) > limit) {
        while (shown.length() > 1 && fm.stringWidth(shown + "…") > limit) shown = shown.substring(0, shown.length() - 1);
        shown = shown + "…";
      }
      int x = Math.max(8, (getWidth() - fm.stringWidth(shown)) / 2);
      int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
      g2.setColor(!isEnabled() ? Theme.GOLD_DIM : chosen ? Theme.INK : getForeground());
      g2.setClip(4, 2, Math.max(1, getWidth() - 8), Math.max(1, getHeight() - 4));
      g2.drawString(shown, x, y);
      g2.dispose();
    }
  }

  /** Search box. The grey hint is drawn in {@code paint} so it stays visible while the field is focused and empty. */
  static final class HintField extends JTextField {
    private final String hint;

    HintField(String hint) {
      this.hint = hint;
      setFont(Theme.body(17f));
      styleField(this, true);
      addFocusListener(new FocusAdapter() {
        @Override
        public void focusGained(FocusEvent e) {
          repaint();
        }

        @Override
        public void focusLost(FocusEvent e) {
          repaint();
        }
      });
    }

    @Override
    public void paint(Graphics g) {
      super.paint(g);
      if (!getText().isEmpty()) return;
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      g2.setFont(getFont());
      g2.setColor(Theme.ASH);
      Insets in = getInsets();
      FontMetrics fm = g2.getFontMetrics();
      int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
      g2.drawString(hint, in.left, y);
      g2.dispose();
    }
  }
}
