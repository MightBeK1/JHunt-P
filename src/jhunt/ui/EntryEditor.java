package jhunt.ui;

import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.net.URI;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;
import jhunt.model.Petition;
import jhunt.model.Status;

/**
 * The form on the right of the ledger.
 *
 * <p>Company and role are required. Saving also stores whatever is currently
 * typed on the Listing page, so the description and the experience ask travel
 * with the application. A dirty form is saved before another application is opened.
 */
final class EntryEditor extends JPanel {
  private final JTextField company = Widgets.text();
  private final JTextField role = Widgets.text();
  private final JTextField location = Widgets.text();
  private final JTextField applied = Widgets.text();
  private final JTextField salary = Widgets.text();
  private final JTextField url = Widgets.text();
  private final JTextField contact = Widgets.text();
  private final JTextField next = Widgets.text();
  private final JTextArea notes = Widgets.area();
  private final Widgets.ChapelButton[] statusButtons = new Widgets.ChapelButton[Status.values().length];
  private final JLabel message = new JLabel(" ");
  private final JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
  private final Widgets.ChapelButton save = new Widgets.ChapelButton("Save");
  private final Widgets.ChapelButton discard = new Widgets.ChapelButton("Discard");
  private final Widgets.ChapelButton remove = new Widgets.ChapelButton("Remove");
  private final JPanel stack = new JPanel(new java.awt.CardLayout());

  private Petition current;
  private Status status = Status.APPLIED;
  private boolean suppress;
  private boolean dirty;
  private boolean persisted;
  private boolean confirming;
  private Consumer<Petition> onSave = p -> {};
  private Runnable onRemove = () -> {};
  private Runnable onDiscarded = () -> {};
  private Supplier<String> listingDescription = () -> "";
  private Supplier<String> listingExperience = () -> "";
  private Supplier<String> coverChoice = () -> "";
  private Supplier<String> coverLetter = () -> "";
  private Runnable onReverted = () -> {};

  EntryEditor() {
    setLayout(new BorderLayout());
    setOpaque(false);
    setBorder(new EmptyBorder(14, 16, 16, 16));

    JPanel heading = new JPanel(new BorderLayout(0, 8));
    heading.setOpaque(false);
    heading.setBorder(new EmptyBorder(0, 0, 14, 0));
    JLabel title = new JLabel("The entry");
    title.setFont(Theme.displayBold(22f));
    title.setForeground(Theme.GOLD);
    JPanel rule = new JPanel();
    rule.setBackground(Theme.GOLD);
    rule.setPreferredSize(new java.awt.Dimension(36, 1));
    JPanel titleCol = new JPanel();
    titleCol.setLayout(new javax.swing.BoxLayout(titleCol, javax.swing.BoxLayout.Y_AXIS));
    titleCol.setOpaque(false);
    title.setAlignmentX(LEFT_ALIGNMENT);
    rule.setAlignmentX(LEFT_ALIGNMENT);
    rule.setMaximumSize(new java.awt.Dimension(36, 1));
    titleCol.add(title);
    titleCol.add(Box.createVerticalStrut(8));
    titleCol.add(rule);
    heading.add(new ChapelArt.Banner(), BorderLayout.NORTH);
    heading.add(titleCol, BorderLayout.SOUTH);
    add(heading, BorderLayout.NORTH);

    JPanel form = new JPanel(new GridBagLayout());
    form.setOpaque(false);
    form.setBorder(new EmptyBorder(4, 0, 8, 8));
    GridBagConstraints gc = new GridBagConstraints();
    gc.gridx = 0;
    gc.weightx = 1;
    gc.fill = GridBagConstraints.HORIZONTAL;
    gc.anchor = GridBagConstraints.NORTHWEST;
    gc.insets = new Insets(0, 0, 8, 0);
    int row = 0;
    addRow(form, gc, row++, Widgets.labeled("Status", statusGrid()));
    addRow(form, gc, row++, Widgets.labeled("Company", company));
    addRow(form, gc, row++, Widgets.labeled("Role", role));
    addRow(form, gc, row++, Widgets.labeled("Location", location));
    addRow(form, gc, row++, Widgets.labeled("Applied  ·  YYYY-MM-DD", applied));
    addRow(form, gc, row++, Widgets.labeled("Pay", salary));
    addRow(form, gc, row++, Widgets.labeled("Link", linkRow()));
    addRow(form, gc, row++, Widgets.labeled("Contact", contact));
    addRow(form, gc, row++, Widgets.labeled("Next step", next));
    JScrollPane notesScroll = Widgets.scroll(notes);
    notesScroll.setPreferredSize(new java.awt.Dimension(200, 140));
    notesScroll.getViewport().setBackground(Theme.FIELD);
    addRow(form, gc, row++, Widgets.labeled("Notes", notesScroll));
    gc.gridy = row;
    gc.weighty = 1;
    gc.fill = GridBagConstraints.BOTH;
    form.add(Box.createVerticalGlue(), gc);

    JPanel empty = new JPanel(new GridBagLayout());
    empty.setOpaque(false);
    JLabel quiet = new JLabel("Select an application, or begin one.");
    quiet.setFont(Theme.bodyItalic(20f));
    quiet.setForeground(Theme.ASH);
    empty.add(quiet);

    JScrollPane formScroll = Widgets.scroll(form);
    formScroll.setOpaque(false);
    formScroll.getViewport().setOpaque(false);
    formScroll.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
    stack.setOpaque(false);
    stack.add(empty, "empty");
    stack.add(formScroll, "form");
    add(stack, BorderLayout.CENTER);

    message.setFont(Theme.body(16f));
    message.setForeground(Theme.GOLD_DIM);
    message.setBorder(new EmptyBorder(8, 0, 8, 0));
    remove.setDanger(true);
    discard.setVisible(false);
    remove.setVisible(false);
    actions.setOpaque(false);
    actions.add(save);
    actions.add(discard);
    actions.add(remove);
    JPanel south = new JPanel(new BorderLayout());
    south.setOpaque(false);
    south.add(message, BorderLayout.NORTH);
    south.add(actions, BorderLayout.SOUTH);
    add(south, BorderLayout.SOUTH);

    watch(company);
    watch(role);
    watch(location);
    watch(applied);
    watch(salary);
    watch(url);
    watch(contact);
    watch(next);
    watch(notes);
    save.addActionListener(e -> commit());
    discard.addActionListener(e -> discard());
    remove.addActionListener(e -> remove());
    showEmpty();
  }

