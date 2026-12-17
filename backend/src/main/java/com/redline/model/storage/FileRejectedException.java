package com.redline.model.storage;

/**
 * Un fitxer no ha passat la validacio. El missatge es pot mostrar a l'usuari:
 * no conte rutes, noms interns ni detalls del servidor.
 */
public class FileRejectedException extends RuntimeException {

	public enum Reason {
		EMPTY("El fitxer es buit."),
		TOO_LARGE("El fitxer supera la mida maxima de 10 MB."),
		TYPE_NOT_ALLOWED("Aquest tipus de fitxer no esta permes."),
		CONTENT_MISMATCH("El contingut del fitxer no correspon a la seva extensio."),
		QUOTA_EXCEEDED("L'organitzacio ha arribat a l'espai maxim de fitxers.");

		private final String message;

		Reason(String message) {
			this.message = message;
		}

		public String message() {
			return message;
		}
	}

	private final Reason reason;

	public FileRejectedException(Reason reason) {
		super(reason.message());
		this.reason = reason;
	}

	public Reason getReason() {
		return reason;
	}
}
