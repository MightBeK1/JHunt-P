package jhunt.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.function.Supplier;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import jhunt.letter.LetterWriter;
import jhunt.model.Petition;

/**
 * Asks whether this application wants a cover letter, and writes one when it does.
 *
 * <p>The letter is drawn from the job description, the experience the listing
 * asks for, and the CV. It only claims work the CV already records. The text
 * can be edited, copied, exported, and saved with the application.
 */
final class CoverPage extends JPanel {
  private final JLabel title = new JLabel("Cover letter");
  private final JLabel hint = new JLabel(" ");
  private final JLabel message = new JLabel(" ");
  private final JTextArea letter = Widgets.area();
  private final CardLayout cards = new CardLayout();
  private final JPanel stage = new JPanel(cards);
  private final Runnable onSave;

  private Supplier<String> company = () -> "";
  private Supplier<String> role = () -> "";
  private Supplier<String> location = () -> "";
  private Supplier<String> contact = () -> "";
  private Supplier<String> description = () -> "";
  private Supplier<String> requirements = () -> "";
  private Supplier<String> cv = () -> "";

  private String boundId = "";
  private String choice = "";
  private String generated = "";
  private boolean dirty;
  private boolean suppress;
  private boolean rewriteArmed;

  CoverPage(Runnable onSave) {
    this.onSave = onSave;
    setLayout(new BorderLayout(0, 12));
    setOpaque(false);
    setBorder(new EmptyBorder(18, 22, 18, 22));
    title.setFont(Theme.displayBold(22f));
    title.setForeground(Theme.GOLD);
    hint.setFont(Theme.body(16f));
    hint.setForeground(Theme.ASH);
    message.setFont(Theme.body(16f));
    message.setForeground(Theme.GOLD_DIM);

    letter.setRows(14);
    letter.setFont(Theme.body(18f));
    letter.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
      @Override
      public void insertUpdate(javax.swing.event.DocumentEvent e) {
        edited();
      }

      @Override
      public void removeUpdate(javax.swing.event.DocumentEvent e) {
        edited();
      }

      @Override
      public void changedUpdate(javax.swing.event.DocumentEvent e) {
        edited();
      }
    });

    stage.setOpaque(false);
    JPanel empty = new JPanel();
    empty.setOpaque(false);
    stage.add(empty, "empty");
    stage.add(askCard(), "ask");
    stage.add(declinedCard(), "no");
    stage.add(letterCard(), "yes");

    JPanel head = new JPanel(new BorderLayout());
    head.setOpaque(false);
    head.add(title, BorderLayout.NORTH);
    head.add(hint, BorderLayout.SOUTH);
    add(head, BorderLayout.NORTH);
    add(stage, BorderLayout.CENTER);
    add(message, BorderLayout.SOUTH);
    clear();
  }

  void sources(
      Supplier<String> company, Supplier<String> role, Supplier<String> location, Supplier<String> contact,
      Supplier<String> description, Supplier<String> requirements, Supplier<String> cv) {
    this.company = company;
    this.role = role;
    this.location = location;
    this.contact = contact;
    this.description = description;
    this.requirements = requirements;
    this.cv = cv;
  }

  String boundId() {
    return boundId;
  }

  String choice() {
    return choice;
  }

  String letter() {
    return letter.getText();
  }

  boolean dirty() {
    return dirty;
  }

  /** The letter now on screen is the one stored with the application. */
  void kept() {
    boolean was = dirty;
    dirty = false;
    generated = letter.getText();
    rewriteArmed = false;
    if (!was) return;
    if ("no".equals(choice)) say("Noted. No cover letter will be written for this application.", Theme.GOLD);
    else if ("yes".equals(choice)) say("Letter kept with this application.", Theme.GOLD);
  }

  /** Load another application's answer. The same id keeps unsaved typing. */
  void show(Petition petition) {
    if (petition == null) {
      clear();
      return;
    }
    retitle();
    if (petition.id().equals(boundId)) return;
    boundId = petition.id();
    choice = petition.coverChoice();
    generated = petition.coverLetter();
    rewriteArmed = false;
    dirty = false;
    suppress = true;
    letter.setText(petition.coverLetter());
    letter.setCaretPosition(0);
    suppress = false;
    showChoice();
    say(" ", Theme.GOLD_DIM);
  }

  /** Drop unsaved typing and load the stored answer again. */
  void reload(Petition petition) {
    boundId = "";
    show(petition);
  }

  void clear() {
    boundId = "";
    choice = "";
    generated = "";
    dirty = false;
    rewriteArmed = false;
    suppress = true;
    letter.setText("");
    suppress = false;
    title.setText("Cover letter");
    hint.setText("Choose an application on the ledger, or start one, then say whether it asks for a letter.");
    cards.show(stage, "empty");
    say(" ", Theme.GOLD_DIM);
  }

  void say(String line, java.awt.Color color) {
    message.setForeground(color);
    message.setText(line);
  }

  private void retitle() {
    String firm = company.get().strip();
    title.setText(firm.isBlank() ? "Cover letter" : firm);
  }

  private void showChoice() {
    switch (choice) {
      case "no" -> {
        cards.show(stage, "no");
        hint.setText("This application is not asking for a cover letter.");
      }
      case "yes" -> {
        cards.show(stage, "yes");
        hint.setText("Written from the listing, the experience asked, and the CV. Edit it, then save.");
      }
      default -> {
        cards.show(stage, "ask");
        hint.setText("Answer for the application that is open.");
      }
    }
  }

  private void chooseYes() {
    choice = "yes";
    dirty = true;
    showChoice();
    if (letter.getText().isBlank()) writeLetter(true);
    else say("A letter is already here. Write again to draft a new one.", Theme.ASH);
  }

  private void chooseNo() {
    choice = "no";
    dirty = true;
    showChoice();
    say("Save the answer so it stays with this application.", Theme.GOLD_DIM);
  }

  private void askAgain() {
    choice = "";
    dirty = true;
    showChoice();
    say(" ", Theme.GOLD_DIM);
  }

  private void writeLetter(boolean replace) {
    String problem = LetterWriter.problem(company.get(), role.get(), description.get(), requirements.get(), cv.get());
    if (!problem.isEmpty()) {
      say(problem, Theme.ROSE);
      return;
    }
    if (replace && !letter.getText().equals(generated)) {
      if (!rewriteArmed) {
        rewriteArmed = true;
        say("This replaces the letter you edited. Press Write again to replace it.", Theme.ROSE);
        return;
      }
    }
    rewriteArmed = false;
    String written = LetterWriter.write(
        company.get(), role.get(), location.get(), contact.get(),
        description.get(), requirements.get(), cv.get());
    suppress = true;
    letter.setText(written);
    letter.setCaretPosition(0);
    suppress = false;
    generated = written;
    dirty = true;
    say("Read it through, then save it with this application.", Theme.GOLD);
  }

  private void copy() {
    String body = letter.getText().strip();
    if (body.isEmpty()) {
      say("There is no letter to copy.", Theme.ROSE);
      return;
    }
    Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(body), null);
    say("Copied. Paste it into the application.", Theme.GOLD);
  }

  private void export() {
    String body = letter.getText().strip();
    if (body.isEmpty()) {
      say("There is no letter to export.", Theme.ROSE);
      return;
    }
    JFileChooser chooser = new JFileChooser();
    chooser.setDialogTitle("Export cover letter");
    chooser.setFileFilter(new FileNameExtensionFilter("Text", "txt"));
    chooser.setSelectedFile(new File(fileName()));
    if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
    File file = chooser.getSelectedFile();
    if (!file.getName().toLowerCase().endsWith(".txt")) file = new File(file.getParentFile(), file.getName() + ".txt");
    try {
      Files.writeString(file.toPath(), body + "\n", StandardCharsets.UTF_8);
      say("Exported. That file can be handed in.", Theme.GOLD);
    } catch (Exception ex) {
      say("The letter could not be written to that file.", Theme.ROSE);
    }
  }

  private String fileName() {
    String base = (company.get() + " " + role.get()).strip().replaceAll("[\\\\/:*?\"<>|]", "").strip();
    if (base.isEmpty()) base = "cover-letter";
    return base + " cover letter.txt";
  }

  private void edited() {
    if (suppress) return;
    dirty = true;
    rewriteArmed = false;
    say("Unsaved", Theme.GOLD_DIM);
  }

  private JPanel askCard() {
    JPanel card = new JPanel(new BorderLayout());
    card.setOpaque(false);
    JPanel body = new JPanel();
    body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
    body.setOpaque(false);
    JLabel question = new JLabel("Does this application ask for a cover letter?");
    question.setFont(Theme.body(16f));
    question.setForeground(Theme.BONE);
    question.setAlignmentX(LEFT_ALIGNMENT);
    JLabel explain = new JLabel("Yes writes it from the listing, the requirements, and the CV.");
    explain.setFont(Theme.bodyItalic(16f));
    explain.setForeground(Theme.ASH);
    explain.setAlignmentX(LEFT_ALIGNMENT);
    Widgets.ChapelButton yes = new Widgets.ChapelButton("Yes");
    Widgets.ChapelButton no = new Widgets.ChapelButton("No");
    yes.addActionListener(event -> chooseYes());
    no.addActionListener(event -> chooseNo());
    JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    buttons.setOpaque(false);
    buttons.setAlignmentX(LEFT_ALIGNMENT);
    buttons.add(yes);
    buttons.add(no);
    body.add(question);
    body.add(Box.createVerticalStrut(6));
    body.add(explain);
    body.add(Box.createVerticalStrut(16));
    body.add(buttons);
    card.add(body, BorderLayout.NORTH);
    return card;
  }

  private JPanel declinedCard() {
    JPanel card = new JPanel(new BorderLayout());
    card.setOpaque(false);
    JPanel body = new JPanel();
    body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
    body.setOpaque(false);
    JLabel line = new JLabel("No cover letter is needed for this application.");
    line.setFont(Theme.body(16f));
    line.setForeground(Theme.BONE);
    line.setAlignmentX(LEFT_ALIGNMENT);
    Widgets.ChapelButton save = new Widgets.ChapelButton("Save answer");
    Widgets.ChapelButton change = new Widgets.ChapelButton("Ask again");
    save.addActionListener(event -> onSave.run());
    change.addActionListener(event -> askAgain());
    JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    buttons.setOpaque(false);
    buttons.setAlignmentX(LEFT_ALIGNMENT);
    buttons.add(save);
    buttons.add(change);
    body.add(line);
    body.add(Box.createVerticalStrut(16));
    body.add(buttons);
    card.add(body, BorderLayout.NORTH);
    return card;
  }

  private JPanel letterCard() {
    JPanel card = new JPanel(new BorderLayout(0, 10));
    card.setOpaque(false);
    JScrollPane scroll = Widgets.scroll(letter);
    scroll.getViewport().setBackground(Theme.FIELD);
    card.add(scroll, BorderLayout.CENTER);
    Widgets.ChapelButton again = new Widgets.ChapelButton("Write again");
    Widgets.ChapelButton copy = new Widgets.ChapelButton("Copy");
    Widgets.ChapelButton export = new Widgets.ChapelButton("Export");
    Widgets.ChapelButton save = new Widgets.ChapelButton("Save letter");
    Widgets.ChapelButton change = new Widgets.ChapelButton("Ask again");
    again.addActionListener(event -> writeLetter(true));
    copy.addActionListener(event -> copy());
    export.addActionListener(event -> export());
    save.addActionListener(event -> onSave.run());
    change.addActionListener(event -> askAgain());
    JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    buttons.setOpaque(false);
    buttons.add(again);
    buttons.add(copy);
    buttons.add(export);
    buttons.add(save);
    buttons.add(change);
    card.add(buttons, BorderLayout.SOUTH);
    return card;
  }
}
