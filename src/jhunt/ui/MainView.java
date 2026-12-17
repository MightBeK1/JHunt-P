package jhunt.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import jhunt.model.Petition;
import jhunt.model.Status;
import jhunt.store.PetitionStore;
import jhunt.store.Profile;
import jhunt.words.Dictionary;

/**
 * The window. Ledger, listing, CV, cover letter, and word bank are pages in one frame.
 * Every ten handed-in applications changes the chapel art and the bar colour.
 * At forty, new applications wait until the CV is edited and saved.
 */
public final class MainView extends JFrame {
  private final PetitionStore store;
  private final Widgets.HintField search = new Widgets.HintField("Search");
  private final Board board;
  private final EntryEditor editor = new EntryEditor();
  private final FilterRow allRow;
  private final FilterRow[] rows = new FilterRow[Status.values().length];
  private final JLabel foot = new JLabel();
  private final VowBar vow = new VowBar();
  private final ListingPage listing = new ListingPage(this::saveListing);
  private final CvPage cvPage = new CvPage(this::saveCv);
  private final CoverPage cover = new CoverPage(this::saveCover);
  private final WordbankPage wordbank = new WordbankPage();
  private final Profile profile = new Profile(Theme.root().resolve("data"));
  private final Dictionary dictionary = Dictionary.load(Theme.root().resolve("Keyword.txt"));
  private final Widgets.ChapelButton tabLedger = new Widgets.ChapelButton("Ledger");
  private final Widgets.ChapelButton tabListing = new Widgets.ChapelButton("Listing");
  private final Widgets.ChapelButton tabCv = new Widgets.ChapelButton("CV");
  private final Widgets.ChapelButton tabCover = new Widgets.ChapelButton("Cover letter");
  private final Widgets.ChapelButton tabWords = new Widgets.ChapelButton("Word bank");
  private Widgets.ChapelButton newApplication;
  private CardLayout cards;
  private JPanel stage;
  private String page = "ledger";
  private Status filter;
  private String selectedId;

