package jhunt.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Upload or paste a CV. The ledger stays sealed at 40 applications until this
 * text is changed and saved. Loading a file is the update; typing after that
 * is the edit.
 */
final class CvPage extends JPanel {
  private final JTextArea text = Widgets.area();
  private final JLabel message = new JLabel(" ");
  private String baseline = "";
  private boolean uploaded;

  CvPage(Runnable onSave) {
    setLayout(new BorderLayout(0, 12));
    setOpaque(false);
    setBorder(new EmptyBorder(18, 22, 18, 22));
    JLabel title = new JLabel("CV");
    title.setFont(Theme.displayBold(22f));
    title.setForeground(Theme.GOLD);
    JLabel hint = new JLabel("Paste the CV, or upload a text file. Then edit it and save.");
    hint.setFont(Theme.bodyItalic(18f));
    hint.setForeground(Theme.ASH);
    message.setFont(Theme.body(16f));
    message.setForeground(Theme.GOLD_DIM);

    text.setRows(16);
    text.setFont(Theme.body(18f));
    text.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
      @Override
      public void insertUpdate(javax.swing.event.DocumentEvent e) {
        noteChange();
      }

      @Override
      public void removeUpdate(javax.swing.event.DocumentEvent e) {
        noteChange();
      }

      @Override
      public void changedUpdate(javax.swing.event.DocumentEvent e) {
        noteChange();
      }
    });

    JPanel head = new JPanel(new BorderLayout());
    head.setOpaque(false);
    head.add(title, BorderLayout.NORTH);
    head.add(hint, BorderLayout.SOUTH);
    add(head, BorderLayout.NORTH);

    JScrollPane scroll = Widgets.scroll(text);
    scroll.getViewport().setBackground(Theme.FIELD);
    add(scroll, BorderLayout.CENTER);

    Widgets.ChapelButton upload = new Widgets.ChapelButton("Upload");
    Widgets.ChapelButton save = new Widgets.ChapelButton("Save CV");
    upload.addActionListener(event -> upload());
    save.addActionListener(event -> onSave.run());
    JPanel actions = new JPanel(new BorderLayout());
    actions.setOpaque(false);
    JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    buttons.setOpaque(false);
    buttons.add(upload);
    buttons.add(save);
    actions.add(buttons, BorderLayout.WEST);
    actions.add(message, BorderLayout.SOUTH);
    add(actions, BorderLayout.SOUTH);
  }

  void load(String cv) {
    baseline = cv == null ? "" : cv;
    uploaded = false;
    text.setText(baseline);
    text.setCaretPosition(0);
    say(" ", Theme.GOLD_DIM);
  }

  String text() {
    return text.getText();
  }

  /** True when the user changed the text after the last load or upload. */
  boolean edited() {
    return !text.getText().equals(baseline);
  }

  boolean uploadedWithoutEdit() {
    return uploaded && !edited();
  }

  void saved() {
    baseline = text.getText();
    uploaded = false;
    say("CV kept.", Theme.GOLD);
  }

  void say(String line, java.awt.Color color) {
    message.setForeground(color);
    message.setText(line);
  }

  private void noteChange() {
    if (text.getText().equals(baseline)) return;
    say(uploaded ? "Edited. Save to keep it." : "Unsaved", Theme.GOLD_DIM);
  }

  private void upload() {
    JFileChooser chooser = new JFileChooser();
    chooser.setDialogTitle("Upload CV");
    chooser.setFileFilter(new FileNameExtensionFilter("Text CV", "txt", "md", "text"));
    if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
    try {
      String body = Files.readString(chooser.getSelectedFile().toPath(), StandardCharsets.UTF_8);
      text.setText(body);
      // The upload is the update. The baseline is this file, so Save waits for an edit.
      baseline = body;
      uploaded = true;
      say("File loaded. Edit the text, then save.", Theme.ASH);
    } catch (Exception ex) {
      say("That file could not be read as text.", Theme.ROSE);
    }
  }
}
