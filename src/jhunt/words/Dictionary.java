package jhunt.words;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import jhunt.model.Petition;

/**
 * Reads {@code Keyword.txt} and counts those words in job listings.
 *
 * <p>Exact phrases are counted first ("spring boot", "github actions").
 * A token that is not in the file, but is one or two edits away from a
 * keyword, is treated as jargon: it is appended to Keyword.txt and counted
 * on its own line in the word bank.
 */
public final class Dictionary {
  private static final Pattern TOKEN = Pattern.compile("[a-z0-9][a-z0-9+#./-]{3,}");
  private static final Set<String> STOP = Set.of(
      "that", "this", "with", "from", "your", "have", "will", "been", "were", "they",
      "their", "about", "into", "over", "such", "than", "then", "when", "what", "which",
      "while", "where", "after", "before", "other", "these", "those", "using", "used",
      "work", "team", "role", "year", "years", "experience", "looking", "strong");

  private final Path file;
  private final List<String> phrases;
  private final Set<String> catalog;
  private final Set<String> discovered = new LinkedHashSet<>();

  private Dictionary(Path file, List<String> phrases) {
    this.file = file;
    this.phrases = phrases;
    this.catalog = new LinkedHashSet<>(phrases);
  }

  /**
   * Loads the keyword catalog from disk and sorts multi-word phrases before
   * single-word terms so exact matches are counted first.
   */
  public static Dictionary load(Path file) {
    List<String> phrases = new ArrayList<>();
    if (Files.isRegularFile(file)) {
      try {
        for (String line : Files.readAllLines(file)) {
          String word = line.strip().toLowerCase(Locale.ROOT);
          if (!word.isEmpty() && !word.startsWith("#")) phrases.add(word);
        }
      } catch (IOException ex) {
        phrases.clear();
      }
    }
    phrases.sort(Comparator.comparingInt(String::length).reversed());
    return new Dictionary(file, new ArrayList<>(new LinkedHashSet<>(phrases)));
  }

  /**
   * Counts keywords across every application's listing text and experience notes.
   * Any new jargon discovered in those descriptions is appended to the word bank.
   */
  public List<WordHit> scan(List<Petition> petitions) {
    Map<String, Integer> counts = new LinkedHashMap<>();
    List<String> fresh = new ArrayList<>();
    for (Petition petition : petitions) {
      String text = (petition.description() + "\n" + petition.experience()).toLowerCase(Locale.ROOT);
      if (text.isBlank()) continue;
      absorb(text, counts, fresh);
    }
    remember(fresh);
    List<WordHit> hits = new ArrayList<>();
    counts.entrySet().stream()
        .filter(entry -> entry.getValue() > 0)
        .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
        .forEach(entry -> hits.add(new WordHit(entry.getKey(), entry.getValue(), discovered.contains(entry.getKey()))));
    return hits;
  }

  /**
   * Walks a listing's text and counts exact phrases plus likely new jargon tokens.
   */
  private void absorb(String text, Map<String, Integer> counts, List<String> fresh) {
    for (String phrase : phrases) {
      int seen = occurrences(text, phrase);
      if (seen > 0) counts.merge(phrase, seen, Integer::sum);
    }
    // Each token is counted once per listing, even if the matcher walks it twice.
    Set<String> counted = new LinkedHashSet<>();
    Matcher matcher = TOKEN.matcher(text);
    while (matcher.find()) {
      String token = matcher.group();
      if (!counted.add(token)) continue;
      if (catalog.contains(token) || STOP.contains(token) || token.length() < 5) continue;
      if (nearest(token) == null) continue;
      counts.merge(token, occurrences(text, token), Integer::sum);
      if (discovered.add(token)) fresh.add(token);
    }
  }

