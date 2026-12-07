package bilheteira.models;

public enum Role {
	/** Can buy and refund their own tickets. */
	USER,
	/** Can also create events and refund any ticket (box-office staff). */
	ADMIN
}
