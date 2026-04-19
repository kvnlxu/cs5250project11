import java.io.*;

public class JackAnalyzer {
    public static void main(String[] args) {
        if (args.length == 0) return;
        File input = new File(args[0]);
        if (input.isDirectory()) {
            for (File f : input.listFiles((d, name) -> name.endsWith(".jack"))) {
                processFile(f.getAbsolutePath());
            }
        } else {
            processFile(input.getAbsolutePath());
        }
    }

    private static void processFile(String path) {
        try {
            String vmPath = path.replace(".jack", ".vm");
            CompilationEngine ce = new CompilationEngine(path, vmPath);
            ce.compileClass();
            System.out.println("Generated VM: " + vmPath);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}