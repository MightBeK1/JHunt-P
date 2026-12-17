package jhunt.store;

import java.util.ArrayList;
import java.util.List;
import jhunt.model.Petition;
import jhunt.model.Status;

/**
 * Reads and writes the petition list without a JSON library.
 *
 * <p>Unknown keys are skipped, so an older file still loads. Strings keep
 * quotes, newlines, and characters such as £. {@code description} is the pasted
 * job listing and {@code experience} is what that listing asks for.
 * {@code coverChoice} and {@code coverLetter} record the cover-letter answer.
 */
final class JsonPetitions {
  private JsonPetitions() {}

  static String write(List<Petition> items) {
    StringBuilder out = new StringBuilder();
    out.append("{\n  \"petitions\": [\n");
    for (int n = 0; n < items.size(); n++) {
      Petition p = items.get(n);
      out.append("    {\n");
      field(out, "id", p.id(), true);
      field(out, "company", p.company(), true);
      field(out, "role", p.role(), true);
      field(out, "location", p.location(), true);
      field(out, "status", p.status().name(), true);
      field(out, "applied", p.applied(), true);
      field(out, "salary", p.salary(), true);
      field(out, "url", p.url(), true);
      field(out, "contact", p.contact(), true);
      field(out, "next", p.next(), true);
      field(out, "notes", p.notes(), true);
      field(out, "description", p.description(), true);
      field(out, "experience", p.experience(), true);
      field(out, "coverChoice", p.coverChoice(), true);
      field(out, "coverLetter", p.coverLetter(), true);
      out.append("      \"updated\": ").append(p.updated()).append("\n");
      out.append("    }");
      if (n + 1 < items.size()) out.append(",");
      out.append("\n");
    }
    out.append("  ]\n}\n");
    return out.toString();
  }

  private static void field(StringBuilder out, String key, String value, boolean comma) {
    out.append("      \"").append(key).append("\": ").append(quote(value));
    if (comma) out.append(",");
    out.append("\n");
  }

  static String quote(String raw) {
    StringBuilder b = new StringBuilder(raw.length() + 2);
    b.append('"');
    for (int i = 0; i < raw.length(); i++) {
      char c = raw.charAt(i);
      switch (c) {
        case '"' -> b.append("\\\"");
        case '\\' -> b.append("\\\\");
        case '\n' -> b.append("\\n");
        case '\r' -> b.append("\\r");
        case '\t' -> b.append("\\t");
        default -> {
          if (c < 0x20) b.append(String.format("\\u%04x", (int) c));
          else b.append(c);
        }
      }
    }
    b.append('"');
    return b.toString();
  }

  static List<Petition> read(String text) {
    if (text.startsWith("\uFEFF")) text = text.substring(1);
    Cursor c = new Cursor(text);
    c.skip();
    c.expect('{');
    List<Petition> found = null;
    c.skip();
    if (c.peek() != '}') {
      while (true) {
        String key = c.string();
        c.expect(':');
        if ("petitions".equals(key)) found = c.petitions();
        else c.skipValue();
        c.skip();
        if (c.peek() == ',') {
          c.i++;
          continue;
        }
        break;
      }
    }
    c.expect('}');
    c.skip();
    if (c.i != c.s.length()) throw new IllegalArgumentException("Trailing ledger data.");
    if (found == null) throw new IllegalArgumentException("The ledger has no petitions.");
    return found;
  }

  /** Walks the JSON one character at a time. */
  private static final class Cursor {
    private final String s;
    private int i;

    Cursor(String s) {
      this.s = s;
    }

    void skip() {
      while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
    }

    char peek() {
      skip();
      return i < s.length() ? s.charAt(i) : 0;
    }

    void expect(char want) {
      skip();
      if (i >= s.length() || s.charAt(i) != want) {
        throw new IllegalArgumentException("Expected " + want + " in the ledger.");
      }
      i++;
    }

