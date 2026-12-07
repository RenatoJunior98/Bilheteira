package bilheteira.service;

/** A rule was broken (e.g. zone full, ticket already refunded). The message is shown to the user. */
public class BusinessException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public BusinessException(String message) {
		super(message);
	}
}
