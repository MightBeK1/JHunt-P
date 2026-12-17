package jhunt.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import jhunt.model.Petition;

/**
 * The page where a job listing is pasted.
 *
 * <p>The big box is the application description. The smaller box is the
 * experience the listing asks for. Both are read by the word bank.
 */
final class ListingPage extends JPanel {
  private final JTextArea description = Widgets.area();
  private final JTextArea experience = Widgets.area();
  private final JLabel title = new JLabel("Listing");
  private final JLabel hint = new JLabel(" ");
  private String shownId = "";

  ListingPage(Runnable onSave) {
    setLayout(new BorderLayout(0, 12));
    setOpaque(false);
    setBorder(new EmptyBorder(18, 22, 18, 22));
    title.setFont(Theme.displayBold(22f));
    title.setForeground(Theme.GOLD);
    hint.setFont(Theme.body(16f));
    hint.setForeground(Theme.ASH);

    description.setRows(12);
    description.setFont(Theme.body(18f));
    experience.setRows(4);
    experience.setFont(Theme.body(18f));

    JPanel form = new JPanel(new BorderLayout(0, 10));
    form.setOpaque(false);
    form.add(Widgets.labeled("Application description  ·  paste the job listing", scroll(description)), BorderLayout.CENTER);
    form.add(Widgets.labeled("Experience asked", scroll(experience)), BorderLayout.SOUTH);

    JPanel head = new JPanel(new BorderLayout());
    head.setOpaque(false);
    head.add(title, BorderLayout.NORTH);
    head.add(hint, BorderLayout.SOUTH);
    add(head, BorderLayout.NORTH);
    add(form, BorderLayout.CENTER);

    Widgets.ChapelButton save = new Widgets.ChapelButton("Save listing");
    save.addActionListener(event -> onSave.run());
    JPanel actions = new JPanel(new GridBagLayout());
    actions.setOpaque(false);
    actions.add(save);
    add(actions, BorderLayout.SOUTH);
    clear();
  }

  String description() {
    return description.getText();
  }

  String experience() {
    return experience.getText();
  }

  /** Load the listing for this application. The same id keeps unsaved typing. */
  void show(Petition petition) {
    if (petition == null) {
      clear();
      return;
    }
    if (petition.id().equals(shownId)) {
      title.setText(petition.company().isBlank() ? "Listing" : petition.company());
      return;
    }
    shownId = petition.id();
    description.setText(petition.description());
    experience.setText(petition.experience());
    title.setText(petition.company().isBlank() ? "New listing" : petition.company());
    hint.setText("Paste the job description below. It is stored as this application's description.");
  }

  void clear() {
    shownId = "";
    description.setText("");
    experience.setText("");
    title.setText("Listing");
    hint.setText("Choose an application on the ledger, or start one, then paste its listing here.");
  }

  private static JScrollPane scroll(JTextArea area) {
    JScrollPane pane = Widgets.scroll(area);
    pane.setPreferredSize(new Dimension(200, area.getRows() == 12 ? 220 : 110));
    pane.getViewport().setBackground(Theme.FIELD);
    return pane;
  }
}
