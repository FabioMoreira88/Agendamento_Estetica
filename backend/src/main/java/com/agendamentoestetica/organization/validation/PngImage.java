package com.agendamentoestetica.organization.validation;

import java.nio.ByteBuffer;

/** Confere pelo conteúdo, porque o nome e o tipo informados no envio podem ser falsos. */
public final class PngImage {

    public static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final int MAX_SIDE = 2000;

    private static final long SIGNATURE = 0x89504E470D0A1A0AL;
    private static final int HEADER_CHUNK = 0x49484452;
    private static final int HEADER_BYTES = 24;

    private PngImage() {}

    public static boolean isValid(byte[] content) {
        if (content.length < HEADER_BYTES || content.length > MAX_BYTES) {
            return false;
        }
        ByteBuffer header = ByteBuffer.wrap(content);
        long signature = header.getLong();
        header.getInt();
        return signature == SIGNATURE
                && header.getInt() == HEADER_CHUNK
                && isSide(header.getInt())
                && isSide(header.getInt());
    }

    private static boolean isSide(int pixels) {
        return pixels > 0 && pixels <= MAX_SIDE;
    }
}