  /**
   * Persists freshly discovered jargon so the next launch remembers it.
   */
  private void remember(List<String> fresh) {
    if (fresh.isEmpty() || file == null) return;
    try {
      StringBuilder extra = new StringBuilder();
      String existing = Files.exists(file) ? Files.readString(file) : "";
      if (!existing.isEmpty() && !existing.endsWith("\n")) extra.append('\n');
      for (String word : fresh) extra.append(word).append('\n');
      Files.writeString(file, extra.toString(), java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
      phrases.addAll(fresh);
      catalog.addAll(fresh);
    } catch (IOException ex) {
      fresh.clear();
    }
  }

  /**
   * Finds the nearest known keyword within a small edit distance so minor typos
   * can still be recognised as jargon without matching long phrases accidentally.
   */
  private String nearest(String token) {
    String best = null;
    int bestDistance = Integer.MAX_VALUE;
    int limit = token.length() >= 8 ? 2 : 1;
    for (String phrase : phrases) {
      if (phrase.indexOf(' ') >= 0 || phrase.length() < 5) continue;
      if (Math.abs(phrase.length() - token.length()) > limit) continue;
      int distance = distance(token, phrase);
      if (distance > 0 && distance <= limit && distance < bestDistance) {
        best = phrase;
        bestDistance = distance;
      }
    }
    return best;
  }

  /**
   * Counts how often a word or phrase appears as a full token rather than as part of
   * a longer word.
   */
  static int occurrences(String hay, String needle) {
    int count = 0;
    int from = 0;
    while (from <= hay.length() - needle.length()) {
      int at = hay.indexOf(needle, from);
      if (at < 0) break;
      boolean left = at == 0 || !isWord(hay.charAt(at - 1));
      int end = at + needle.length();
      boolean right = end == hay.length() || !isWord(hay.charAt(end));
      if (left && right) count++;
      from = at + Math.max(1, needle.length());
    }
    return count;
  }

  private static boolean isWord(char c) {
    return Character.isLetterOrDigit(c) || c == '+' || c == '#';
  }

  /**
   * Compares the listing's required skills with the saved CV and reports which
   * terms are matched, missing, or already covered by a larger phrase.
   */
  public CvMatch measure(String requirements, String cv) {
    String asked = requirements == null ? "" : requirements.toLowerCase(Locale.ROOT);
    String body = cv == null ? "" : cv.toLowerCase(Locale.ROOT);
    LinkedHashSet<String> needed = new LinkedHashSet<>();
    if (!asked.isBlank()) {
      for (String phrase : phrases) {
        if (occurrences(asked, phrase) > 0) needed.add(phrase);
      }
      Matcher matcher = TOKEN.matcher(asked);
      while (matcher.find()) {
        String token = matcher.group().replaceAll("^[./#-]+|[./#-]+$", "");
        if (token.length() < 4 || STOP.contains(token) || needed.contains(token) || covered(needed, token)) continue;
        needed.add(token);
      }
    }
    List<String> matched = new ArrayList<>();
    List<String> missing = new ArrayList<>();
    for (String term : needed) {
      if (!body.isBlank() && occurrences(body, term) > 0) matched.add(term);
      else missing.add(term);
    }
    int percent = needed.isEmpty() ? 0 : Math.round(100f * matched.size() / needed.size());
    return new CvMatch(percent, List.copyOf(matched), List.copyOf(missing), needed.isEmpty());
  }

  /**
   * Returns true when a token is already covered by a phrase in the same set,
   * such as "spring" being inside "spring boot".
   */
  private static boolean covered(Set<String> needed, String token) {
    for (String phrase : needed) {
      if (phrase.contains(token)) return true;
    }
    return false;
  }

  /**
   * Computes the Levenshtein distance between two words; lower values mean the
   * strings are more similar and therefore more likely to be the same term with a typo.
   */
  static int distance(String left, String right) {
    int[] prev = new int[right.length() + 1];
    int[] curr = new int[right.length() + 1];
    for (int j = 0; j <= right.length(); j++) prev[j] = j;
    for (int i = 1; i <= left.length(); i++) {
      curr[0] = i;
      for (int j = 1; j <= right.length(); j++) {
        int cost = left.charAt(i - 1) == right.charAt(j - 1) ? 0 : 1;
        curr[j] = Math.min(Math.min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
      }
      int[] swap = prev;
      prev = curr;
      curr = swap;
    }
    return prev[right.length()];
  }

  /**
   * Verifies the matching logic and the "learn a new jargon term" flow used by
   * the launcher check.
   */
  public static void selfCheck() {
    Path tmp;
    try {
      tmp = Files.createTempFile("keywords", ".txt");
      Files.writeString(tmp, "java\njavascript\nspring boot\n");
    } catch (IOException ex) {
      throw new IllegalStateException(ex);
    }
    Dictionary dictionary = load(tmp);
    int boot = occurrences("we use spring boot daily.", "spring boot");
    if (boot != 1) throw new IllegalStateException("phrase count " + boot);
    if (distance("javascript", "javasript") != 1) throw new IllegalStateException("distance");
    Petition sample = new Petition(
        "1", "North", "Editor", "", jhunt.model.Status.APPLIED, "", "", "", "", "", "",
        "Java and javasript, plus spring boot.", "Three years of Java.", "", "", 0);
    List<WordHit> hits = dictionary.scan(List.of(sample));
    int java = 0;
    int typo = 0;
    for (WordHit hit : hits) {
      if (hit.term().equals("java")) java = hit.count();
      if (hit.term().equals("javasript")) typo = hit.count();
    }
    if (java < 2) throw new IllegalStateException("java count " + java);
    if (typo < 1) throw new IllegalStateException("typo was not added");
    try {
      String saved = Files.readString(tmp);
      if (!saved.contains("javasript")) throw new IllegalStateException("dictionary was not updated");
      CvMatch high = dictionary.measure("Java and spring boot", "I know Java and Spring Boot well.");
      CvMatch low = dictionary.measure("Java and kubernetes", "I know Java.");
      if (high.percent() < 80) throw new IllegalStateException("high match " + high.percent());
      if (low.percent() < 50 || low.percent() >= 80) throw new IllegalStateException("partial match " + low.percent());
      if (!low.missing().contains("kubernetes")) throw new IllegalStateException("missing term");
      if (!dictionary.measure("   ", "Java").requirementsEmpty()) throw new IllegalStateException("empty requirements");
    } catch (IOException ex) {
      throw new IllegalStateException(ex);
    }
  }
}