  public MainView(PetitionStore store) {
    super("JHunt");
    setUndecorated(true);
    this.store = store;
    board = new Board(this::pick);
    allRow = new FilterRow("All", () -> setFilter(null));
    setDefaultCloseOperation(EXIT_ON_CLOSE);
    ChapelArt.Root root = new ChapelArt.Root(new BorderLayout());
    root.add(vow, BorderLayout.NORTH);
    root.add(body(), BorderLayout.CENTER);
    root.add(footer(), BorderLayout.SOUTH);
    setIconImage(ChapelArt.logo() != null ? ChapelArt.logo() : mark());
    setContentPane(new FrameChrome(this, root, search));
    editor.setListing(listing::description, listing::experience);
    editor.setCover(this::coverChoice, this::coverLetter);
    cover.sources(
        editor::companyText, editor::roleText, editor::locationText, editor::contactText,
        listing::description, listing::experience, cvPage::text);
    cvPage.load(profile.cv());
    tabLedger.addActionListener(event -> showPage("ledger"));
    tabListing.addActionListener(event -> showPage("listing"));
    tabCv.addActionListener(event -> showPage("cv"));
    tabCover.addActionListener(event -> showPage("cover"));
    tabWords.addActionListener(event -> showPage("words"));
    tabLedger.setChosen(true);
    keys();
    editor.onSave(draft -> {
      Petition previous = store.find(draft.id());
      boolean wasHanded = previous != null && previous.handedIn();
      // A new handed-in row is blocked once the ledger is sealed. Editing one that was already handed in is allowed.
      if (profile.sealed(handedCount()) && draft.handedIn() && !wasHanded) {
        cvPage.say("Edit the CV and save it before handing in another application.", Theme.ROSE);
        showPage("cv");
        return;
      }
      Petition stored = store.save(draft);
      if (stored == null) { javax.swing.JOptionPane.showMessageDialog(this, store.warning()); return; }
      selectedId = stored.id();
      editor.saved(stored);
      listing.show(stored);
      cover.show(stored);
      cover.kept();
      refresh();
      if (draft.handedIn() && !wasHanded) {
        String requirements = (stored.description() + "\n" + stored.experience()).strip();
        MeasureDialog.open(this, profile.cv(), requirements, dictionary);
      }
    });
    editor.onRemove(() -> {
      String id = editor.currentId();
      if (id != null && !store.delete(id)) { javax.swing.JOptionPane.showMessageDialog(this, store.warning()); return; }
      selectedId = null;
      editor.showEmpty();
      listing.clear();
      cover.clear();
      refresh();
    });
    editor.onDiscarded(() -> {
      selectedId = null;
      listing.clear();
      cover.clear();
      refresh();
    });
    editor.onReverted(() -> cover.reload(store.find(editor.currentId())));
    search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
      @Override
      public void insertUpdate(javax.swing.event.DocumentEvent e) {
        refresh();
      }

      @Override
      public void removeUpdate(javax.swing.event.DocumentEvent e) {
        refresh();
      }

      @Override
      public void changedUpdate(javax.swing.event.DocumentEvent e) {
        refresh();
      }
    });
    refresh();
    pack();
    Dimension screen = getToolkit().getScreenSize();
    setSize(Math.min(1180, screen.width - 40), Math.min(780, screen.height - 80));
    setMinimumSize(new Dimension(980, 640));
    setLocationRelativeTo(null);
  }

  public void open(String id) {
    Petition petition = store.find(id);
    if (petition == null) return;
    selectedId = id;
    editor.load(petition);
    listing.show(petition);
    cover.show(petition);
    refresh();
  }

  /** A non-blocking measure window, used when a screenshot is being taken. */
  public MeasureDialog previewMeasure() {
    return MeasureDialog.preview(
        this,
        "Built services in Java. Spring Boot in production.",
        "Java, Spring Boot, Kubernetes, and GraphQL.",
        dictionary);
  }

  private JComponent body() {
    JPanel ledger = new JPanel(new BorderLayout());
    ledger.setOpaque(false);
    ledger.add(board, BorderLayout.CENTER);
    editor.setPreferredSize(new Dimension(400, 400));
    editor.setBorder(new javax.swing.border.CompoundBorder(
        new MatteBorder(0, 1, 0, 0, Theme.LINE),
        new EmptyBorder(14, 16, 16, 16)));
    ledger.add(editor, BorderLayout.EAST);

    cards = new CardLayout();
    stage = new JPanel(cards);
    stage.setOpaque(false);
    stage.add(ledger, "ledger");
    stage.add(listing, "listing");
    stage.add(cvPage, "cv");
    stage.add(cover, "cover");
    stage.add(wordbank, "words");

    JPanel body = new JPanel(new BorderLayout());
    body.setOpaque(false);
    body.add(filters(), BorderLayout.WEST);
    body.add(stage, BorderLayout.CENTER);
    return body;
  }

  /** Page buttons, then the status counts. New application sits at the bottom and turns into Sealed at 40. */
  private JComponent filters() {
    JPanel column = ChapelArt.veil(new BorderLayout());
    column.setPreferredSize(new Dimension(220, 400));
    column.setBorder(new MatteBorder(0, 0, 0, 1, Theme.LINE));

    JPanel north = new JPanel();
    north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
    north.setOpaque(false);
    north.setBorder(new EmptyBorder(16, 14, 10, 14));
    JPanel pages = new JPanel(new java.awt.GridLayout(5, 1, 0, 6));
    pages.setOpaque(false);
    pages.setAlignmentX(LEFT_ALIGNMENT);
    for (Widgets.ChapelButton tab : new Widgets.ChapelButton[] {tabLedger, tabListing, tabCv, tabCover, tabWords}) {
      pages.add(tab);
    }
    north.add(pages);
    north.add(Box.createVerticalStrut(14));
    JLabel ledger = new JLabel("LEDGER");
    ledger.setFont(Theme.display(12f));
    ledger.setForeground(Theme.GOLD);
    ledger.setAlignmentX(LEFT_ALIGNMENT);
    JPanel rule = new JPanel();
    rule.setBackground(Theme.GOLD);
    rule.setMaximumSize(new Dimension(36, 1));
    rule.setPreferredSize(new Dimension(36, 1));
    rule.setAlignmentX(LEFT_ALIGNMENT);
    north.add(ledger);
    north.add(Box.createVerticalStrut(8));
    north.add(rule);
    column.add(north, BorderLayout.NORTH);

    JPanel list = new JPanel();
    list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
    list.setOpaque(false);
    list.setBorder(new EmptyBorder(8, 10, 8, 10));
    list.add(allRow);
    Status[] values = Status.values();
    for (int i = 0; i < values.length; i++) {
      Status status = values[i];
      rows[i] = new FilterRow(status.label(), () -> setFilter(status));
      list.add(rows[i]);
    }
    list.add(Box.createVerticalGlue());
    column.add(list, BorderLayout.CENTER);

    newApplication = new Widgets.ChapelButton("New application");
    newApplication.addActionListener(e -> begin());
    JPanel south = new JPanel(new BorderLayout());
    south.setOpaque(false);
    south.setBorder(new EmptyBorder(8, 14, 16, 14));
    south.add(newApplication, BorderLayout.NORTH);
    column.add(south, BorderLayout.SOUTH);
    return column;
  }

  private JComponent footer() {
    foot.setFont(Theme.body(15f));
    foot.setForeground(Theme.GOLD_DIM);
    foot.setBorder(new EmptyBorder(7, 22, 7, 22));
    JPanel bar = ChapelArt.veil(new BorderLayout());
    bar.setBorder(new MatteBorder(1, 0, 0, 0, Theme.LINE));
    bar.add(foot, BorderLayout.WEST);
    return bar;
  }

  /** Ctrl+N new, Ctrl+S save, Ctrl+F search, Escape clears the search or the open entry. */
  private void keys() {
    var root = getRootPane();
    var map = root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
    var actions = root.getActionMap();
    map.put(KeyStroke.getKeyStroke("control N"), "new");
    map.put(KeyStroke.getKeyStroke("control S"), "save");
    map.put(KeyStroke.getKeyStroke("control F"), "find");
    map.put(KeyStroke.getKeyStroke("ESCAPE"), "esc");
    actions.put("new", action(this::begin));
    actions.put("save", action(() -> {
      if (editor.currentId() != null) leave();
    }));
    actions.put("find", action(() -> search.requestFocusInWindow()));
    actions.put("esc", action(() -> {
      if (!search.getText().isEmpty()) {
        search.setText("");
        return;
      }
      if (leave()) {
        selectedId = null;
        editor.showEmpty();
        listing.clear();
        cover.clear();
        refresh();
      }
    }));
  }

  private static javax.swing.AbstractAction action(Runnable run) {
    return new javax.swing.AbstractAction() {
      @Override
      public void actionPerformed(java.awt.event.ActionEvent e) {
        run.run();
      }
    };
  }

  /**
   * Starts a blank application. At 40 handed-in rows this opens the CV page
   * instead, and nothing is added until that CV has been edited and saved.
   */
  private void begin() {
    if (profile.sealed(handedCount())) {
      showPage("cv");
      cvPage.say("Forty applications are handed in. Edit the CV and save before adding another.", Theme.ROSE);
      return;
    }
    if (!leave()) return;
    selectedId = java.util.UUID.randomUUID().toString();
    editor.editNew(new Petition(selectedId, "", "", "", Status.APPLIED, LocalDate.now().toString(), "", "", "", "", "", "", "", "", "", 0));
    listing.show(editor.currentDraft());
    cover.show(editor.currentDraft());
    refresh();
  }

  private void pick(String id) {
    if (id.equals(selectedId)) return;
    if (!leave()) return;
    selectedId = id;
    Petition petition = store.find(id);
    if (petition == null) {
      editor.showEmpty();
      listing.clear();
      cover.clear();
    } else {
      editor.load(petition);
      listing.show(petition);
      cover.show(petition);
    }
    refresh();
  }

  private void setFilter(Status status) {
    filter = status;
    refresh();
  }

  /**
   * Rebuilds the list, the bar, and the word bank from the ledger.
   * The bar colour is the group of ten being filled. The chapel art is how
   * many of those groups are already complete.
   */
  private void refresh() {
    List<Petition> all = store.all();
    int[] counts = new int[Status.values().length];
    for (Petition petition : all) counts[petition.status().ordinal()]++;
    allRow.setCount(all.size(), filter == null);
    Status[] values = Status.values();
    for (int i = 0; i < values.length; i++) rows[i].setCount(counts[i], filter == values[i]);
    List<Petition> shown = new ArrayList<>();
    String query = search.getText().strip().toLowerCase();
    for (Petition petition : all) {
      if (filter != null && petition.status() != filter) continue;
      if (!query.isEmpty() && !haystack(petition).contains(query)) continue;
      shown.add(petition);
    }
    shown.sort(ORDER);
    String empty = all.isEmpty() ? "No applications yet." : "Nothing matches.";
    int handed = handedCount();
    VowBar.Band band = VowBar.Band.of(handed);
    Theme.setEra(band.theme);
    vow.setCount(handed);
    boolean sealed = profile.sealed(handed);
    if (newApplication != null) {
      newApplication.setEnabled(!sealed);
      newApplication.setText(sealed ? "Sealed" : "New application");
    }
    wordbank.show(dictionary.scan(all));
    board.show(shown, selectedId, empty);
    repaint();
    if (!store.warning().isBlank()) {
      foot.setForeground(Theme.ROSE);
      foot.setText(store.warning());
    } else if (profile.sealed(handed)) {
      foot.setForeground(Theme.ROSE);
      foot.setText("Sealed at 40. Edit the CV and save it before adding another application.");
    } else {
      foot.setForeground(Theme.GOLD_DIM);
      foot.setText("Kept in data/petitions.json      Ctrl+N new      Ctrl+S save      Ctrl+F search");
    }
  }

  /** Company, role, place, notes, the pasted listing, and the experience ask. */
  private static String haystack(Petition petition) {
    return (petition.company() + " " + petition.role() + " " + petition.location() + " "
        + petition.notes() + " " + petition.description() + " " + petition.experience() + " "
        + petition.coverLetter() + " "
        + petition.contact() + " " + petition.next() + " " + petition.salary())
        .toLowerCase();
  }

  private static final Comparator<Petition> ORDER = Comparator
      .comparing((Petition p) -> date(p.applied()), Comparator.nullsLast(Comparator.reverseOrder()))
      .thenComparing(Petition::updated, Comparator.reverseOrder());

  private static LocalDate date(String raw) {
    try {
      return LocalDate.parse(raw.strip());
    } catch (RuntimeException ex) {
      return null;
    }
  }

  /** Switches the centre of the window. The left column of page buttons stays put. */
  public void showPage(String name) {
    page = name;
    if (cards != null) cards.show(stage, name);
    tabLedger.setChosen("ledger".equals(name));
    tabListing.setChosen("listing".equals(name));
    tabCv.setChosen("cv".equals(name));
    tabCover.setChosen("cover".equals(name));
    tabWords.setChosen("words".equals(name));
    if ("listing".equals(name)) listing.show(editor.currentDraft());
    if ("cover".equals(name)) cover.show(editor.currentDraft());
    repaint();
  }

  /**
   * Saves a dirty cover letter before leaving the open application, then saves
   * the ledger form. A letter with no company or role stays put until those are filled in.
   */
  private boolean leave() {
    if (cover.dirty() && editor.currentId() != null) {
      if (!editor.named()) {
        cover.say("Add a company and a role on the ledger so the letter can be kept.", Theme.ROSE);
        showPage("cover");
        return false;
      }
      editor.saveNow();
    }
    if (!editor.tryLeave()) {
      showPage("ledger");
      return false;
    }
    return true;
  }

  /** The answer on the cover page, or the stored answer when that page is showing another application. */
  private String coverChoice() {
    Petition draft = editor.currentDraft();
    if (draft != null && draft.id().equals(cover.boundId())) return cover.choice();
    return draft == null ? "" : draft.coverChoice();
  }

  /** The letter on the cover page, or the stored letter when that page is showing another application. */
  private String coverLetter() {
    Petition draft = editor.currentDraft();
    if (draft != null && draft.id().equals(cover.boundId())) return cover.letter();
    return draft == null ? "" : draft.coverLetter();
  }

  /** Writes the pasted listing onto the application that is open in the editor. */
  private void saveListing() {
    if (editor.currentId() == null) {
      listing.show(null);
      return;
    }
    editor.saveNow();
  }

  /** Writes the cover-letter answer onto the application that is open in the editor. */
  private void saveCover() {
    if (editor.currentId() == null) {
      cover.say("Choose an application on the ledger first.", Theme.ROSE);
      return;
    }
    if (!editor.named()) {
      cover.say("Add a company and a role on the ledger so this can be kept.", Theme.ROSE);
      return;
    }
    editor.saveNow();
  }

  /**
   * Keeps the CV only after the text has changed. Uploading a file sets the
   * baseline to that file, so a further edit is required. The seal lifts only
   * when this save happens with 40 or more applications already handed in.
   */
  private void saveCv() {
    if (!cvPage.edited()) {
      cvPage.say(cvPage.uploadedWithoutEdit()
          ? "The file is loaded. Edit the text, then save."
          : "Change the CV text, then save.", Theme.ROSE);
      return;
    }
    profile.saveCv(cvPage.text());
    profile.markEdited(handedCount());
    cvPage.saved();
    if (!profile.sealed(handedCount())) cvPage.say("CV kept. Applications can be added again.", Theme.GOLD);
    refresh();
  }

  /** Applications whose status is not Watching. */
  private int handedCount() {
    int handed = 0;
    for (Petition petition : store.all()) {
      if (petition.handedIn()) handed++;
    }
    return handed;
  }

  private static java.awt.Image mark() {
    var image = new java.awt.image.BufferedImage(32, 32, java.awt.image.BufferedImage.TYPE_INT_ARGB);
    var g = image.createGraphics();
    g.setColor(Theme.INK);
    g.fillRect(0, 0, 32, 32);
    g.setColor(Theme.GOLD);
    g.drawRect(3, 3, 25, 25);
    g.setColor(Theme.BLOOD);
    g.fillRect(14, 8, 4, 16);
    g.dispose();
    return image;
  }

  private static final class FilterRow extends JComponent {
    private final String label;
    private int count;
    private boolean selected;

    FilterRow(String label, Runnable onPick) {
      this.label = label;
      setOpaque(false);
      setPreferredSize(new Dimension(180, 36));
      setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
      setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
      addMouseListener(new MouseAdapter() {
        @Override
        public void mousePressed(MouseEvent e) {
          onPick.run();
        }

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

    void setCount(int count, boolean selected) {
      this.count = count;
      this.selected = selected;
      repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      boolean hover = isShowing() && getMousePosition() != null;
      if (selected) {
        g2.setColor(new java.awt.Color(224, 196, 138, 22));
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.setColor(Theme.accent());
        g2.fillRect(0, 6, 3, getHeight() - 12);
      }
      g2.setFont(Theme.display(14f));
      g2.setColor(selected || hover ? Theme.GOLD : Theme.ASH);
      FontMetrics fm = g2.getFontMetrics();
      int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
      g2.drawString(label, 14, y);
      g2.setFont(Theme.body(17f));
      FontMetrics numbers = g2.getFontMetrics();
      String n = Integer.toString(count);
      int numberY = (getHeight() - numbers.getHeight()) / 2 + numbers.getAscent();
      g2.setColor(selected ? Theme.GOLD : Theme.ASH);
      g2.drawString(n, getWidth() - 10 - numbers.stringWidth(n), numberY);
      g2.dispose();
    }
  }
}
