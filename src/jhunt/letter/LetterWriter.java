package jhunt.letter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Generates cover letters from the selected job listing and the user's saved CV.
 * The class chooses the best matching project, rewrites gaps as learning goals,
 * and then audits the result until it satisfies the app's style and content rules.
 */
public final class LetterWriter {
  private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK);
  private static final Pattern WORD = Pattern.compile("[A-Za-z0-9][A-Za-z0-9+#-]{1,}");
  private static final Pattern EMAIL = Pattern.compile("[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}", Pattern.CASE_INSENSITIVE);
  private static final int MIN_WORDS = 250;
  private static final int MAX_WORDS = 400;
  private static final int AIM_WORDS = 280;
  private static final int PREFERRED_MAX = 350;
  private static final String[] BANNED = {
      "i am writing to",
      "i am excited to",
      "passionate about",
      "hardworking individual",
      "team player",
      "hit the ground running",
      "think outside the box"
  };
  private static final Set<String> STOP = Set.of(
      "that", "this", "with", "from", "your", "have", "will", "been", "were", "they",
      "their", "about", "into", "over", "such", "than", "then", "when", "what", "which",
      "while", "where", "after", "before", "other", "these", "those", "using", "used",
      "work", "team", "role", "year", "years", "experience", "looking", "strong",
      "including", "within", "across", "through", "based", "ability", "skills", "skill",
      "knowledge", "working", "responsible", "responsibilities", "required", "requirements",
      "preferred", "qualifications", "applicant", "applicants", "candidate", "candidates",
      "please", "should", "would", "could", "must", "join", "joining", "position",
      "application", "opportunity", "company", "excellent", "proven", "ideally",
      "successful", "understanding", "environment", "various", "multiple", "related",
      "following", "having", "being", "production", "business", "currently",
      "three", "four", "five", "six", "seven", "eight", "nine", "ten", "several", "many");
  private static final Set<String> HEADINGS = Set.of(
      "experience", "work experience", "employment", "education", "skills", "technical skills",
      "summary", "profile", "about", "about me", "projects", "contact", "references",
      "objective", "certifications", "interests", "awards", "publications");
  private static final Set<String> NOT_A_PERSON = Set.of(
      "desk", "team", "hiring", "recruitment", "recruiter", "manager", "department",
      "resources", "office", "human", "talent", "people");

  private LetterWriter() {}

  /**
   * Returns a human-readable validation message when the letter cannot be built
   * because a required field is missing such as the company, job description, or CV.
   */
  public static String problem(String company, String role, String description, String requirements, String cv) {
    List<String> missing = new ArrayList<>();
    if (blank(company) || blank(role)) missing.add("a company and a role on the ledger");
    if (blank(description)) missing.add("the job description on the Listing page");
    if (blank(requirements)) missing.add("the experience the listing asks for");
    if (blank(cv)) missing.add("a CV on the CV page");
    if (missing.isEmpty()) return "";
    return "Add " + joinAnd(missing) + ", then write the letter.";
  }

  /**
   * Builds a final cover letter suitable for copying into an application. The
   * method validates inputs, composes a draft, and iteratively rewrites any
   * paragraph that violates the app's tone or coverage rules.
   */
  public static String write(
      String company, String role, String location, String contact,
      String description, String requirements, String cv) {
    Materials materials = prepare(company, role, location, contact, description, requirements, cv);
    Draft draft = fitLength(compose(materials), materials);
    String letter = render(materials, draft);
    for (int round = 0; round < 8; round++) {
      List<String> violations = audit(letter, draft, materials);
      if (violations.isEmpty()) return letter;
      draft = rewrite(draft, violations, materials);
      draft = fitLength(draft, materials);
      letter = render(materials, draft);
    }
    return letter;
  }

  /**
   * Runs the built-in verification checks used by the main launcher. It confirms
   * the letter meets the quality rules and that problematic paragraphs are repaired.
   */
  public static void selfCheck() {
    String description = "Java and Spring Boot. Kubernetes is used in production.";
    String requirements = "Three years of Java.";
    String cv = """
        Ada Pell
        ada@example.com

        Built services in Java and Spring Boot for the reading room.
        Led the archive catalogue for two years.
        """;
    String missing = problem("North Archive", "Junior editor", description, requirements, cv);
    if (!missing.isEmpty()) throw new IllegalStateException(missing);
    if (problem("North Archive", "Junior editor", description, requirements, "  ").isEmpty()) {
      throw new IllegalStateException("blank cv was accepted");
    }
    String letter = write("North Archive", "Junior editor", "Remote", "Ada Pell", description, requirements, cv);
    assertClean(letter, "North Archive", "Junior editor", description, requirements, cv);
    String body = bodyOf(letter);
    String opening = body.split("\\n\\n", -1)[0];
    if (opening.toLowerCase(Locale.ROOT).startsWith("i am writing")) {
      throw new IllegalStateException("opening is a template\n" + letter);
    }
    if (!opening.toLowerCase(Locale.ROOT).contains("built services in java and spring boot")) {
      throw new IllegalStateException("opening did not lead with the project\n" + letter);
    }
    if (letter.toLowerCase(Locale.ROOT).contains("catalogue")) {
      throw new IllegalStateException("unrelated cv line\n" + letter);
    }
    if (letter.toLowerCase(Locale.ROOT).contains("kubernetes")) {
      throw new IllegalStateException("skill not in the cv\n" + letter);
    }
    if (letter.toLowerCase(Locale.ROOT).contains("actively learning")) {
      throw new IllegalStateException("a gap that is not a direct requirement was mentioned\n" + letter);
    }
    if (!letter.contains(LocalDate.now().format(DATE))) throw new IllegalStateException("date\n" + letter);
    if (!letter.contains("Dear Ada Pell,")) throw new IllegalStateException("greeting\n" + letter);
    if (!letter.contains("Yours sincerely,\nAda Pell\nada@example.com")) {
      throw new IllegalStateException("signature\n" + letter);
    }

    String gapCv = "Ada Pell\nada@example.com\n\nBuilt services in Java for the reading room.\n";
    String gapRequirements = "Kubernetes in production, and Java.";
    String gapLetter = write(
        "North Archive", "Junior editor", "", "Ada Pell",
        "Services for a reading room.", gapRequirements, gapCv);
    assertClean(gapLetter, "North Archive", "Junior editor", "Services for a reading room.", gapRequirements, gapCv);
    if (gapLetter.toLowerCase(Locale.ROOT).contains("kubernetes")) {
      throw new IllegalStateException("gap skill survived the rewrite\n" + gapLetter);
    }
    if (!gapLetter.toLowerCase(Locale.ROOT).contains("actively learning")) {
      throw new IllegalStateException("direct requirement was not framed as learning\n" + gapLetter);
    }

    String unnamed = write(
        "Hale", "Editor", "", "Hiring desk",
        "Editing and proofreading.", "A portfolio.",
        "No name here\nnoreply@example.com\nEdited a weekly paper for two years.\n");
    assertClean(unnamed, "Hale", "Editor", "Editing and proofreading.", "A portfolio.", unnamedCv());
    if (!unnamed.contains("Dear Hiring Manager,")) throw new IllegalStateException("desk was treated as a person\n" + unnamed);
    if (unnamed.toLowerCase(Locale.ROOT).contains("proofreading") || unnamed.toLowerCase(Locale.ROOT).contains("portfolio")) {
      throw new IllegalStateException("skill not in the cv\n" + unnamed);
    }
    if (!unnamed.toLowerCase(Locale.ROOT).contains("weekly paper")) {
      throw new IllegalStateException("opening missed the project\n" + unnamed);
    }

    Materials sample = prepare("North Archive", "Junior editor", "", "Ada Pell", description, requirements, cv);
    Draft bad = new Draft(
        "I am writing to apply for the Junior editor role at North Archive.",
        "I built services in Java and Spring Boot for the reading room. That project is the one I would talk about.",
        "North Archive is hiring for the Junior editor role because of that project.",
        "I would like to talk through that project and how it fits the Junior editor work at North Archive. Thank you for reading.");
    Draft fixed = rewrite(bad, List.of("banned:i am writing to"), sample);
    if (fixed.opening.toLowerCase(Locale.ROOT).contains("i am writing to")) {
      throw new IllegalStateException("banned phrase was left in the opening");
    }
    if (!fixed.whyMe.contains("reading room")) {
      throw new IllegalStateException("rewrite replaced the whole letter");
    }
  }

  private static String unnamedCv() {
    return "No name here\nnoreply@example.com\nEdited a weekly paper for two years.\n";
  }

  private static void assertClean(
      String letter, String company, String role, String description, String requirements, String cv) {
    Materials materials = prepare(company, role, "", "", description, requirements, cv);
    Draft draft = draftFrom(letter);
    List<String> violations = audit(letter, draft, materials);
    if (!violations.isEmpty()) {
      throw new IllegalStateException(String.join("; ", violations) + "\n" + letter);
    }
  }

  /** The four paragraphs between the greeting and the close. */
  private static String bodyOf(String letter) {
    int dear = letter.indexOf("Dear ");
    int sign = letter.indexOf("\n\nYours sincerely");
    if (dear < 0 || sign < 0 || dear >= sign) return "";
    int start = letter.indexOf("\n\n", dear);
    if (start < 0 || start >= sign) return "";
    return letter.substring(start + 2, sign).strip();
  }

  private static Draft draftFrom(String letter) {
    String[] parts = bodyOf(letter).split("\\n\\n", -1);
    String opening = parts.length > 0 ? parts[0] : "";
    String whyMe = parts.length > 1 ? parts[1] : "";
    String whyRole = parts.length > 2 ? parts[2] : "";
    String closing = parts.length > 3 ? parts[3] : "";
    return new Draft(opening, whyMe, whyRole, closing);
  }

  private static Draft compose(Materials m) {
    String spoken = m.spoken;
    String opening = spoken + ", and that is the work I would bring to the " + m.role
        + " role at " + m.company + ". "
        + "I am leading with that project because it is the piece of my CV that already meets what this "
        + m.role + " role needs.";
    StringBuilder whyMe = new StringBuilder();
    whyMe.append("In practice, ").append(spoken).append(". ");
    if (m.matches.isEmpty()) {
      whyMe.append("That is the work I can talk about honestly for this application. ");
    } else {
      whyMe.append("The overlap with the role is ").append(joinAnd(m.matches))
          .append(", and that comes from the project itself. ");
    }
    if (m.evidence.size() > 1) {
      whyMe.append("I would also draw on this: ").append(m.evidence.get(1)).append(". ");
    }
    whyMe.append("It is a piece of work I can walk you through, rather than a list of interests.");

    StringBuilder whyRole = new StringBuilder();
    whyRole.append(m.company).append(" is hiring for the ").append(m.role).append(" role, and the part of the description I can meet from experience is ");
    whyRole.append(m.matches.isEmpty() ? "that project" : joinAnd(m.matches)).append(". ");
    whyRole.append("I want this role because that project is the same kind of work, and I can talk about it from the inside. ");
    if (!m.location.isBlank()) {
      if (m.location.equalsIgnoreCase("remote")) whyRole.append("The role is remote. ");
      else whyRole.append("The role is based in ").append(m.location).append(". ");
    }
    if (!m.directGaps.isEmpty()) {
      whyRole.append("I am actively learning ").append(m.directGaps.get(0))
          .append(", which this role asks for and which is not yet on my CV. ");
    }
    String closing = "I would like to talk through that project and how it fits the " + m.role
        + " work at " + m.company + ". Thank you for reading.";
    return new Draft(sentence(opening), sentence(whyMe.toString()), sentence(whyRole.toString()), sentence(closing));
  }

  /** Adds or removes middle sentences until the four paragraphs sit inside the word limit. */
  private static Draft fitLength(Draft draft, Materials m) {
    int cursor = 0;
    int guard = 0;
    while (guard++ < 40) {
      int count = draft.words();
      if (count < MIN_WORDS) {
        if (cursor >= m.extras.size()) break;
        String extra = m.extras.get(cursor++);
        if (words(draft.whyMe) <= words(draft.whyRole)) draft = draft.withWhyMe(draft.whyMe + " " + extra);
        else draft = draft.withWhyRole(draft.whyRole + " " + extra);
        continue;
      }
      if (count > MAX_WORDS || (count > PREFERRED_MAX && count > AIM_WORDS)) {
        Draft trimmed = trimMiddle(draft);
        if (trimmed.words() < MIN_WORDS || trimmed.words() >= count) break;
        draft = trimmed;
        continue;
      }
      break;
    }
    return draft;
  }

  /** Drops one sentence from a middle paragraph. The opening and the closing stay. */
  private static Draft trimMiddle(Draft draft) {
    List<String> whyMe = splitSentences(draft.whyMe);
    if (whyMe.size() > 2) {
      whyMe.remove(whyMe.size() - 1);
      return draft.withWhyMe(String.join(" ", whyMe));
    }
    List<String> whyRole = splitSentences(draft.whyRole);
    if (whyRole.size() > 2) {
      whyRole.remove(whyRole.size() - 1);
      return draft.withWhyRole(String.join(" ", whyRole));
    }
    if (whyMe.size() > 1) {
      whyMe.remove(whyMe.size() - 1);
      return draft.withWhyMe(String.join(" ", whyMe));
    }
    return draft;
  }

  /**
   * Fixes the paragraph that broke a rule. The other three paragraphs are left as they are,
   * except when each of them breaks a rule of its own.
   */
  private static Draft rewrite(Draft draft, List<String> violations, Materials m) {
    String opening = draft.opening;
    String whyMe = draft.whyMe;
    String whyRole = draft.whyRole;
    String closing = draft.closing;
    String safeOpen = m.spoken + ", and that is the work I would bring to the " + m.role + " role at " + m.company + ".";
    String safeMe = "In practice, " + m.spoken + ".";
    String safeRole = m.company + " is hiring for the " + m.role + " role, and I want it because of that project.";
    String safeClose = "I would like to talk through that project and how it fits the " + m.role
        + " work at " + m.company + ". Thank you for reading.";
    for (String violation : violations) {
      if (violation.startsWith("banned:")) {
        String phrase = violation.substring("banned:".length());
        if (containsPhrase(opening, phrase)) opening = dropPhrase(opening, phrase, safeOpen);
        if (containsPhrase(whyMe, phrase)) whyMe = dropPhrase(whyMe, phrase, safeMe);
        if (containsPhrase(whyRole, phrase)) whyRole = dropPhrase(whyRole, phrase, safeRole);
        if (containsPhrase(closing, phrase)) closing = dropPhrase(closing, phrase, safeClose);
      } else if (violation.startsWith("skill:")) {
        String skill = violation.substring("skill:".length());
        if (containsTerm(opening.toLowerCase(Locale.ROOT), skill.toLowerCase(Locale.ROOT))) opening = scrub(opening, skill, safeOpen);
        if (containsTerm(whyMe.toLowerCase(Locale.ROOT), skill.toLowerCase(Locale.ROOT))) whyMe = scrub(whyMe, skill, safeMe);
        if (containsTerm(whyRole.toLowerCase(Locale.ROOT), skill.toLowerCase(Locale.ROOT))) whyRole = scrub(whyRole, skill, safeRole);
        if (containsTerm(closing.toLowerCase(Locale.ROOT), skill.toLowerCase(Locale.ROOT))) closing = scrub(closing, skill, safeClose);
      } else if ("company".equals(violation)) {
        if (!opening.contains(m.company)) opening = sentence(opening + " This is for " + m.company + ".");
        if (!closing.contains(m.company)) closing = sentence(closing + " I am applying to " + m.company + ".");
      } else if ("title".equals(violation)) {
        if (!opening.toLowerCase(Locale.ROOT).contains(m.role.toLowerCase(Locale.ROOT))) {
          opening = sentence(opening + " The role is " + m.role + ".");
        }
      }
    }
    return new Draft(sentence(opening), sentence(whyMe), sentence(whyRole), sentence(closing));
  }

  private static String dropPhrase(String paragraph, String phrase, String fallback) {
    List<String> kept = new ArrayList<>();
    for (String part : splitSentences(paragraph)) {
      if (!containsPhrase(part, phrase)) kept.add(part);
    }
    if (kept.isEmpty()) return fallback;
    return String.join(" ", kept);
  }

  private static String scrub(String paragraph, String skill, String fallback) {
    List<String> kept = new ArrayList<>();
    boolean learning = false;
    String skillKey = skill.toLowerCase(Locale.ROOT);
    for (String part : splitSentences(paragraph)) {
      if (!containsTerm(part.toLowerCase(Locale.ROOT), skillKey)) {
        kept.add(part);
        continue;
      }
      if (part.toLowerCase(Locale.ROOT).contains("learning") && !learning) {
        kept.add("I am actively learning a requirement this role asks for, and it is not yet on my CV.");
        learning = true;
      }
    }
    if (kept.isEmpty()) return fallback;
    return String.join(" ", kept);
  }

  private static List<String> audit(String letter, Draft draft, Materials m) {
    List<String> violations = new ArrayList<>();
    String lower = letter.toLowerCase(Locale.ROOT);
    for (String phrase : BANNED) {
      if (lower.contains(phrase)) violations.add("banned:" + phrase);
    }
    if (count(letter, m.company) < 2) violations.add("company");
    if (!lower.contains(m.role.toLowerCase(Locale.ROOT))) violations.add("title");
    for (String skill : m.foreignSkills) {
      if (allowedByName(skill, m.company, m.role)) continue;
      if (containsTerm(lower, skill.toLowerCase(Locale.ROOT))) violations.add("skill:" + skill);
    }
    int count = draft.words();
    if (count < MIN_WORDS) violations.add("short");
    if (count > MAX_WORDS) violations.add("long");
    String[] paragraphs = draft.body().split("\\n\\n", -1);
    if (paragraphs.length != 4) violations.add("paragraphs");
    for (String paragraph : paragraphs) {
      if (paragraph.isBlank()) violations.add("paragraphs");
    }
    return violations;
  }

  private static Materials prepare(
      String company, String role, String location, String contact,
      String description, String requirements, String cv) {
    String firm = blank(company) ? "the company" : company.strip();
    String post = blank(role) ? "the advertised role" : role.strip();
    String place = location == null ? "" : location.strip();
    String greeting = person(contact) ? contact.strip() : "Hiring Manager";
    String name = candidateName(cv);
    String mail = emailOf(cv);
    List<String> jobPhrases = salient((description == null ? "" : description) + "\n" + (requirements == null ? "" : requirements));
    List<String> matches = new ArrayList<>();
    List<String> foreign = new ArrayList<>();
    List<String> directGaps = new ArrayList<>();
    for (String phrase : jobPhrases) {
      if (inText(cv, phrase)) matches.add(asWritten(cv, phrase));
      else {
        foreign.add(phrase);
        if (inText(requirements, phrase)) directGaps.add(phrase);
      }
    }
    if (matches.size() > 4) matches = new ArrayList<>(matches.subList(0, 4));
    if (directGaps.size() > 1) directGaps = new ArrayList<>(directGaps.subList(0, 1));
    List<String> evidence = evidence(cv, name, matches);
    String lead = evidence.isEmpty() ? "the project on my CV" : evidence.get(0);
    String spoken = speak(lead);
    Materials materials = new Materials(firm, post, place, greeting, name, mail, spoken, matches, directGaps, foreign, evidence);
    materials.extras.addAll(extras(materials));
    return materials;
  }

  private static List<String> extras(Materials m) {
    String stack = m.matches.isEmpty() ? "that project" : joinAnd(m.matches);
    List<String> extras = new ArrayList<>();
    extras.add("If you read the CV for " + stack + ", you will find it in that project rather than in a line written for this letter.");
    extras.add("I can walk through that project without stretching past what I actually did.");
    extras.add("That is the work I would put on the table in a " + m.role + " conversation at " + m.company + ".");
    extras.add("The " + m.role + " role is the one that lines up with that project.");
    extras.add("What I would want " + m.company + " to remember is straightforward: " + m.spoken + ".");
    extras.add("I am ready to talk about that project in more detail, including where " + stack + " comes into it.");
    extras.add("This is a " + m.role + " application to " + m.company + ", built around that one project on purpose.");
    extras.add("Other work can stay on the CV. Here I am staying with the project that meets the " + m.role + " role.");
    extras.add("To be concrete, " + m.spoken + ", and that remains my reason for applying to " + m.company + ".");
    extras.add("The detail I would not want lost is that " + m.spoken + ".");
    extras.add("Put plainly, the " + m.role + " work at " + m.company + " is where that project belongs.");
    for (String match : m.matches) {
      extras.add(match + " belongs in this letter because it is already part of the project, and " + m.company + " asks for it.");
    }
    for (String line : m.evidence) {
      extras.add("The CV puts it this way: " + line + ".");
    }
    return extras;
  }

  private static List<String> evidence(String cv, String name, List<String> matches) {
    List<Hit> hits = new ArrayList<>();
    String[] lines = cv == null ? new String[0] : cv.split("\\R");
    for (int i = 0; i < lines.length; i++) {
      String line = tidy(clean(lines[i]));
      if (line.length() < 12 || heading(line) || line.contains("@")) continue;
      if (!name.isEmpty() && line.equalsIgnoreCase(name)) continue;
      if (person(line)) continue;
      int score = score(line, matches);
      if (!matches.isEmpty() && score == 0) continue;
      hits.add(new Hit(i, matches.isEmpty() ? line.length() : score, line));
    }
    hits.sort((a, b) -> {
      int byScore = Integer.compare(b.score, a.score);
      return byScore != 0 ? byScore : Integer.compare(a.index, b.index);
    });
    List<String> picked = new ArrayList<>();
    for (Hit hit : hits) {
      if (picked.size() == 3) break;
      boolean echo = false;
      for (String kept : picked) {
        if (kept.contains(hit.line) || hit.line.contains(kept)) echo = true;
      }
      if (!echo) picked.add(hit.line);
    }
    return picked;
  }

  private static int score(String line, List<String> phrases) {
    String hay = line.toLowerCase(Locale.ROOT);
    int score = 0;
    for (String phrase : phrases) {
      if (containsTerm(hay, phrase.toLowerCase(Locale.ROOT))) score += phrase.indexOf(' ') >= 0 ? 2 : 1;
    }
    return score;
  }

  private static String speak(String line) {
    String text = tidy(line);
    if (text.isEmpty() || "the project on my CV".equals(text)) return "I did the project described on my CV";
    if (starts(text, "I ") || starts(text, "My ") || starts(text, "In ") || starts(text, "At ")
        || starts(text, "During ") || starts(text, "While ")) {
      return text;
    }
    String first = text.split("\\s+", 2)[0].replaceAll("[^A-Za-z]", "");
    if (pastVerb(first)) return "I " + Character.toLowerCase(text.charAt(0)) + text.substring(1);
    return "The work I would put first is " + text;
  }

  private static boolean pastVerb(String word) {
    String key = word.toLowerCase(Locale.ROOT);
    return key.endsWith("ed") || key.equals("led") || key.equals("built") || key.equals("wrote")
        || key.equals("made") || key.equals("ran") || key.equals("was") || key.equals("were");
  }

  private static String render(Materials m, Draft draft) {
    StringBuilder letter = new StringBuilder();
    letter.append(LocalDate.now().format(DATE)).append("\n\n");
    letter.append("Re: ").append(m.role).append(", ").append(m.company).append("\n\n");
    letter.append("Dear ").append(m.greeting).append(",\n\n");
    letter.append(draft.body()).append("\n\n");
    letter.append("Yours sincerely,\n");
    if (!m.name.isEmpty()) letter.append(m.name).append('\n');
    if (!m.email.isEmpty()) letter.append(m.email).append('\n');
    return letter.toString().strip() + "\n";
  }

  /** Distinctive words, plus a pair such as "Spring Boot" when only a space separates them. */
  private static List<String> salient(String text) {
    if (text == null || text.isBlank()) return List.of();
    List<Token> words = new ArrayList<>();
    Matcher matcher = WORD.matcher(text);
    while (matcher.find()) words.add(new Token(matcher.group(), matcher.start(), matcher.end()));
    List<String> phrases = new ArrayList<>();
    Set<String> seen = new LinkedHashSet<>();
    int i = 0;
    while (i < words.size()) {
      if (!keep(words.get(i).text)) {
        i++;
        continue;
      }
      int j = i + 1;
      while (j < words.size() && j < i + 3 && keep(words.get(j).text) && spaced(text, words.get(j - 1), words.get(j))) j++;
      List<String> parts = new ArrayList<>();
      for (int n = i; n < j; n++) parts.add(words.get(n).text);
      String phrase = String.join(" ", parts);
      if (seen.add(phrase.toLowerCase(Locale.ROOT))) phrases.add(phrase);
      i = j;
    }
    return phrases;
  }

  private static boolean spaced(String text, Token left, Token right) {
    String gap = text.substring(left.end, right.start);
    if (gap.isEmpty()) return false;
    for (int i = 0; i < gap.length(); i++) {
      if (!Character.isWhitespace(gap.charAt(i))) return false;
    }
    return true;
  }

  private static boolean keep(String word) {
    String key = word.toLowerCase(Locale.ROOT).replaceAll("^[.#+-]+|[.#+-]+$", "");
    return key.length() >= 4 && !STOP.contains(key);
  }

  /** The way the phrase is written in the CV, so "Java" stays "Java" and "services" stays lower case. */
  private static String asWritten(String hay, String phrase) {
    if (hay == null || phrase == null) return phrase == null ? "" : phrase;
    String lower = hay.toLowerCase(Locale.ROOT);
    String key = phrase.toLowerCase(Locale.ROOT);
    int from = 0;
    while (from <= lower.length() - key.length()) {
      int at = lower.indexOf(key, from);
      if (at < 0) break;
      boolean left = at == 0 || !isWord(lower.charAt(at - 1));
      int end = at + key.length();
      boolean right = end == lower.length() || !isWord(lower.charAt(end));
      if (left && right) return hay.substring(at, end);
      from = at + 1;
    }
    return phrase;
  }

  private static boolean inText(String hay, String phrase) {
    if (hay == null || phrase == null || phrase.isBlank()) return false;
    return containsTerm(hay.toLowerCase(Locale.ROOT), phrase.toLowerCase(Locale.ROOT));
  }

  private static boolean allowedByName(String phrase, String company, String role) {
    String key = phrase.toLowerCase(Locale.ROOT);
    return company.toLowerCase(Locale.ROOT).contains(key) || role.toLowerCase(Locale.ROOT).contains(key);
  }

  private static boolean containsPhrase(String text, String phrase) {
    return text != null && text.toLowerCase(Locale.ROOT).contains(phrase.toLowerCase(Locale.ROOT));
  }

  private static int count(String hay, String needle) {
    if (hay == null || needle == null || needle.isEmpty()) return 0;
    int found = 0;
    int from = 0;
    while (from <= hay.length() - needle.length()) {
      int at = hay.indexOf(needle, from);
      if (at < 0) break;
      found++;
      from = at + needle.length();
    }
    return found;
  }

  private static int words(String text) {
    if (text == null || text.isBlank()) return 0;
    int count = 0;
    Matcher matcher = Pattern.compile("[A-Za-z0-9+#][A-Za-z0-9+#'-]*").matcher(text);
    while (matcher.find()) count++;
    return count;
  }

  private static List<String> splitSentences(String paragraph) {
    List<String> sentences = new ArrayList<>();
    if (paragraph == null || paragraph.isBlank()) return sentences;
    StringBuilder current = new StringBuilder();
    for (int i = 0; i < paragraph.length(); i++) {
      char c = paragraph.charAt(i);
      current.append(c);
      if (c == '.' || c == '!' || c == '?') {
        String sentence = current.toString().strip();
        if (!sentence.isEmpty()) sentences.add(sentence);
        current.setLength(0);
      }
    }
    String rest = current.toString().strip();
    if (!rest.isEmpty()) sentences.add(rest.endsWith(".") ? rest : rest + ".");
    return sentences;
  }

  private static String sentence(String text) {
    String value = text == null ? "" : text.strip().replaceAll("\\s+", " ");
    if (value.isEmpty()) return value;
    char last = value.charAt(value.length() - 1);
    if (last == '.' || last == '!' || last == '?') return value;
    return value + ".";
  }

  private static String candidateName(String cv) {
    if (cv == null) return "";
    for (String raw : cv.split("\\R")) {
      String line = raw.strip();
      if (person(line) && !heading(line)) return line;
    }
    return "";
  }

  private static boolean person(String raw) {
    if (raw == null) return false;
    String[] words = raw.strip().split("\\s+");
    if (words.length < 2 || words.length > 3) return false;
    for (String word : words) {
      if (!word.matches("[A-Z][a-zA-Z'.-]{1,}")) return false;
      if (NOT_A_PERSON.contains(word.toLowerCase(Locale.ROOT))) return false;
    }
    return true;
  }

  private static String emailOf(String cv) {
    if (cv == null) return "";
    Matcher matcher = EMAIL.matcher(cv);
    return matcher.find() ? matcher.group() : "";
  }

  private static boolean heading(String line) {
    return HEADINGS.contains(line.strip().toLowerCase(Locale.ROOT).replaceAll(":$", ""));
  }

  private static String clean(String raw) {
    String text = raw == null ? "" : raw.strip();
    text = text.replaceFirst("^([\\-*•]|\\d+[.)])\\s+", "");
    return text.strip();
  }

  private static String tidy(String line) {
    String text = line == null ? "" : line.strip();
    while (text.endsWith(".") || text.endsWith(";") || text.endsWith(",")) {
      text = text.substring(0, text.length() - 1).strip();
    }
    return text;
  }

  private static boolean containsTerm(String hayLower, String termLower) {
    if (hayLower == null || termLower == null || termLower.isEmpty()) return false;
    int from = 0;
    while (from <= hayLower.length() - termLower.length()) {
      int at = hayLower.indexOf(termLower, from);
      if (at < 0) return false;
      boolean left = at == 0 || !isWord(hayLower.charAt(at - 1));
      int end = at + termLower.length();
      boolean right = end == hayLower.length() || !isWord(hayLower.charAt(end));
      if (left && right) return true;
      from = at + 1;
    }
    return false;
  }

  private static boolean isWord(char c) {
    return Character.isLetterOrDigit(c) || c == '+' || c == '#';
  }

  private static boolean starts(String text, String prefix) {
    return text.regionMatches(true, 0, prefix, 0, prefix.length());
  }

  private static boolean blank(String value) {
    return value == null || value.isBlank();
  }

  private static String joinAnd(List<String> parts) {
    if (parts.isEmpty()) return "";
    if (parts.size() == 1) return parts.get(0);
    if (parts.size() == 2) return parts.get(0) + " and " + parts.get(1);
    return String.join(", ", parts.subList(0, parts.size() - 1)) + ", and " + parts.get(parts.size() - 1);
  }

  private record Hit(int index, int score, String line) {}

  private record Token(String text, int start, int end) {}

  private record Draft(String opening, String whyMe, String whyRole, String closing) {
    String body() {
      return opening.strip() + "\n\n" + whyMe.strip() + "\n\n" + whyRole.strip() + "\n\n" + closing.strip();
    }

    int words() {
      return LetterWriter.words(body());
    }

    Draft withWhyMe(String value) {
      return new Draft(opening, value.strip(), whyRole, closing);
    }

    Draft withWhyRole(String value) {
      return new Draft(opening, whyMe, value.strip(), closing);
    }
  }

  private static final class Materials {
    final String company;
    final String role;
    final String location;
    final String greeting;
    final String name;
    final String email;
    final String spoken;
    final List<String> matches;
    final List<String> directGaps;
    final List<String> foreignSkills;
    final List<String> evidence;
    final List<String> extras = new ArrayList<>();

    Materials(
        String company, String role, String location, String greeting, String name, String email, String spoken,
        List<String> matches, List<String> directGaps, List<String> foreignSkills, List<String> evidence) {
      this.company = company;
      this.role = role;
      this.location = location;
      this.greeting = greeting;
      this.name = name;
      this.email = email;
      this.spoken = spoken;
      this.matches = matches;
      this.directGaps = directGaps;
      this.foreignSkills = foreignSkills;
      this.evidence = evidence;
    }

    String lead() {
      return evidence.isEmpty() ? "the project on my CV" : evidence.get(0);
    }
  }
}
