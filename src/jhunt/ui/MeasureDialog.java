package jhunt.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.List;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import jhunt.words.CvMatch;
import jhunt.words.Dictionary;

/**
 * Asks for the job requirements when an application is handed in, then says
 * how the saved CV compares. Green is 80% or more, orange is 50% or more,
 * and red is anything below that. The missing terms are listed under the verdict.
 */
final class MeasureDialog extends JDialog {
  private final JTextArea requirements = Widgets.area();
  private final JLabel verdict = new JLabel(" ");
  private final JLabel percent = new JLabel(" ");
  private final JTextArea missing = Widgets.area();
  private final Dictionary dictionary;
  private final String cv;

  private MeasureDialog(Window owner, String cv, String seeded, Dictionary dictionary) {
    super(owner, "The measure", ModalityType.APPLICATION_MODAL);
    this.cv = cv == null ? "" : cv;
    this.dictionary = dictionary;
    setDefaultCloseOperation(DISPOSE_ON_CLOSE);
    JPanel root = new JPanel(new BorderLayout(0, 12));
    root.setBackground(Theme.INK);
    root.setBorder(new CompoundBorder(new LineBorder(Theme.GOLD, 1), new EmptyBorder(16, 18, 16, 18)));

    JLabel title = new JLabel("The measure");
    title.setFont(Theme.displayBold(22f));
    title.setForeground(Theme.GOLD);
    JLabel hint = new JLabel("Paste the job requirements. They are compared with the CV.");
    hint.setFont(Theme.bodyItalic(16f));
    hint.setForeground(Theme.ASH);
    JPanel head = new JPanel(new BorderLayout());
    head.setOpaque(false);
    head.add(title, BorderLayout.NORTH);
    head.add(hint, BorderLayout.SOUTH);
    root.add(head, BorderLayout.NORTH);

    requirements.setRows(7);
    requirements.setFont(Theme.body(17f));
    requirements.setText(seeded == null ? "" : seeded);
    JScrollPane ask = Widgets.scroll(requirements);
    ask.setPreferredSize(new Dimension(460, 150));
    ask.getViewport().setBackground(Theme.FIELD);

    missing.setRows(5);
    missing.setFont(Theme.body(16f));
    missing.setEditable(false);
    JScrollPane gap = Widgets.scroll(missing);
    gap.setPreferredSize(new Dimension(460, 110));
    gap.getViewport().setBackground(Theme.FIELD);

    percent.setFont(Theme.body(28f));
    percent.setForeground(Theme.GOLD);
    verdict.setFont(Theme.display(14f));
    verdict.setForeground(Theme.ASH);
    JPanel score = new JPanel(new BorderLayout());
    score.setOpaque(false);
    score.add(percent, BorderLayout.NORTH);
    score.add(verdict, BorderLayout.SOUTH);

    JPanel body = new JPanel(new BorderLayout(0, 10));
    body.setOpaque(false);
    body.add(Widgets.labeled("Job requirements", ask), BorderLayout.NORTH);
    body.add(score, BorderLayout.CENTER);
    body.add(gap, BorderLayout.SOUTH);
    root.add(body, BorderLayout.CENTER);

    Widgets.ChapelButton measure = new Widgets.ChapelButton("Measure");
    Widgets.ChapelButton close = new Widgets.ChapelButton("Close");
    measure.addActionListener(event -> show(dictionary.measure(requirements.getText(), this.cv)));
    close.addActionListener(event -> dispose());
    JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    actions.setOpaque(false);
    actions.add(measure);
    actions.add(close);
    root.add(actions, BorderLayout.SOUTH);

    setContentPane(root);
    pack();
    setMinimumSize(getSize());
    setLocationRelativeTo(owner);
    if (seeded != null && !seeded.isBlank()) show(dictionary.measure(seeded, this.cv));
  }

  /** Opens the measure over the window. The application is already saved. */
  static void open(Window owner, String cv, String requirements, Dictionary dictionary) {
    MeasureDialog dialog = new MeasureDialog(owner, cv, requirements, dictionary);
    dialog.setVisible(true);
  }

  /** A non-blocking copy, so a screenshot can show the verdict. */
  static MeasureDialog preview(Window owner, String cv, String requirements, Dictionary dictionary) {
    MeasureDialog dialog = new MeasureDialog(owner, cv, requirements, dictionary);
    dialog.setModal(false);
    dialog.setVisible(true);
    return dialog;
  }

  private void show(CvMatch match) {
    if (match.requirementsEmpty()) {
      percent.setText(" ");
      percent.setForeground(Theme.ASH);
      verdict.setText("Paste the job requirements, then measure.");
      verdict.setForeground(Theme.ASH);
      missing.setText("");
      return;
    }
    Color tone = tone(match.percent());
    percent.setForeground(tone);
    percent.setText(match.percent() + "%");
    verdict.setForeground(tone);
    verdict.setText(switch (band(match.percent())) {
      case 2 -> "The CV matches these requirements.";
      case 1 -> "The CV matches in part.";
      default -> "The CV falls short of these requirements.";
    });
    if (cv.isBlank()) {
      missing.setText("No CV is saved yet.\n\nMissing\n" + join(match.missing()));
      return;
    }
    missing.setText(match.missing().isEmpty() ? "Nothing is missing." : "Missing\n" + join(match.missing()));
    missing.setCaretPosition(0);
  }

  /** 2 green, 1 orange, 0 red. */
  static int band(int percent) {
    if (percent >= 80) return 2;
    if (percent >= 50) return 1;
    return 0;
  }

  private static Color tone(int percent) {
    return switch (band(percent)) {
      case 2 -> new Color(0x8fd9a8);
      case 1 -> new Color(0xe0a15a);
      default -> new Color(0xe07a7a);
    };
  }

  private static String join(List<String> terms) {
    StringBuilder out = new StringBuilder();
    int shown = Math.min(terms.size(), 24);
    for (int i = 0; i < shown; i++) {
      if (i > 0) out.append('\n');
      out.append(terms.get(i));
    }
    if (terms.size() > shown) out.append("\nand ").append(terms.size() - shown).append(" more");
    return out.toString();
  }
}
