package jhunt.model;

/**
 * Where an application sits.
 *
 * <p>Watching is the only status that does not count as handed in. The loading
 * bar, the chapel art, and the seal at 40 all use that same rule.
 */
public enum Status {
  WATCHING("Watching"),
  APPLIED("Applied"),
  INTERVIEW("Interview"),
  OFFER("Offer"),
  DECLINED("Declined"),
  WITHDRAWN("Withdrawn");

  private final String label;

  Status(String label) {
    this.label = label;
  }

  public String label() {
    return label;
  }

  /** Still in play: watched, sent, in conversation, or offered. */
  public boolean open() {
    return this == WATCHING || this == APPLIED || this == INTERVIEW || this == OFFER;
  }
}
