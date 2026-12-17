package jhunt.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import jhunt.model.Petition;

/**
 * Renders the main ledger list as a scrollable stack of application cards.
 * When the list is empty, it swaps in a quiet placeholder portrait and message.
 */
final class Board extends JPanel {
  private final JPanel list = new LedgerList();
  private final JScrollPane scroll;
  private String selectedId;

  Board(java.util.function.Consumer<String> onPick) {
    setLayout(new BorderLayout());
    setOpaque(false);
    list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
    list.setOpaque(false);
    list.setBorder(new EmptyBorder(16, 18, 24, 18));
    scroll = Widgets.scroll(list);
    scroll.setOpaque(false);
    scroll.getViewport().setOpaque(false);
    scroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
    add(scroll, BorderLayout.CENTER);
    this.onPick = onPick;
  }

  private final java.util.function.Consumer<String> onPick;

  /**
   * Rebuilds the visible cards from the current ledger data and restores the
   * previous scroll offset so a save does not unexpectedly jump the user back to
   * the top of the list.
   */
  void show(List<Petition> items, String selectedId, String emptyMessage) {
    this.selectedId = selectedId;
    int pos = scroll.getVerticalScrollBar().getValue();
    list.removeAll();
    if (items.isEmpty()) {
      JPanel quiet = new JPanel();
      quiet.setLayout(new BoxLayout(quiet, BoxLayout.Y_AXIS));
      quiet.setOpaque(false);
      quiet.setAlignmentX(LEFT_ALIGNMENT);
      ChapelArt.Portrait portrait = new ChapelArt.Portrait();
      portrait.setAlignmentX(LEFT_ALIGNMENT);
      JLabel empty = new JLabel(emptyMessage);
      empty.setFont(Theme.bodyItalic(22f));
      empty.setForeground(Theme.ASH);
      empty.setAlignmentX(LEFT_ALIGNMENT);
      empty.setBorder(new EmptyBorder(14, 4, 0, 0));
      quiet.add(portrait);
      quiet.add(Box.createVerticalStrut(8));
      quiet.add(empty);
      list.add(quiet);
    } else {
      for (int n = 0; n < items.size(); n++) {
        Petition petition = items.get(n);
        PetitionCard card = new PetitionCard(petition, () -> onPick.accept(petition.id()));
        card.setSelected(petition.id().equals(selectedId));
        list.add(card);
        list.add(Box.createVerticalStrut(10));
      }
    }
    list.add(Box.createVerticalGlue());
    list.revalidate();
    list.repaint();
    SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar().setValue(pos));
  }

  /**
   * Highlights the selected application without rebuilding the whole list.
   */
  void highlight(String id) {
    selectedId = id;
    for (var component : list.getComponents()) {
      if (component instanceof PetitionCard card) card.setSelected(id != null && id.equals(card.id()));
    }
  }

  /**
   * A custom scrollable panel that draws a faint ledger grid behind the cards and
   * keeps the list width aligned with the app window.
   */
  private static final class LedgerList extends JPanel implements Scrollable {
    @Override
    protected void paintComponent(Graphics g) {
      super.paintComponent(g);
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setColor(new java.awt.Color(224, 196, 138, 12));
      for (int x = 0; x < getWidth(); x += 92) g2.drawLine(x, 0, x, getHeight());
      g2.dispose();
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
      return new Dimension(480, 420);
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
      return 24;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
      return Math.max(24, visibleRect.height - 40);
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
      return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
      return false;
    }
  }
}