  void onSave(Consumer<Petition> onSave) {
    this.onSave = onSave;
  }

  void onRemove(Runnable onRemove) {
    this.onRemove = onRemove;
  }

  void onDiscarded(Runnable onDiscarded) {
    this.onDiscarded = onDiscarded;
  }

  /** The listing page feeds these in when the application is saved. */
  void setListing(Supplier<String> description, Supplier<String> experience) {
    this.listingDescription = description;
    this.listingExperience = experience;
  }

  /** The cover-letter page feeds these in when the application is saved. */
  void setCover(Supplier<String> choice, Supplier<String> letter) {
    this.coverChoice = choice;
    this.coverLetter = letter;
  }

  void onReverted(Runnable onReverted) {
    this.onReverted = onReverted;
  }

  String companyText() {
    return company.getText().strip();
  }

  String roleText() {
    return role.getText().strip();
  }

  String locationText() {
    return location.getText().strip();
  }

  String contactText() {
    return contact.getText().strip();
  }

  /** True when the open application has the company and role a save requires. */
  boolean named() {
    return current != null && ready();
  }

  /** Saves the open application, including the pasted listing. */
  void saveNow() {
    commit();
  }

  String currentId() {
    return current == null ? null : current.id();
  }

  /** Save first if the form has edits. Returns false when company or role is still blank. */
  boolean tryLeave() {
    if (!dirty) return true;
    if (ready()) {
      commit();
      return !dirty;
    }
    say("Add a company and a role, or discard this entry.", Theme.ROSE);
    discard.setVisible(true);
    return false;
  }

  void editNew(Petition draft) {
    show(draft, false);
    company.requestFocusInWindow();
  }

  void load(Petition petition) {
    show(petition, true);
  }

  private void show(Petition petition, boolean alreadyKept) {
    current = petition;
    persisted = alreadyKept;
    fill();
    ((java.awt.CardLayout) stack.getLayout()).show(stack, "form");
    actions.setVisible(true);
    remove.setVisible(alreadyKept);
  }

  void showEmpty() {
    current = null;
    dirty = false;
    persisted = false;
    ((java.awt.CardLayout) stack.getLayout()).show(stack, "empty");
    actions.setVisible(false);
    message.setText(" ");
  }

  void saved(Petition stored) {
    current = stored;
    persisted = true;
    dirty = false;
    discard.setVisible(false);
    remove.setVisible(true);
    confirming = false;
    remove.setText("Remove");
    say("Kept.", Theme.GOLD);
  }

  Petition currentDraft() {
    return current;
  }

