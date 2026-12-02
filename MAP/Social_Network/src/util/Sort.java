package util;

/**
 * How to sort: by which field and in which direction.
 * @param field     one of: first_name, last_name, username
 * @param ascending true = ASC, false = DESC
 */
public record Sort(String field, boolean ascending) {
}
