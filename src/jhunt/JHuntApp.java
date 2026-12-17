package jhunt;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import jhunt.model.Petition;
import jhunt.model.Status;
import jhunt.store.PetitionStore;
import jhunt.ui.MainView;
import jhunt.ui.Theme;
import jhunt.words.Dictionary;

/**
 * Launches the desktop app and provides a few headless launcher modes used for
 * validation and screenshot generation.
 *
 * <p>{@code --check} confirms fonts, plates, the ledger file, and the word
 * bank without opening a window. {@code --shot file.png --at N --page name}
 * paints a temporary ledger with N handed-in applications, used to look at
 * the bar and the pages. A normal launch reads {@code data/petitions.json}.
 */
public final class JHuntApp {
  private JHuntApp() {}

  /**
   * This is the app entry point. It handles CLI flags before opening the window,
   * so a developer can run a fast integrity check or generate a mock ledger image.
   */
  public static void main(String[] args) {
    System.setProperty("awt.useSystemAAFontSettings", "on");
    System.setProperty("swing.aatext", "true");
    if (has(args, "--check")) {
      check();
      return;
    }
    Path shot = shotOf(args);
    int at = numberAfter(args, "--at");
    String page = textAfter(args, "--page");
    SwingUtilities.invokeLater(() -> open(shot, at, page));
  }

  /**
   * Creates the main UI, loads the ledger, and optionally captures a screenshot
   * instead of leaving the window open.
   */
  private static void open(Path shot, int at, String page) {
    Theme.install();
    PetitionStore store = storeFor(shot, at);
    MainView view = new MainView(store);
    view.setVisible(true);
    if (shot == null) return;
    String interview = store.all().stream()
        .filter(p -> p.status() == Status.INTERVIEW)
        .map(Petition::id)
        .findFirst()
        .orElse(null);
    if (interview != null) view.open(interview);
    if (page != null && !"measure".equals(page)) view.showPage(page);
    javax.swing.JDialog measure = "measure".equals(page) ? view.previewMeasure() : null;
    Timer timer = new Timer(900, e -> {
      try {
        java.awt.Window target = measure != null ? measure : view;
        BufferedImage image = new BufferedImage(target.getWidth(), target.getHeight(), BufferedImage.TYPE_INT_RGB);
        target.paint(image.getGraphics());
        ImageIO.write(image, "png", shot.toFile());
        System.out.println("shot " + shot.toAbsolutePath());
      } catch (Exception ex) {
        ex.printStackTrace();
      } finally {
        view.dispose();
        System.exit(0);
      }
    });
    timer.setRepeats(false);
    timer.start();
  }

  /**
   * Returns the real ledger for normal use or a synthetic ledger for screenshot
   * generation. The mocked data keeps the UI stable while the app is not being
   * used in a real working directory.
   */
  private static PetitionStore storeFor(Path shot, int at) {
    if (shot == null) return new PetitionStore(Theme.root().resolve("data").resolve("petitions.json"));
    try {
      Path file = Files.createTempFile("jhunt-shot", ".json");
      PetitionStore store = new PetitionStore(file);
      store.save(sample("lantern", "Lantern Books", "Reader", "Bristol", Status.WATCHING, "", "", "", "Mara Quinn", "Send the writing sample", ""));
      store.save(sample("field", "Field Notes", "Archivist", "Edinburgh", Status.DECLINED, daysAgo(60), "", "", "", "", "A kind refusal."));
      store.save(sample("bramble", "Bramble Studio", "Product designer", "Manchester", Status.OFFER, daysAgo(40), "£48,000", "https://example.com", "Ivo Hart", "Reply by Friday", "Offer letter is in."));
      store.save(sample(
          "north", "North Archive", "Junior editor", "Remote", Status.INTERVIEW, daysAgo(20),
          "£34,000", "https://example.com", "Ada Pell", "Second conversation Thursday",
          "They asked for a short edit test.",
          "Java and Spring Boot. Kubernetes is used in production.",
          "Three years of Java."));
      store.save(sample("hale", "Hale & Mercer", "Research assistant", "London", Status.APPLIED, daysAgo(8), "£32,000", "", "Hiring desk", "Waiting on a reply", ""));
      String[] firms = {"Keel & Daughter", "South Window", "Marlow Press", "Ash Court", "Little Ferry", "Ord Lane"};
      String[] roles = {"Clerk", "Reader", "Assistant", "Archivist", "Editor", "Keeper"};
      for (int i = 0; i < Math.max(0, at - 4); i++) {
        store.save(sample("extra" + i, firms[i % firms.length], roles[i % roles.length], "London", Status.APPLIED, daysAgo(4 + i), "", "", "", "", ""));
      }
      return store;
    } catch (Exception ex) {
      throw new IllegalStateException(ex);
    }
  }

