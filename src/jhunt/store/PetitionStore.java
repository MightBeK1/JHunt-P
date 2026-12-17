package jhunt.store;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import jhunt.model.Petition;

/**
 * Represents the ledger stored on disk as JSON. It keeps the in-memory list of
 * applications aligned with the file on the filesystem and preserves a backup if
 * the JSON becomes unreadable.
 */
public final class PetitionStore {
  private final Path file;
  private final List<Petition> items = new ArrayList<>();
  private String warning = "";

  public PetitionStore(Path file) {
    this.file = file;
    load();
  }

  public String warning() {
    return warning;
  }

  public List<Petition> all() {
    return List.copyOf(items);
  }

  /**
   * Finds a single application by its stable id or returns null when it is not in
   * the ledger.
   */
  public Petition find(String id) {
    if (id == null) return null;
    for (Petition p : items) {
      if (p.id().equals(id)) return p;
    }
    return null;
  }

  /**
   * Inserts or updates a petition record. The save time is stored in the record so
   * the UI can sort by recent changes and show the latest updates first.
   */
  public Petition save(Petition draft) {
    String id = draft.id() == null || draft.id().isBlank() ? UUID.randomUUID().toString() : draft.id();
    Petition stored = new Petition(
        id,
        draft.company().strip(),
        draft.role().strip(),
        draft.location().strip(),
        draft.status(),
        draft.applied().strip(),
        draft.salary().strip(),
        draft.url().strip(),
        draft.contact().strip(),
        draft.next().strip(),
        draft.notes().strip(),
        draft.description().strip(),
        draft.experience().strip(),
        draft.coverChoice().strip(),
        draft.coverLetter().strip(),
        System.currentTimeMillis());
    List<Petition> before = List.copyOf(items);
    items.removeIf(p -> p.id().equals(id));
    items.add(0, stored);
    if (!persist()) { items.clear(); items.addAll(before); return null; }
    return stored;
  }

  /**
   * Removes a petition from the ledger and writes the file back immediately.
   */
  public boolean delete(String id) {
    List<Petition> before = List.copyOf(items);
    if (items.removeIf(p -> p.id().equals(id)) && !persist()) {
      items.clear(); items.addAll(before); return false;
    }
    return true;
  }

  /**
   * Reads the stored JSON file into memory. If the file is damaged, it keeps a
   * backup and exposes a warning so the user is not left with an empty ledger.
   */
  private void load() {
    if (!Files.isRegularFile(file)) return;
    String text;
    try {
      if (Files.size(file) == 0) return;
      text = Files.readString(file);
    } catch (IOException ex) {
      warning = "The ledger could not be opened.";
      return;
    }
    try {
      items.addAll(JsonPetitions.read(text));
    } catch (RuntimeException ex) {
      Path bak = file.resolveSibling(file.getFileName() + ".bak");
      try {
        Files.move(file, bak, StandardCopyOption.REPLACE_EXISTING);
      } catch (IOException ignored) {
        warning = "The ledger could not be read.";
        return;
      }
      warning = "The ledger could not be read. The old file was kept aside.";
    }
  }

  /**
   * Writes the updated ledger to a temporary file first and then swaps it into
   * place, which keeps the store resilient if the process is interrupted.
   */
  private boolean persist() {
    try {
      Path parent = file.getParent();
      if (parent != null) Files.createDirectories(parent);
      Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
      Files.writeString(tmp, JsonPetitions.write(items));
      try {
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (AtomicMoveNotSupportedException ex) {
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
      }
      warning = "";
      return true;
    } catch (IOException ex) {
      warning = "The ledger could not be saved.";
      return false;
    }
  }
}
