package bilheteira.service;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Ticket codes. The old version used the auto-increment ID as the ticket code, so anyone
 * could guess other people's codes (and refund their tickets). Codes are now random:
 * 32^10 ≈ 1.1e15 possibilities.
 */
public final class TicketCodes {

	/** No 0/O or 1/I, so codes are easy to read and type. */
	public static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
	public static final int LENGTH = 10;
	private static final Pattern VALID = Pattern.compile("[" + ALPHABET + "]{" + LENGTH + "}");
	private static final SecureRandom RANDOM = new SecureRandom();

	private TicketCodes() {
	}

	public static String generate() {
		StringBuilder code = new StringBuilder(LENGTH);
		for (int i = 0; i < LENGTH; i++) {
			code.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
		}
		return code.toString();
	}

	/** Trims and upper-cases user input; returns null if it can't be a valid code. */
	public static String normalize(String input) {
		if (input == null) {
			return null;
		}
		String code = input.trim().toUpperCase(Locale.ROOT);
		return VALID.matcher(code).matches() ? code : null;
	}
}
