package net.minecraft.network;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * TEST STUB of vanilla FriendlyByteBuf, reproducing the documented limits of writeUtf/readUtf:
 * writeUtf throws EncoderException when s.length() > max (message "String too big (was N characters, max M)")
 * or when the UTF-8 encoding exceeds max*3 bytes. This is the behaviour of Minecraft 1.20.1 as known to the auditor;
 * the real class could not be loaded offline.
 */
public class FriendlyByteBuf {
    public static class EncoderException extends RuntimeException { public EncoderException(String m) { super(m); } }
    public static class DecoderException extends RuntimeException { public DecoderException(String m) { super(m); } }

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private byte[] in; private int pos;

    public FriendlyByteBuf() {}
    public FriendlyByteBuf(byte[] data) { this.in = data; }
    public byte[] toByteArray() { return out.toByteArray(); }
    public FriendlyByteBuf asReader() { return new FriendlyByteBuf(out.toByteArray()); }

    public FriendlyByteBuf writeBoolean(boolean v) { out.write(v ? 1 : 0); return this; }
    public FriendlyByteBuf writeInt(int v) { for (int i = 3; i >= 0; i--) out.write((v >>> (i * 8)) & 0xFF); return this; }
    public FriendlyByteBuf writeLong(long v) { for (int i = 7; i >= 0; i--) out.write((int) ((v >>> (i * 8)) & 0xFF)); return this; }
    public FriendlyByteBuf writeUUID(UUID id) { writeLong(id.getMostSignificantBits()); writeLong(id.getLeastSignificantBits()); return this; }
    public FriendlyByteBuf writeVarInt(int v) {
        while ((v & -128) != 0) { out.write((v & 127) | 128); v >>>= 7; }
        out.write(v); return this;
    }
    public FriendlyByteBuf writeUtf(String s) { return writeUtf(s, 32767); }
    public FriendlyByteBuf writeUtf(String s, int max) {
        if (s.length() > max) throw new EncoderException("String too big (was " + s.length() + " characters, max " + max + ")");
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        int maxBytes = max * 3;
        if (bytes.length > maxBytes) throw new EncoderException("String too big (was " + bytes.length + " bytes encoded, max " + maxBytes + ")");
        writeVarInt(bytes.length); out.write(bytes, 0, bytes.length); return this;
    }

    public boolean readBoolean() { return in[pos++] != 0; }
    public int readInt() { int v = 0; for (int i = 0; i < 4; i++) v = (v << 8) | (in[pos++] & 0xFF); return v; }
    public long readLong() { long v = 0; for (int i = 0; i < 8; i++) v = (v << 8) | (in[pos++] & 0xFFL); return v; }
    public UUID readUUID() { return new UUID(readLong(), readLong()); }
    public int readVarInt() { int v = 0, shift = 0; byte b; do { b = in[pos++]; v |= (b & 127) << shift; shift += 7; } while ((b & 128) != 0); return v; }
    public String readUtf(int max) {
        int len = readVarInt();
        if (len > max * 3) throw new DecoderException("The received encoded string buffer length is longer than maximum allowed (" + len + " > " + max * 3 + ")");
        String s = new String(in, pos, len, StandardCharsets.UTF_8); pos += len;
        if (s.length() > max) throw new DecoderException("The received string length is longer than maximum allowed (" + s.length() + " > " + max + ")");
        return s;
    }
}
