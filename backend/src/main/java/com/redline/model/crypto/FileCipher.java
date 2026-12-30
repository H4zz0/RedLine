package com.redline.model.crypto;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.google.crypto.tink.Aead;
import com.google.crypto.tink.InsecureSecretKeyAccess;
import com.google.crypto.tink.KeysetHandle;
import com.google.crypto.tink.RegistryConfiguration;
import com.google.crypto.tink.TinkJsonProtoKeysetFormat;
import com.google.crypto.tink.aead.AeadConfig;

/**
 * Xifra i desxifra el contingut dels fitxers amb AES-256-GCM de Google Tink (C01).
 *
 * - La clau es un keyset de Tink en JSON i ve de la variable d'entorn REDLINE_FILE_KEYSET. Mai s'escriu a cap log ni fitxer.
 * - Les dades associades no es xifren, pero han de ser les mateixes en xifrar i en desxifrar.
 * - Si el contingut, la clau o les dades associades no quadren, desxifrar falla: mai torna un contingut alterat.
 */
@Component
public class FileCipher {

	private final Aead aead;

	public FileCipher(@Value("${REDLINE_FILE_KEYSET:}") String keysetJson) {
		if (keysetJson == null || keysetJson.isBlank()) {
			throw new IllegalStateException(
					"Falta la variable d'entorn REDLINE_FILE_KEYSET (clau per xifrar els fitxers). "
							+ "Es pot crear amb backend/scripts/genera-clau-fitxers.ps1.");
		}
		this.aead = loadKey(keysetJson);
	}

	public byte[] encrypt(byte[] plain, String associatedData) throws GeneralSecurityException {
		return aead.encrypt(plain, associatedData.getBytes(StandardCharsets.UTF_8));
	}

	public byte[] decrypt(byte[] encrypted, String associatedData) throws GeneralSecurityException {
		return aead.decrypt(encrypted, associatedData.getBytes(StandardCharsets.UTF_8));
	}

	private static Aead loadKey(String keysetJson) {
		try {
			AeadConfig.register();
			KeysetHandle handle = TinkJsonProtoKeysetFormat.parseKeyset(keysetJson, InsecureSecretKeyAccess.get());
			return handle.getPrimitive(RegistryConfiguration.get(), Aead.class);
		}
		catch (GeneralSecurityException | RuntimeException e) {
			// No s'hi adjunta l'error original: podria portar trossos de la clau i acabar al log.
			throw new IllegalStateException("La variable d'entorn REDLINE_FILE_KEYSET no te una clau valida.");
		}
	}
}