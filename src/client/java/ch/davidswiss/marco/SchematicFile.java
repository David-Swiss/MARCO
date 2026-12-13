package ch.davidswiss.marco;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Read-only parser for the standard Litematica .litematic NBT layout.
 * It extracts palette/material counts; it never edits the world.
 */
public final class SchematicFile {
    public record Material(String blockId, long count) {}
    public record Summary(String name, int regions, long blocks, List<Material> materials) {}

    private SchematicFile() {}

    public static Summary readLitematic(Path path) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(
                new GZIPInputStream(Files.newInputStream(path))))) {
            int rootType = in.readUnsignedByte();
            if (rootType != 10) throw new IOException("Datei ist kein gültiges komprimiertes NBT-Compound.");
            readString(in); // root name
            Object rootValue = readPayload(in, 10);
            if (!(rootValue instanceof Map<?, ?> root)) throw new IOException("NBT-Wurzel fehlt.");

            Object regionsValue = root.get("Regions");
            if (!(regionsValue instanceof Map<?, ?> regions) || regions.isEmpty()) {
                throw new IOException("Die Datei enthält keine Litematica-Regionen.");
            }

            Map<String, Long> counts = new LinkedHashMap<>();
            long totalBlocks = 0;
            int regionCount = 0;
            for (Object regionObject : regions.values()) {
                if (!(regionObject instanceof Map<?, ?> region)) continue;
                Object paletteObject = region.get("BlockStatePalette");
                Object statesObject = region.get("BlockStates");
                if (!(paletteObject instanceof List<?> palette) || !(statesObject instanceof long[] states)
                        || palette.isEmpty()) continue;

                List<String> blockIds = new ArrayList<>();
                for (Object entry : palette) {
                    if (entry instanceof Map<?, ?> block && block.get("Name") instanceof String name) {
                        blockIds.add(name);
                    } else {
                        blockIds.add("minecraft:unknown");
                    }
                }
                int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(blockIds.size() - 1));
                long mask = (1L << bits) - 1L;
                Object sizeObject = region.get("Size");
                long volume = volume(sizeObject);
                if (volume <= 0) continue;
                long available = (long) states.length * 64L;
                if (volume > available / bits + 2) {
                    throw new IOException("BlockState-Daten sind unvollständig oder beschädigt.");
                }

                for (long index = 0; index < volume; index++) {
                    long bitIndex = index * bits;
                    int word = (int) (bitIndex >>> 6);
                    int offset = (int) (bitIndex & 63);
                    long value = states[word] >>> offset;
                    if (offset + bits > 64 && word + 1 < states.length) {
                        value |= states[word + 1] << (64 - offset);
                    }
                    int paletteIndex = (int) (value & mask);
                    if (paletteIndex < blockIds.size()) {
                        String id = blockIds.get(paletteIndex);
                        if (!"minecraft:air".equals(id) && !"minecraft:cave_air".equals(id)
                                && !"minecraft:void_air".equals(id)) {
                            counts.merge(id, 1L, Long::sum);
                            totalBlocks++;
                        }
                    }
                }
                regionCount++;
            }
            if (regionCount == 0) throw new IOException("Keine lesbaren Regionen oder Blockdaten gefunden.");

            List<Material> materials = counts.entrySet().stream()
                    .map(e -> new Material(e.getKey(), e.getValue()))
                    .sorted((a, b) -> Long.compare(b.count(), a.count()))
                    .toList();
            String name = root.get("Metadata") instanceof Map<?, ?> metadata
                    && metadata.get("Name") instanceof String value ? value : path.getFileName().toString();
            return new Summary(name, regionCount, totalBlocks, materials);
        }
    }

    private static long volume(Object sizeObject) {
        if (!(sizeObject instanceof Map<?, ?> size)) return 0;
        long x = Math.abs(number(size.get("x")));
        long y = Math.abs(number(size.get("y")));
        long z = Math.abs(number(size.get("z")));
        if (x == 0 || y == 0 || z == 0 || x > 1_000_000 || y > 1_000_000 || z > 1_000_000) return 0;
        try { return Math.multiplyExact(Math.multiplyExact(x, y), z); }
        catch (ArithmeticException ignored) { return 0; }
    }

    private static long number(Object value) {
        return value instanceof Number n ? n.longValue() : 0;
    }

    private static Object readPayload(DataInputStream in, int type) throws IOException {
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
                int childType = in.readUnsignedByte();
                int n = checkedLength(in.readInt());
                List<Object> list = new ArrayList<>(n);
                for (int i = 0; i < n; i++) list.add(readPayload(in, childType));
                yield list;
            }
            case 10 -> {
                Map<String, Object> map = new LinkedHashMap<>();
                while (true) {
                    int childType = in.readUnsignedByte();
                    if (childType == 0) break;
                    String name = readString(in);
                    map.put(name, readPayload(in, childType));
                }
                yield map;
            }
            case 11 -> {
                int n = checkedLength(in.readInt()); int[] a = new int[n];
                for (int i = 0; i < n; i++) a[i] = in.readInt();
                yield a;
            }
            case 12 -> {
                int n = checkedLength(in.readInt()); long[] a = new long[n];
                for (int i = 0; i < n; i++) a[i] = in.readLong();
                yield a;
            }
            default -> throw new IOException("Unbekannter NBT-Tag: " + type);
        };
    }

    private static int checkedLength(int length) throws IOException {
        if (length < 0 || length > 16_000_000) throw new IOException("Ungültige NBT-Datenlänge.");
        return length;
    }

    private static String readString(DataInputStream in) throws IOException {
        int length = in.readUnsignedShort();
        if (length > 32767) throw new IOException("NBT-String ist zu lang.");
        byte[] bytes = new byte[length];
        in.readFully(bytes);
        return new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
    }
}