  private void fill() {
    suppress = true;
    company.setText(current.company());
    role.setText(current.role());
    location.setText(current.location());
    applied.setText(current.applied());
    salary.setText(current.salary());
    url.setText(current.url());
    contact.setText(current.contact());
    next.setText(current.next());
    notes.setText(current.notes());
    choose(current.status());
    suppress = false;
    dirty = false;
    confirming = false;
    remove.setText("Remove");
    discard.setVisible(false);
    message.setText(" ");
  }

  /** Builds the petition from the form plus the listing page, then hands it to the window. */
  private void commit() {
    if (current == null) return;
    if (!ready()) {
      say("Add a company and a role.", Theme.ROSE);
      return;
    }
    Petition draft = new Petition(
        current.id(),
        company.getText(),
        role.getText(),
        location.getText(),
        status,
        applied.getText(),
        salary.getText(),
        url.getText(),
        contact.getText(),
        next.getText(),
        notes.getText(),
        listingDescription.get(),
        listingExperience.get(),
        coverChoice.get(),
        coverLetter.get(),
        current.updated());
    onSave.accept(draft);
  }

  private boolean ready() {
    return !company.getText().isBlank() && !role.getText().isBlank();
  }

  private void discard() {
    dirty = false;
    confirming = false;
    if (!persisted) {
      showEmpty();
      onDiscarded.run();
      return;
    }
    fill();
    onReverted.run();
    say("Restored.", Theme.ASH);
  }

  private void remove() {
    if (!confirming) {
      confirming = true;
      remove.setText("Confirm remove");
      say("This takes the application out of the ledger.", Theme.ROSE);
      return;
    }
    onRemove.run();
  }

  private void edited() {
    if (suppress) return;
    dirty = true;
    confirming = false;
    remove.setText("Remove");
    discard.setVisible(true);
    say("Unsaved", Theme.GOLD_DIM);
  }

  private void choose(Status nextStatus) {
    status = nextStatus;
    Status[] values = Status.values();
    for (int i = 0; i < values.length; i++) statusButtons[i].setChosen(values[i] == nextStatus);
  }

  private JPanel statusGrid() {
    JPanel grid = new JPanel(new GridLayout(2, 3, 6, 6));
    grid.setOpaque(false);
    Status[] values = Status.values();
    for (int i = 0; i < values.length; i++) {
      Status value = values[i];
      Widgets.ChapelButton button = new Widgets.ChapelButton(value.label());
      button.setFont(Theme.display(11f));
      button.setBorder(new EmptyBorder(6, 4, 6, 4));
      statusButtons[i] = button;
      button.addActionListener(e -> {
        choose(value);
        edited();
      });
      grid.add(button);
    }
    return grid;
  }

  private JPanel linkRow() {
    JPanel row = new JPanel(new BorderLayout(8, 0));
    row.setOpaque(false);
    Widgets.ChapelButton open = new Widgets.ChapelButton("Open");
    open.addActionListener(e -> openLink());
    row.add(url, BorderLayout.CENTER);
    row.add(open, BorderLayout.EAST);
    return row;
  }

  private void openLink() {
    String raw = url.getText().strip();
    if (raw.isEmpty()) {
      say("Add a link first.", Theme.ROSE);
      return;
    }
    String withScheme = raw.regionMatches(true, 0, "http://", 0, 7) || raw.regionMatches(true, 0, "https://", 0, 8)
        ? raw
        : "https://" + raw;
    try {
      if (!Desktop.isDesktopSupported()) throw new IllegalStateException("no desktop");
      Desktop.getDesktop().browse(URI.create(withScheme));
    } catch (Exception ex) {
      say("The link could not be opened.", Theme.ROSE);
    }
  }

  private void watch(JTextComponent field) {
    field.getDocument().addDocumentListener(new DocumentListener() {
      @Override
      public void insertUpdate(DocumentEvent e) {
        edited();
      }

      @Override
      public void removeUpdate(DocumentEvent e) {
        edited();
      }

      @Override
      public void changedUpdate(DocumentEvent e) {
        edited();
      }
    });
  }

  private void say(String text, java.awt.Color color) {
    message.setForeground(color);
    message.setText(text);
  }

  private static void addRow(JPanel form, GridBagConstraints gc, int row, JPanel field) {
    gc.gridy = row;
    gc.weighty = 0;
    gc.fill = GridBagConstraints.HORIZONTAL;
    form.add(field, gc);
  }

  @Override
  public void paint(Graphics g) {
    Graphics2D veil = (Graphics2D) g.create();
    veil.setColor(Theme.veil());
    veil.fillRect(0, 0, getWidth(), getHeight());
    veil.dispose();
    super.paint(g);
    g.setColor(Theme.accent());
    g.fillRect(0, 0, Theme.era() == 0 ? 3 : 4, getHeight());
  }
}
