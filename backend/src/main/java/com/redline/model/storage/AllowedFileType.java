package com.redline.model.storage;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import com.redline.model.entity.FileKind;

/**
 * Tipus de fitxer acceptats. El tipus es decideix al servidor a partir de l'extensio
 * i es confirma mirant els primers bytes del contingut. Mai es confia en el tipus que envia el navegador.
 */
public enum AllowedFileType {

	PDF("application/pdf", List.of("pdf"), new byte[] { '%', 'P', 'D', 'F', '-' }),
	PNG("image/png", List.of("png"), new byte[] { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A }),
	JPEG("image/jpeg", List.of("jpg", "jpeg"), new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF }),
	TXT("text/plain", List.of("txt"), null);

	private final String mimeType;
	private final List<String> extensions;
	private final byte[] signature;

	AllowedFileType(String mimeType, List<String> extensions, byte[] signature) {
		this.mimeType = mimeType;
		this.extensions = extensions;
		this.signature = signature;
	}

	public String mimeType() {
		return mimeType;
	}

	/** Tipus permesos per a cada classe de fitxer. L'autoritzacio i l'informe nomes poden ser PDF. */
	public static Set<AllowedFileType> allowedFor(FileKind kind) {
		return switch (kind) {
			case AUTORITZACIO, INFORME -> EnumSet.of(PDF);
			case EVIDENCIA -> EnumSet.of(PDF, PNG, JPEG, TXT);
		};
	}

	public static Optional<AllowedFileType> fromFileName(String fileName) {
		int dot = fileName.lastIndexOf('.');
		if (dot < 0 || dot == fileName.length() - 1) {
			return Optional.empty();
		}
		String extension = fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
		for (AllowedFileType type : values()) {
			if (type.extensions.contains(extension)) {
				return Optional.of(type);
			}
		}
		return Optional.empty();
	}

	/** Comprova que el contingut es realment d'aquest tipus. */
	public boolean matches(byte[] content) {
		if (signature != null) {
			if (content.length < signature.length) {
				return false;
			}
			for (int i = 0; i < signature.length; i++) {
				if (content[i] != signature[i]) {
					return false;
				}
			}
			return true;
		}
		// Text: UTF-8 valid i sense bytes nuls (un binari canviat de nom no passa).
		for (byte b : content) {
			if (b == 0) {
				return false;
			}
		}
		try {
			StandardCharsets.UTF_8.newDecoder()
					.onMalformedInput(CodingErrorAction.REPORT)
					.onUnmappableCharacter(CodingErrorAction.REPORT)
					.decode(ByteBuffer.wrap(content));
			return true;
		}
		catch (CharacterCodingException e) {
			return false;
		}
	}
}
