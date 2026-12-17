package jhunt.words;

import java.util.List;

/**
 * How a CV lines up with one job's requirements.
 *
 * <p>{@code percent} is the share of requirement terms that also appear in the
 * CV. 80 and above is a match, 50 and above is a partial match, and anything
 * lower falls short. {@code missing} is what the CV does not say.
 */
public record CvMatch(int percent, List<String> matched,
     List<String> missing, boolean requirementsEmpty) {}
