package com.redline.model.crypto;

import java.security.GeneralSecurityException;

/**
 * Xifra i desxifra el contingut dels fitxers (C01).
 * De moment nomes hi ha la forma de la classe: les proves de FileCipherTest descriuen que ha de fer.
 */
public class FileCipher {

	public FileCipher(String keysetJson) {
	}

	public byte[] encrypt(byte[] plain, String associatedData) throws GeneralSecurityException {
		throw new UnsupportedOperationException("Encara no implementat");
	}

	public byte[] decrypt(byte[] encrypted, String associatedData) throws GeneralSecurityException {
		throw new UnsupportedOperationException("Encara no implementat");
	}
}
