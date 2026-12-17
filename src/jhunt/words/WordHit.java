package jhunt.words;

/** One row in the word bank: how often a term showed up, and whether a listing taught it to us. */
public record WordHit(String term, int count, boolean discovered) {}
