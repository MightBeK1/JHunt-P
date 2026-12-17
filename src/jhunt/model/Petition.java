package jhunt.model;

/**
 * One job application in the ledger.
 *
 * <p>{@code description} is the pasted job listing. {@code experience} is the
 * experience the listing asks for. Both are scanned for words from Keyword.txt.
 * {@code coverChoice} is {@code yes}, {@code no}, or blank when the question
 * has not been answered. {@code coverLetter} is the letter written for this
 * application. A status other than {@link Status#WATCHING} counts as handed in.
 */
public record Petition(
    String id,
    String company,
    String role,
    String location,
    Status status,
    String applied,
    String salary,
    String url,
    String contact,
    String next,
    String notes,
    String description,
    String experience,
    String coverChoice,
    String coverLetter,
    long updated
) {
  public Petition {
    id = id == null ? "" : id;
    company = company == null ? "" : company;
    role = role == null ? "" : role;
    location = location == null ? "" : location;
    status = status == null ? Status.WATCHING : status;
    applied = applied == null ? "" : applied;
    salary = salary == null ? "" : salary;
    url = url == null ? "" : url;
    contact = contact == null ? "" : contact;
    next = next == null ? "" : next;
    notes = notes == null ? "" : notes;
    description = description == null ? "" : description;
    experience = experience == null ? "" : experience;
    String choice = coverChoice == null ? "" : coverChoice.strip().toLowerCase(java.util.Locale.ROOT);
    coverChoice = choice.equals("yes") || choice.equals("no") ? choice : "";
    coverLetter = coverLetter == null ? "" : coverLetter;
  }

  /** True once the application has been sent, not merely watched. */
  public boolean handedIn() {
    return status != Status.WATCHING;
  }
}
