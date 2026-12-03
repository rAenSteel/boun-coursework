import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;

// entry point first argument is the input file and second one is the output file
public class Main {
    public static void main(String[] args) {
        if (args.length != 2) {
            java.lang.System.err.println("Usage: java Main <input file> <output file>");
            return;
        }

        // we read all lines first so we can know every house size before the commands run
        ArrayList<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(args[0]))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
        } catch (IOException exception) {
            java.lang.System.err.println("File operation failed: " + exception.getMessage());
            return;
        }

        // sizes of all add commands are used to make the size groups
        long[] sizes = new long[lines.size()];
        int n = 0;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.startsWith("Add")) {
                long size = lastNumber(line);
                if (size >= 0) {
                    sizes[n] = size;
                    n++;
                }
            }
        }
        SizeGroups groups = new SizeGroups(sizes, n);

        try (FileWriter writer = new FileWriter(args[1])) {
            OutputBuffer out = new OutputBuffer(writer);
            Agency agency = new Agency(groups, n, out);
            for (int i = 0; i < lines.size(); i++) {
                String[] parts = split(lines.get(i));
                if (parts.length > 0) {
                    run(agency, parts);
                }
            }
            out.flush();
        } catch (IOException exception) {
            java.lang.System.err.println("File operation failed: " + exception.getMessage());
        }
    }

    // reads the number at the end of the line it gives minus 1 if there is no number
    private static long lastNumber(String line) {
        int end = line.length();
        while (end > 0 && line.charAt(end - 1) <= ' ') {
            end--;
        }
        int start = end;
        while (start > 0 && line.charAt(start - 1) >= '0' && line.charAt(start - 1) <= '9') {
            start--;
        }
        if (start == end || end - start > 18) {
            return -1;
        }
        return Long.parseLong(line.substring(start, end));
    }

    // looks at the first word and calls the right command
    private static void run(Agency agency, String[] p) throws IOException {
        String command = p[0];
        try {
            if (command.equals("Update") && p.length == 3) {
                agency.update(p[1], Long.parseLong(p[2]));
            } else if (command.equals("Add") && p.length == 4) {
                agency.add(p[1], Long.parseLong(p[2]), Long.parseLong(p[3]));
            } else if (command.equals("Search") && p.length == 5) {
                agency.search(p[1], Long.parseLong(p[2]), Long.parseLong(p[3]), Long.parseLong(p[4]));
            } else if (command.equals("Close") && p.length == 2) {
                agency.close(p[1]);
            } else if (command.equals("Remove") && p.length == 2) {
                agency.remove(p[1]);
            } else if (command.equals("Buy") && p.length == 3) {
                agency.buy(p[1], Long.parseLong(p[2]));
            } else if (command.equals("Count") && p.length == 1) {
                agency.count();
            } else if (command.equals("TotalPrice") && p.length == 3) {
                agency.totalPrice(Long.parseLong(p[1]), Long.parseLong(p[2]));
            } else {
                agency.error();     // unknown command or wrong format
            }
        } catch (NumberFormatException exception) {
            agency.error();         // a number in the line is not a real number
        }
    }

    // splits the line into words by spaces we dont use string split
    private static String[] split(String line) {
        int length = line.length();
        int words = 0;
        for (int i = 0; i < length; i++) {
            if (line.charAt(i) > ' ' && (i == 0 || line.charAt(i - 1) <= ' ')) {
                words++;
            }
        }
        String[] parts = new String[words];
        int k = 0;
        int i = 0;
        while (i < length) {
            while (i < length && line.charAt(i) <= ' ') {
                i++;
            }
            int start = i;
            while (i < length && line.charAt(i) > ' ') {
                i++;
            }
            if (start < i) {
                parts[k] = line.substring(start, i);
                k++;
            }
        }
        return parts;
    }
}
