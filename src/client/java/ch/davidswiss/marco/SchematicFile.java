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

/** Reader for gzip-compressed Litematica NBT schematics. */
public final class SchematicFile {
    public record Material(String blockId, long count) {}
    public record Summary(String name, int regions, long blocks, List<Material> materials) {}
    public record Placement(int x, int y, int z, String blockId, Map<String, String> properties) {}
    public record Blueprint(Summary summary, List<Placement> placements) {}

    private SchematicFile() {}

    public static Summary readLitematic(Path path) throws IOException {
        return readBlueprint(path).summary();
    }

    public static Blueprint readBlueprint(Path path) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(
                new GZIPInputStream(Files.newInputStream(path))))) {
            if (in.readUnsignedByte() != 10) throw new IOException("Kein gzip-NBT-Compound.");
            readString(in);
            Object value = readPayload(in, 10);
            if (!(value instanceof Map<?, ?> root)) throw new IOException("NBT-Wurzel fehlt.");
            Object regionsValue = root.get("Regions");
            if (!(regionsValue instanceof Map<?, ?> regions) || regions.isEmpty())
                throw new IOException("Keine Litematica-Regionen gefunden.");

            Map<String, Long> counts = new LinkedHashMap<>();
            List<Placement> placements = new ArrayList<>();
            int regionCount = 0;
            for (Object regionObject : regions.values()) {
                if (!(regionObject instanceof Map<?, ?> region)) continue;
                if (!(region.get("BlockStatePalette") instanceof List<?> palette)
                        || !(region.get("BlockStates") instanceof long[] states) || palette.isEmpty()) continue;

                List<String> ids = new ArrayList<>();
                List<Map<String, String>> properties = new ArrayList<>();
                for (Object entry : palette) {
                    if (entry instanceof Map<?, ?> block && block.get("Name") instanceof String name) {
                        ids.add(name);
                        Map<String, String> props = new LinkedHashMap<>();
                        if (block.get("Properties") instanceof Map<?, ?> rawProps) {
                            for (var prop : rawProps.entrySet())
                                if (prop.getKey() instanceof String k && prop.getValue() instanceof String v)
                                    props.put(k, v);
                        }
                        properties.add(Map.copyOf(props));
                    } else {
                        ids.add("minecraft:unknown");
                        properties.add(Map.of());
                    }
                }

                long sxRaw = number(((Map<?, ?>) region.get("Size")).get("x"));
                long syRaw = number(((Map<?, ?>) region.get("Size")).get("y"));
                long szRaw = number(((Map<?, ?>) region.get("Size")).get("z"));
                long sx = Math.abs(sxRaw), sy = Math.abs(syRaw), sz = Math.abs(szRaw);
                if (sx == 0 || sy == 0 || sz == 0 || sx > 4096 || sy > 4096 || sz > 4096)
                    throw new IOException("Ungültige oder zu große Region.");
                long volume = Math.multiplyExact(Math.multiplyExact(sx, sy), sz);
                if (volume > 8_000_000L) throw new IOException("Region ist zu groß (Limit: 8 Mio. Blöcke).");
                int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(ids.size() - 1));
                long mask = (1L << bits) - 1L;
                if (volume > ((long) states.length * 64L) / bits + 2L)
                    throw new IOException("BlockState-Daten sind unvollständig.");

                Map<?, ?> pos = region.get("Position") instanceof Map<?, ?> p ? p : Map.of();
                long ox = number(pos.get("x")), oy = number(pos.get("y")), oz = number(pos.get("z"));
                for (long index = 0; index < volume; index++) {
                    long bit = index * bits;
                    int word = (int) (bit >>> 6), offset = (int) (bit & 63);
                    long packed = states[word] >>> offset;
                    if (offset + bits > 64 && word + 1 < states.length)
                        packed |= states[word + 1] << (64 - offset);
                    int paletteIndex = (int) (packed & mask);
                    if (paletteIndex >= ids.size()) continue;
                    String id = ids.get(paletteIndex);
                    if (id.equals("minecraft:air") || id.equals("minecraft:cave_air") || id.equals("minecraft:void_air"))
                        continue;
                    long lx = index % sx;
                    long lz = (index / sx) % sz;
                    long ly = index / (sx * sz);
                    int x = Math.toIntExact(ox + (sxRaw < 0 ? -lx : lx));
                    int y = Math.toIntExact(oy + (syRaw < 0 ? -ly : ly));
                    int z = Math.toIntExact(oz + (szRaw < 0 ? -lz : lz));
                    placements.add(new Placement(x, y, z, id, properties.get(paletteIndex)));
                    counts.merge(id, 1L, Long::sum);
                }
                regionCount++;
            }
            if (regionCount == 0) throw new IOException("Keine lesbaren Regionen.");
            List<Material> materials = counts.entrySet().stream()
                    .map(e -> new Material(e.getKey(), e.getValue()))
                    .sorted((a, b) -> Long.compare(b.count(), a.count())).toList();
            String name = root.get("Metadata") instanceof Map<?, ?> metadata
                    && metadata.get("Name") instanceof String n ? n : path.getFileName().toString();
            Summary summary = new Summary(name, regionCount, placements.size(), materials);
            return new Blueprint(summary, List.copyOf(placements));
        } catch (ArithmeticException ex) {
            throw new IOException("Schematic-Koordinaten oder -Größe sind ungültig.", ex);
        }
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
                int childType = in.readUnsignedByte(), n = checkedLength(in.readInt());
                List<Object> list = new ArrayList<>(n);
                for (int i = 0; i < n; i++) list.add(readPayload(in, childType));
                yield list;
            }
            case 10 -> {
                Map<String, Object> map = new LinkedHashMap<>();
                while (true) {
                    int childType = in.readUnsignedByte();
                    if (childType == 0) break;
                    map.put(readString(in), readPayload(in, childType));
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
        byte[] bytes = new byte[length];
        in.readFully(bytes);
        return new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
    }
}
