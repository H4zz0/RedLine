package com.redline.file;

/** Un fitxer llest per enviar: nom net per a la capcalera, tipus desat i contingut. */
public record DownloadedFile(String fileName, String mimeType, byte[] content) {
}
