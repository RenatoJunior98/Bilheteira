package bilheteira.security;

import org.mindrot.jbcrypt.BCrypt;

/** Password hashing with bcrypt. Plain passwords are never stored or logged. */
public final class Passwords {

	private static final int COST = 12;

	private Passwords() {
	}

	public static String hash(String password) {
		return BCrypt.hashpw(password, BCrypt.gensalt(COST));
	}

	public static boolean verify(String password, String hash) {
		try {
			return BCrypt.checkpw(password, hash);
		} catch (IllegalArgumentException e) { // malformed hash in the database
			return false;
		}
	}
}
