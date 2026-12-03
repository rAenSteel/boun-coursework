import java.io.IOException;
import java.io.Writer;

// keeps the output chars in an array and gives them to the writer in big pieces
// calling the writer for every small string is slow becuase it locks every time
public class OutputBuffer {

    private final Writer writer;
    private final char[] buffer;
    private int length;

    public OutputBuffer(Writer writer) {
        this.writer = writer;
        this.buffer = new char[1 << 16];
        this.length = 0;
    }

    public void write(String s) throws IOException {
        if (length + s.length() > buffer.length) {
            flush();
            if (s.length() > buffer.length) {
                writer.write(s);    // too long for the array so it goes directly
                return;
            }
        }
        s.getChars(0, s.length(), buffer, length);
        length += s.length();
    }

    public void write(char c) throws IOException {
        if (length == buffer.length) {
            flush();
        }
        buffer[length] = c;
        length++;
    }

    // sends everything in the array to the writer
    public void flush() throws IOException {
        writer.write(buffer, 0, length);
        length = 0;
    }
}
