package dev.doorsdabeater.axiomobile.io;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.GZIPInputStream;

/** Small dependency-free reader for standard gzip-compressed and raw NBT files. */
final class NbtIO {
    private NbtIO() {}

    static Map<String, Object> read(File file) throws IOException {
        try (InputStream raw = new BufferedInputStream(new FileInputStream(file));
             PushbackInputStream push = new PushbackInputStream(raw, 2)) {
            int a = push.read(), b = push.read();
            if (b >= 0) push.unread(b);
            if (a >= 0) push.unread(a);
            InputStream decoded = (a == 0x1f && b == 0x8b) ? new GZIPInputStream(push) : push;
            try (DataInputStream in = new DataInputStream(decoded)) {
                int root = in.readUnsignedByte();
                if (root != 10) throw new IOException("NBT root must be a compound");
                readString(in);
                Object value = payload(in, root);
                @SuppressWarnings("unchecked") Map<String,Object> result = (Map<String,Object>) value;
                return result;
            }
        }
    }

    private static Object payload(DataInputStream in, int type) throws IOException {
        return switch (type) {
            case 1 -> in.readByte();
            case 2 -> in.readShort();
            case 3 -> in.readInt();
            case 4 -> in.readLong();
            case 5 -> in.readFloat();
            case 6 -> in.readDouble();
            case 7 -> { int n = checkedLength(in.readInt()); byte[] a = new byte[n]; in.readFully(a); yield a; }
            case 8 -> readString(in);
            case 9 -> {
                int child = in.readUnsignedByte(), n = checkedLength(in.readInt());
                List<Object> list = new ArrayList<>(n);
                for (int i=0;i<n;i++) list.add(payload(in, child));
                yield list;
            }
            case 10 -> {
                Map<String,Object> map = new LinkedHashMap<>();
                while (true) {
                    int child = in.readUnsignedByte();
                    if (child == 0) break;
                    String name = readString(in);
                    map.put(name, payload(in, child));
                }
                yield map;
            }
            case 11 -> { int n=checkedLength(in.readInt()); int[] a=new int[n]; for(int i=0;i<n;i++)a[i]=in.readInt(); yield a; }
            case 12 -> { int n=checkedLength(in.readInt()); long[] a=new long[n]; for(int i=0;i<n;i++)a[i]=in.readLong(); yield a; }
            default -> throw new IOException("Unsupported NBT tag: " + type);
        };
    }

    private static int checkedLength(int n) throws IOException {
        if (n < 0 || n > 16_777_216) throw new IOException("NBT array/list length out of bounds: " + n);
        return n;
    }
    private static String readString(DataInputStream in) throws IOException {
        int n = in.readUnsignedShort();
        byte[] bytes = new byte[n];
        in.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
