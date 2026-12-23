package com.redline.model.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.google.crypto.tink.InsecureSecretKeyAccess;
import com.google.crypto.tink.KeysetHandle;
import com.google.crypto.tink.TinkJsonProtoKeysetFormat;
import com.google.crypto.tink.aead.AeadConfig;
import com.google.crypto.tink.aead.PredefinedAeadParameters;

/**
 * Control C01: confidencialitat i integritat dels fitxers al disc.
 * La clau es genera a cada execucio: al repositori no n'hi ha cap.
 */
class FileCipherTest {

	private static final byte[] PLAIN = "%PDF-1.7 informe confidencial".getBytes(StandardCharsets.UTF_8);
	private static final String AAD = "engagement:1:file:7";

	private FileCipher cipher;

	@BeforeAll
	static void registerTink() throws GeneralSecurityException {
		AeadConfig.register();
	}

	@BeforeEach
	void setUp() throws GeneralSecurityException {
		cipher = new FileCipher(newKeyset());
	}

	@Test
	void elFitxerXifratNoConteElTextOriginal() throws GeneralSecurityException {
		byte[] encrypted = cipher.encrypt(PLAIN, AAD);

		assertThat(encrypted).isNotEqualTo(PLAIN);
		assertThat(new String(encrypted, StandardCharsets.ISO_8859_1)).doesNotContain("informe confidencial");
	}

	@Test
	void desxifrarTornaElContingutOriginal() throws GeneralSecurityException {
		byte[] encrypted = cipher.encrypt(PLAIN, AAD);

		assertThat(cipher.decrypt(encrypted, AAD)).isEqualTo(PLAIN);
	}

	@Test
	void siSAlteraUnByteNoEsPotDesxifrar() throws GeneralSecurityException {
		byte[] encrypted = cipher.encrypt(PLAIN, AAD);
		encrypted[encrypted.length - 1] ^= 1;

		assertThatThrownBy(() -> cipher.decrypt(encrypted, AAD)).isInstanceOf(GeneralSecurityException.class);
	}

	@Test
	void ambLesDadesDUnAltreEncarrecNoEsPotDesxifrar() throws GeneralSecurityException {
		byte[] encrypted = cipher.encrypt(PLAIN, AAD);

		assertThatThrownBy(() -> cipher.decrypt(encrypted, "engagement:2:file:7"))
				.isInstanceOf(GeneralSecurityException.class);
	}

	@Test
	void ambUnaAltraClauNoEsPotDesxifrar() throws GeneralSecurityException {
		byte[] encrypted = cipher.encrypt(PLAIN, AAD);
		FileCipher other = new FileCipher(newKeyset());

		assertThatThrownBy(() -> other.decrypt(encrypted, AAD)).isInstanceOf(GeneralSecurityException.class);
	}

	@Test
	void senseClauNoEsPotCrear() {
		assertThatThrownBy(() -> new FileCipher(" ")).isInstanceOf(IllegalStateException.class);
	}

	@Test
	void unaClauNoValidaNoSurtAlMissatgeDError() {
		assertThatThrownBy(() -> new FileCipher("clau-secreta-mal-copiada"))
				.isInstanceOf(IllegalStateException.class)
				.hasNoCause()
				.hasMessageNotContaining("clau-secreta");
	}

	private static String newKeyset() throws GeneralSecurityException {
		KeysetHandle handle = KeysetHandle.generateNew(PredefinedAeadParameters.AES256_GCM);
		return TinkJsonProtoKeysetFormat.serializeKeyset(handle, InsecureSecretKeyAccess.get());
	}
}
