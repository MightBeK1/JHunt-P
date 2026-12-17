package jhunt.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import jhunt.words.WordHit;

/**
 * Counts of Keyword.txt terms found in job descriptions and experience asks.
 * A row marked "from a listing" was jargon close to a keyword, then added to the file.
 */
final class WordbankPage extends JPanel {
  private final JPanel rows = new JPanel();
  private final JScrollPane scroll;

  WordbankPage() {
    setLayout(new BorderLayout(0, 8));
    setOpaque(false);
    setBorder(new EmptyBorder(18, 22, 18, 22));
    JLabel title = new JLabel("Word bank");
    title.setFont(Theme.displayBold(22f));
    title.setForeground(Theme.GOLD);
    JLabel hint = new JLabel("Counted each time a keyword appears in a job description or an experience ask.");
    hint.setFont(Theme.bodyItalic(18f));
    hint.setForeground(Theme.ASH);
    JPanel head = new JPanel(new BorderLayout());
    head.setOpaque(false);
    head.add(title, BorderLayout.NORTH);
    head.add(hint, BorderLayout.SOUTH);
    add(head, BorderLayout.NORTH);

    rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
    rows.setOpaque(false);
    scroll = Widgets.scroll(rows);
    scroll.setOpaque(false);
    scroll.getViewport().setOpaque(false);
    add(scroll, BorderLayout.CENTER);
  }

  void show(List<WordHit> hits) {
    rows.removeAll();
    if (hits.isEmpty()) {
      JLabel empty = new JLabel("Nothing counted yet. Paste a job listing and save it.");
      empty.setFont(Theme.bodyItalic(20f));
      empty.setForeground(Theme.ASH);
      empty.setBorder(new EmptyBorder(24, 0, 0, 0));
      rows.add(empty);
    } else {
      for (WordHit hit : hits) rows.add(row(hit));
    }
    rows.add(Box.createVerticalGlue());
    rows.revalidate();
    rows.repaint();
  }

  private static JPanel row(WordHit hit) {
    JPanel line = new JPanel(new FlowLayout(FlowLayout.LEFT, 18, 0));
    line.setOpaque(false);
    line.setAlignmentX(LEFT_ALIGNMENT);
    line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
    JLabel term = new JLabel(hit.term() + (hit.discovered() ? "    ·  from a listing" : ""));
    term.setFont(Theme.body(18f));
    term.setForeground(hit.discovered() ? Theme.GOLD : Theme.BONE);
    JLabel count = new JLabel(Integer.toString(hit.count()));
    count.setFont(Theme.body(18f));
    count.setForeground(Theme.GOLD);
    line.add(term);
    line.add(count);
    return line;
  }
}
