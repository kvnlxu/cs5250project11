import java.io.*;

public class VMWriter {
    private PrintWriter out;

    public VMWriter(PrintWriter out) {
        this.out = out;
    }

    public void writePush(String segment, int index) {
        out.println("push " + segment + " " + index);
    }

    public void writePop(String segment, int index) {
        out.println("pop " + segment + " " + index);
    }

    public void writeArithmetic(String command) {
        switch(command) {
            case "+": out.println("add"); break;
            case "-": out.println("sub"); break;
            case "=": out.println("eq"); break;
            case ">": out.println("gt"); break;
            case "<": out.println("lt"); break;
            case "&": out.println("and"); break;
            case "|": out.println("or"); break;
            case "neg": out.println("neg"); break; // Unary minus
            case "~": out.println("not"); break;   // Unary not
            case "*": writeCall("Math.multiply", 2); break;
            case "/": writeCall("Math.divide", 2); break;
        }
    }

    public void writeLabel(String label) { out.println("label " + label); }
    public void writeGoto(String label) { out.println("goto " + label); }
    public void writeIf(String label) { out.println("if-goto " + label); }
    public void writeCall(String name, int nArgs) { out.println("call " + name + " " + nArgs); }
    public void writeFunction(String name, int nLocals) { out.println("function " + name + " " + nLocals); }
    public void writeReturn() { out.println("return"); }

    public void close() {
        out.close();
    }
}