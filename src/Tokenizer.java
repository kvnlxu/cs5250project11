import java.io.*;
import java.util.*;
import java.util.regex.*;

public class Tokenizer {
    private static final Pattern KEYWORDS = Pattern.compile("^(class|constructor|method|function|field|static|var|int|char|boolean|void|true|false|null|this|let|do|if|else|while|return)$");
    private static final Pattern SYMBOLS = Pattern.compile("^([{}()\\[\\].,;+\\-*/&|<>=~])$");
    private static final Pattern INTS = Pattern.compile("^\\d+$");
    private static final Pattern STRINGS = Pattern.compile("^\"[^\"\\n\\r]*\"$");

    private BufferedReader inputFile;
    private PrintWriter xmlFile;
    private String currentLine;
    private List<String> commands;
    private int currentIndex;
    private String currentCommand;

    public Tokenizer(String filePath, PrintWriter xmlFile) throws IOException {
        this.inputFile = new BufferedReader(new FileReader(filePath));
        this.xmlFile = xmlFile;
        this.commands = new ArrayList<>();
        this.currentIndex = 0;
        this.currentCommand = "";
    }

    public String getCurrentCommand() { return currentCommand; }

    public boolean hasMoreLines() throws IOException {
        return inputFile.ready() || (commands != null && currentIndex < commands.size());
    }

    private void deleteComments() throws IOException {
        if (currentLine == null) return;
        while (currentLine.contains("/*")) {
            if (currentLine.contains("*/")) {
                currentLine = currentLine.replaceAll("/\\*.*?\\*/", "");
            } else {
                while (currentLine != null && !currentLine.contains("*/")) {
                    currentLine = inputFile.readLine();
                }
                currentLine = (currentLine != null) ? currentLine.replaceAll(".*?\\*/", "") : "";
            }
        }
    }

    public String lineAdvance() throws IOException {
        String line;
        while ((line = inputFile.readLine()) != null) {
            currentLine = line.trim().replaceAll("//.*", "");
            deleteComments();
            if (currentLine != null && !currentLine.isEmpty()) return currentLine;
        }
        return null;
    }

    public boolean endOfFile() throws IOException {
        return !inputFile.ready() && (currentIndex >= commands.size());
    }

    public String advance() throws IOException {
        if (currentIndex >= commands.size()) {
            currentLine = lineAdvance();
            if (currentLine == null) return null;
            currentIndex = 0;
            splitLine();
        }
        currentCommand = commands.get(currentIndex++);
        return currentCommand;
    }

    public String peek() {
        return (currentIndex < commands.size()) ? commands.get(currentIndex) : null;
    }

    public void writeCommand() {
        String type = commandType();
        String val = currentCommand;
        if (type.equals("stringConstant")) val = val.substring(1, val.length() - 1);
        val = val.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
        xmlFile.println("<" + type + "> " + val + " </" + type + ">");
    }

    public String commandType() {
        if (KEYWORDS.matcher(currentCommand).matches()) return "keyword";
        if (SYMBOLS.matcher(currentCommand).matches()) return "symbol";
        if (INTS.matcher(currentCommand).matches()) return "integerConstant";
        if (STRINGS.matcher(currentCommand).matches()) return "stringConstant";
        return "identifier";
    }

    public String commandSeg() {
        switch (currentCommand) {
            case "class": return "class";
            case "static": case "field": return "classVarDec";
            case "constructor": case "function": case "method": return "subroutineDec";
            case "var": return "varDec";
            case "if": case "while": case "do": case "return": case "let": return "statements";
            default: return "else";
        }
    }

    private void splitLine() {
        this.commands = new ArrayList<>();
        String[] parts = currentLine.split("(?=\")|(?<=\")");
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].equals("\"")) {
                if (i + 1 < parts.length) {
                    commands.add("\"" + parts[i+1] + "\"");
                    i += 2;
                }
            } else {
                String[] tokens = parts[i].split("\\s+|(?=[{}()\\[\\].,;+\\-*/&|<>=~])|(?<=[{}()\\[\\].,;+\\-*/&|<>=~])");
                for (String t : tokens) if (!t.isEmpty()) commands.add(t);
            }
        }
    }

    public void close() throws IOException { inputFile.close(); }
}