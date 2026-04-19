import java.io.*;
import java.util.regex.*;

public class CompilationEngine {
    private Tokenizer t;
    private VMWriter vmw;
    private SymbolTable st;
    private String className;
    private int labelIndex = 0;

    public CompilationEngine(String inputPath, String outputPath) throws IOException {
        this.t = new Tokenizer(inputPath, null);
        this.vmw = new VMWriter(new PrintWriter(new FileWriter(outputPath)));
        this.st = new SymbolTable();
        t.advance();
    }

    public void compileClass() throws IOException {
        t.advance(); // class
        className = t.getCurrentCommand();
        t.advance(); // className
        t.advance(); // {
        while (t.getCurrentCommand().equals("static") || t.getCurrentCommand().equals("field")) compileClassVarDec();
        while (t.getCurrentCommand().matches("constructor|function|method")) compileSubroutineDec();
        vmw.close();
    }

    private void compileClassVarDec() throws IOException {
        SymbolTable.Kind kind = t.getCurrentCommand().equals("static") ? SymbolTable.Kind.STATIC : SymbolTable.Kind.FIELD;
        t.advance();
        String type = t.getCurrentCommand();
        t.advance();
        st.define(t.getCurrentCommand(), type, kind);
        t.advance();
        while (t.getCurrentCommand().equals(",")) {
            t.advance();
            st.define(t.getCurrentCommand(), type, kind);
            t.advance();
        }
        t.advance(); // ;
    }

    private void compileSubroutineDec() throws IOException {
        st.startSubroutine();
        String keyword = t.getCurrentCommand();
        if (keyword.equals("method")) st.define("this", className, SymbolTable.Kind.ARG);

        t.advance(); t.advance(); // type returnType
        String subName = t.getCurrentCommand();
        t.advance(); t.advance(); // subName (

        while (!t.getCurrentCommand().equals(")")) {
            String type = t.getCurrentCommand(); t.advance();
            st.define(t.getCurrentCommand(), type, SymbolTable.Kind.ARG);
            t.advance();
            if (t.getCurrentCommand().equals(",")) t.advance();
        }
        t.advance(); // )
        t.advance(); // {

        while (t.getCurrentCommand().equals("var")) compileVarDec();

        vmw.writeFunction(className + "." + subName, st.varCount(SymbolTable.Kind.VAR));

        if (keyword.equals("constructor")) {
            vmw.writePush("constant", st.varCount(SymbolTable.Kind.FIELD));
            vmw.writeCall("Memory.alloc", 1);
            vmw.writePop("pointer", 0);
        } else if (keyword.equals("method")) {
            vmw.writePush("argument", 0);
            vmw.writePop("pointer", 0);
        }

        compileStatements();
        t.advance(); // }
    }

    private void compileVarDec() throws IOException {
        t.advance(); // var
        String type = t.getCurrentCommand(); t.advance();
        st.define(t.getCurrentCommand(), type, SymbolTable.Kind.VAR);
        t.advance();
        while (t.getCurrentCommand().equals(",")) {
            t.advance();
            st.define(t.getCurrentCommand(), type, SymbolTable.Kind.VAR);
            t.advance();
        }
        t.advance(); // ;
    }

    private void compileStatements() throws IOException {
        while (!t.getCurrentCommand().equals("}")) {
            switch (t.getCurrentCommand()) {
                case "let": compileLet(); break;
                case "if": compileIf(); break;
                case "while": compileWhile(); break;
                case "do": compileDo(); break;
                case "return": compileReturn(); break;
                default: return;
            }
        }
    }

    private void compileLet() throws IOException {
        t.advance(); // let
        String varName = t.getCurrentCommand();
        t.advance();
        boolean isArray = false;
        if (t.getCurrentCommand().equals("[")) {
            isArray = true;
            pushVar(varName);
            t.advance(); compileExpression(); t.advance(); // [ expr ]
            vmw.writeArithmetic("+");
        }
        t.advance(); // =
        compileExpression();
        t.advance(); // ;

        if (isArray) {
            vmw.writePop("temp", 0);
            vmw.writePop("pointer", 1);
            vmw.writePush("temp", 0);
            vmw.writePop("that", 0);
        } else {
            popVar(varName);
        }
    }

    private void compileDo() throws IOException {
        t.advance(); // do
        compileSubroutineCall();
        t.advance(); // ;
        vmw.writePop("temp", 0);
    }

    private void compileReturn() throws IOException {
        t.advance(); // return
        if (!t.getCurrentCommand().equals(";")) {
            compileExpression();
        } else {
            vmw.writePush("constant", 0);
        }
        vmw.writeReturn();
        t.advance(); // ;
    }

