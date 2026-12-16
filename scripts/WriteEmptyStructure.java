import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.GZIPOutputStream;

/** 3x3x3 の床付き空構造を、GameTest用のgzip NBTとして書く。 */
public final class WriteEmptyStructure {
    public static void main(String[] args) throws IOException {
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(raw);
        out.writeByte(10);
        out.writeUTF("");
        writeIntList(out, "size", 3, 3, 3);
        writeEmptyList(out, "entities");
        writeBlocks(out);
        writePalette(out);
        out.writeByte(3);
        out.writeUTF("DataVersion");
        out.writeInt(3955);
        out.writeByte(0);
        out.flush();
        Path path = Path.of(args[0]);
        Files.createDirectories(path.getParent());
        try (OutputStream file = new GZIPOutputStream(Files.newOutputStream(path))) {
            file.write(raw.toByteArray());
        }
    }

    private static void writeBlocks(DataOutputStream out) throws IOException {
        out.writeByte(9);
        out.writeUTF("blocks");
        out.writeByte(10);
        out.writeInt(27);
        for (int y = 0; y < 3; y++) {
            for (int z = 0; z < 3; z++) {
                for (int x = 0; x < 3; x++) {
                    int state = y == 0 ? 0 : 1;
                    writeIntList(out, "pos", x, y, z);
                    out.writeByte(3);
                    out.writeUTF("state");
                    out.writeInt(state);
                    out.writeByte(0);
                }
            }
        }
    }

    private static void writePalette(DataOutputStream out) throws IOException {
        out.writeByte(9);
        out.writeUTF("palette");
        out.writeByte(10);
        out.writeInt(2);
        writeName(out, "minecraft:stone");
        writeName(out, "minecraft:air");
    }

    private static void writeName(DataOutputStream out, String name) throws IOException {
        out.writeByte(8);
        out.writeUTF("Name");
        out.writeUTF(name);
        out.writeByte(0);
    }

    private static void writeIntList(DataOutputStream out, String name, int... values) throws IOException {
        out.writeByte(9);
        out.writeUTF(name);
        out.writeByte(3);
        out.writeInt(values.length);
        for (int value : values) {
            out.writeInt(value);
        }
    }

    private static void writeEmptyList(DataOutputStream out, String name) throws IOException {
        out.writeByte(9);
        out.writeUTF(name);
        out.writeByte(0);
        out.writeInt(0);
    }
}