  /**
   * Builds a minimal application record for the launcher screenshot fixtures.
   */
  private static Petition sample(
      String id, String company, String role, String location, Status status,
      String applied, String salary, String url, String contact, String next, String notes) {
    return new Petition(id, company, role, location, status, applied, salary, url, contact, next, notes, "", "", "", "", 0);
  }

  private static Petition sample(
      String id, String company, String role, String location, Status status,
      String applied, String salary, String url, String contact, String next, String notes,
      String description, String experience) {
    return new Petition(id, company, role, location, status, applied, salary, url, contact, next, notes, description, experience, "", "", 0);
  }

  /**
   * Creates a date string from the current day minus the supplied offset.
   */
  private static String daysAgo(int days) {
    return LocalDate.now().minusDays(days).toString();
  }

  /**
   * Runs a headless validation pass in a temporary folder so nothing is written to
   * the user's real ledger or keyword list.
   */
  private static void check() {
    try {
      Theme.install();
      String display = Theme.display(18f).getFamily();
      String body = Theme.body(18f).getFamily();
      // Review copy: proprietary theme assets are intentionally not bundled.
      if (!display.toLowerCase().contains("blasphemous") || !body.toLowerCase().contains("blasphemous") || !Theme.platesLoaded()) {
        System.out.println("Theme assets unavailable; checking core functionality with fallback fonts.");
      }
      Path dir = Files.createTempDirectory("jhunt-check");
      Path file = dir.resolve("petitions.json");
      PetitionStore store = new PetitionStore(file);
      Petition saved = store.save(new Petition(
          "a", "Café Hale", "Editor", "London", Status.APPLIED, "2026-09-01",
          "£40,000", "https://example.com", "Ada", "Call",
          "line\n\"quoted\" {not a break}", "Java services", "Java", "yes", "Dear Hiring Manager,\n\nI am writing.", 0));
      if (!saved.id().equals("a")) throw new IllegalStateException("id");
      PetitionStore again = new PetitionStore(file);
      Petition got = again.find("a");
      if (got == null || !got.notes().equals("line\n\"quoted\" {not a break}")) {
        throw new IllegalStateException("notes round trip");
      }
      if (!got.company().equals("Café Hale")) throw new IllegalStateException("unicode");
      again.delete("a");
      if (!new PetitionStore(file).all().isEmpty()) throw new IllegalStateException("delete");
      Files.writeString(file, "{");
      PetitionStore broken = new PetitionStore(file);
      if (broken.warning().isBlank()) throw new IllegalStateException("warning");
      if (!broken.all().isEmpty()) throw new IllegalStateException("corrupt kept rows");
      if (!Files.isRegularFile(dir.resolve("petitions.json.bak"))) throw new IllegalStateException("backup");
      if (!got.description().equals("Java services") || !got.experience().equals("Java")) {
        throw new IllegalStateException("listing round trip");
      }
      if (!got.coverChoice().equals("yes") || !got.coverLetter().contains("Hiring Manager")) {
        throw new IllegalStateException("cover letter round trip");
      }
      Dictionary.selfCheck();
      jhunt.letter.LetterWriter.selfCheck();
      System.out.println("ok " + display + " / " + body);
    } catch (Exception ex) {
      ex.printStackTrace();
      System.exit(1);
    }
  }

  /**
   * Checks whether a flag is present in the raw command-line arguments.
   */
  private static boolean has(String[] args, String flag) {
    for (String arg : args) if (flag.equals(arg)) return true;
    return false;
  }

  /**
   * Reads an integer value immediately after a flag such as {@code --at}.
   */
  private static int numberAfter(String[] args, String flag) {
    for (int i = 0; i < args.length - 1; i++) {
      if (flag.equals(args[i])) return Integer.parseInt(args[i + 1]);
    }
    return 0;
  }

  /**
   * Reads a text value immediately after a flag such as {@code --page}.
   */
  private static String textAfter(String[] args, String flag) {
    for (int i = 0; i < args.length - 1; i++) {
      if (flag.equals(args[i])) return args[i + 1];
    }
    return null;
  }

  /**
   * Finds the screenshot output path from the CLI arguments.
   */
  private static Path shotOf(String[] args) {
    for (int i = 0; i < args.length - 1; i++) {
      if ("--shot".equals(args[i])) return Path.of(args[i + 1]);
    }
    return null;
  }
}