    private void compileIf() throws IOException {
        String L1 = "IF_TRUE" + labelIndex;
        String L2 = "IF_FALSE" + labelIndex;
        String L3 = "IF_END" + labelIndex++;

        t.advance(); t.advance(); // if (
        compileExpression();
        t.advance(); t.advance(); // ) {

        vmw.writeIf(L1);
        vmw.writeGoto(L2);
        vmw.writeLabel(L1);
        compileStatements();
        t.advance(); // }

        if (t.getCurrentCommand().equals("else")) {
            vmw.writeGoto(L3);
            vmw.writeLabel(L2);
            t.advance(); t.advance(); // else {
            compileStatements();
            t.advance(); // }
            vmw.writeLabel(L3);
        } else {
            vmw.writeLabel(L2);
        }
    }

    private void compileWhile() throws IOException {
        String L1 = "WHILE_EXP" + labelIndex;
        String L2 = "WHILE_END" + labelIndex++;
        vmw.writeLabel(L1);
        t.advance(); t.advance(); // while (
        compileExpression();
        vmw.writeArithmetic("~");
        vmw.writeIf(L2);
        t.advance(); t.advance(); // ) {
        compileStatements();
        vmw.writeGoto(L1);
        vmw.writeLabel(L2);
        t.advance(); // }
    }

    private void compileExpression() throws IOException {
        compileTerm();
        while (t.getCurrentCommand().matches("[+\\-*/&|<>=]")) {
            String op = t.getCurrentCommand();
            t.advance();
            compileTerm();
            vmw.writeArithmetic(op); // Uses mapping in VMWriter
        }
    }

    private void compileTerm() throws IOException {
        String type = t.commandType();
        String cmd = t.getCurrentCommand();

        if (type.equals("integerConstant")) {
            vmw.writePush("constant", Integer.parseInt(cmd));
            t.advance();
        } else if (type.equals("stringConstant")) {
            String str = cmd.substring(1, cmd.length() - 1);
            vmw.writePush("constant", str.length());
            vmw.writeCall("String.new", 1);
            for (char c : str.toCharArray()) {
                vmw.writePush("constant", (int)c);
                vmw.writeCall("String.appendChar", 2);
            }
            t.advance();
        } else if (cmd.equals("true")) {
            vmw.writePush("constant", 0); vmw.writeArithmetic("~"); t.advance();
        } else if (cmd.equals("false") || cmd.equals("null")) {
            vmw.writePush("constant", 0); t.advance();
        } else if (cmd.equals("this")) {
            vmw.writePush("pointer", 0); t.advance();
        } else if (cmd.equals("(")) {
            t.advance(); compileExpression(); t.advance();
        } else if (cmd.equals("-")) {
            t.advance(); compileTerm();
            vmw.writeArithmetic("neg"); // Correctly handle unary minus
        } else if (cmd.equals("~")) {
            t.advance(); compileTerm();
            vmw.writeArithmetic("~");   // Correctly handle unary not
        } else {
            String next = t.peek();
            if (next != null && next.equals("[")) {
                pushVar(cmd); t.advance(); t.advance();
                compileExpression(); t.advance();
                vmw.writeArithmetic("+");
                vmw.writePop("pointer", 1);
                vmw.writePush("that", 0);
            } else if (next != null && (next.equals("(") || next.equals("."))) {
                compileSubroutineCall();
            } else {
                pushVar(cmd); t.advance();
            }
        }
    }

    private void compileSubroutineCall() throws IOException {
        String name = t.getCurrentCommand(); t.advance();
        int nArgs = 0;
        if (t.getCurrentCommand().equals(".")) {
            t.advance();
            String subName = t.getCurrentCommand(); t.advance();
            if (st.kindOf(name) != SymbolTable.Kind.NONE) {
                pushVar(name);
                nArgs = 1;
                name = st.typeOf(name) + "." + subName;
            } else {
                name = name + "." + subName;
            }
        } else {
            vmw.writePush("pointer", 0);
            nArgs = 1;
            name = className + "." + name;
        }
        t.advance(); // (
        nArgs += compileExpressionList();
        t.advance(); // )
        vmw.writeCall(name, nArgs);
    }

    private int compileExpressionList() throws IOException {
        int count = 0;
        if (!t.getCurrentCommand().equals(")")) {
            compileExpression(); count++;
            while (t.getCurrentCommand().equals(",")) {
                t.advance(); compileExpression(); count++;
            }
        }
        return count;
    }

    private void pushVar(String name) {
        vmw.writePush(seg(st.kindOf(name)), st.indexOf(name));
    }

    private void popVar(String name) {
        vmw.writePop(seg(st.kindOf(name)), st.indexOf(name));
    }

    private String seg(SymbolTable.Kind kind) {
        switch(kind) {
            case FIELD: return "this";
            case STATIC: return "static";
            case ARG: return "argument";
            case VAR: return "local";
            default: return "";
        }
    }
}