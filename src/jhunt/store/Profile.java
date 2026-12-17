package jhunt.store;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The CV text and the gate that opens after it is edited.
 *
 * <p>Reaching 40 handed-in applications seals the ledger. Saving the CV does
 * not open it unless the text was changed after it was loaded or uploaded.
 * {@code editedThrough} records the handed-in count at that save, and it must
 * be at least 40 before new applications are allowed again.
 */
public final class Profile {
  public static final int SEAL = 40;

  private final Path cvFile;
  private final Path metaFile;
  private String cv = "";
  private int editedThrough;

  public Profile(Path dataDir) {
    this.cvFile = dataDir.resolve("cv.txt");
    this.metaFile = dataDir.resolve("profile.txt");
    load();
  }

  public String cv() {
    return cv;
  }

  public void saveCv(String text) {
    cv = text == null ? "" : text;
    try {
      Files.createDirectories(cvFile.getParent());
      Files.writeString(cvFile, cv);
    } catch (IOException ex) {
      cv = text == null ? "" : text;
    }
  }

  /** Call only after the user has edited the CV and saved that edit. */
  public void markEdited(int handedIn) {
    if (handedIn >= SEAL) editedThrough = Math.max(editedThrough, handedIn);
    writeMeta();
  }

  public boolean sealed(int handedIn) {
    return handedIn >= SEAL && editedThrough < SEAL;
  }

  private void load() {
    try {
      if (Files.isRegularFile(cvFile)) cv = Files.readString(cvFile);
    } catch (IOException ex) {
      cv = "";
    }
    try {
      if (!Files.isRegularFile(metaFile)) return;
      for (String line : Files.readAllLines(metaFile)) {
        if (line.startsWith("editedThrough=")) {
          editedThrough = Integer.parseInt(line.substring("editedThrough=".length()).strip());
        }
      }
    } catch (IOException | NumberFormatException ex) {
      editedThrough = 0;
    }
  }

  private void writeMeta() {
    try {
      Files.createDirectories(metaFile.getParent());
      Files.writeString(metaFile, "editedThrough=" + editedThrough + "\n");
    } catch (IOException ignored) {
      // The CV text is still on disk; the gate will ask again next time.
    }
  }
}