    String string() {
      skip();
      expect('"');
      StringBuilder b = new StringBuilder();
      while (i < s.length()) {
        char ch = s.charAt(i++);
        if (ch == '"') return b.toString();
        if (ch != '\\') {
          b.append(ch);
          continue;
        }
        if (i >= s.length()) break;
        char e = s.charAt(i++);
        switch (e) {
          case '"', '\\', '/' -> b.append(e);
          case 'b' -> b.append('\b');
          case 'f' -> b.append('\f');
          case 'n' -> b.append('\n');
          case 'r' -> b.append('\r');
          case 't' -> b.append('\t');
          case 'u' -> {
            if (i + 4 > s.length()) throw new IllegalArgumentException("Bad escape in the ledger.");
            b.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
            i += 4;
          }
          default -> throw new IllegalArgumentException("Bad escape in the ledger.");
        }
      }
      throw new IllegalArgumentException("A string in the ledger was not closed.");
    }

    long number() {
      skip();
      int start = i;
      if (i < s.length() && s.charAt(i) == '-') i++;
      if (i >= s.length() || !Character.isDigit(s.charAt(i))) {
        throw new IllegalArgumentException("Expected a number in the ledger.");
      }
      while (i < s.length() && Character.isDigit(s.charAt(i))) i++;
      return Long.parseLong(s.substring(start, i));
    }

    List<Petition> petitions() {
      expect('[');
      List<Petition> list = new ArrayList<>();
      if (peek() == ']') {
        i++;
        return list;
      }
      while (true) {
        Petition p = petition();
        if (p != null) list.add(p);
        if (peek() == ',') {
          i++;
          continue;
        }
        break;
      }
      expect(']');
      return list;
    }

    Petition petition() {
      expect('{');
      String id = "";
      String company = "";
      String role = "";
      String location = "";
      String status = "WATCHING";
      String applied = "";
      String salary = "";
      String url = "";
      String contact = "";
      String next = "";
      String notes = "";
      String description = "";
      String experience = "";
      String coverChoice = "";
      String coverLetter = "";
      long updated = 0;
      if (peek() == '}') {
        i++;
        return null;
      }
      while (true) {
        String key = string();
        expect(':');
        switch (key) {
          case "id" -> id = string();
          case "company" -> company = string();
          case "role" -> role = string();
          case "location" -> location = string();
          case "status" -> status = string();
          case "applied" -> applied = string();
          case "salary" -> salary = string();
          case "url" -> url = string();
          case "contact" -> contact = string();
          case "next" -> next = string();
          case "notes" -> notes = string();
          case "description" -> description = string();
          case "experience" -> experience = string();
          case "coverChoice" -> coverChoice = string();
          case "coverLetter" -> coverLetter = string();
          case "updated" -> updated = number();
          default -> skipValue();
        }
        if (peek() == ',') {
          i++;
          continue;
        }
        break;
      }
      expect('}');
      if (id.isBlank()) return null;
      Status parsed;
      try {
        parsed = Status.valueOf(status);
      } catch (IllegalArgumentException ex) {
        parsed = Status.WATCHING;
      }
      return new Petition(id, company, role, location, parsed, applied, salary, url, contact, next, notes, description, experience, coverChoice, coverLetter, updated);
    }

    void skipValue() {
      char c = peek();
      if (c == '"') {
        string();
        return;
      }
      if (c == '{') {
        expect('{');
        if (peek() == '}') {
          i++;
          return;
        }
        while (true) {
          string();
          expect(':');
          skipValue();
          if (peek() == ',') {
            i++;
            continue;
          }
          break;
        }
        expect('}');
        return;
      }
      if (c == '[') {
        expect('[');
        if (peek() == ']') {
          i++;
          return;
        }
        while (true) {
          skipValue();
          if (peek() == ',') {
            i++;
            continue;
          }
          break;
        }
        expect(']');
        return;
      }
      if (c == '-' || Character.isDigit(c)) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("-?(?:0|[1-9][0-9]*)(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?").matcher(s);
        m.region(i, s.length());
        if (!m.lookingAt()) throw new IllegalArgumentException("Invalid number.");
        i = m.end();
        return;
      }
      if (c == 't' || c == 'f' || c == 'n') {
        String literal = c == 't' ? "true" : c == 'f' ? "false" : "null";
        if (!s.startsWith(literal, i)) throw new IllegalArgumentException("Invalid literal.");
        i += literal.length();
        return;
      }
      throw new IllegalArgumentException("The ledger has a value that could not be read.");
    }
  }
}
