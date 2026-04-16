public class Instruccion {
    public final String opcode, arg1, arg2;

    public Instruccion(String op, String a1, String a2) { opcode=op!=null?op:""; arg1=a1!=null?a1:""; arg2=a2!=null?a2:""; }
    public Instruccion(String op, String a1) { this(op, a1, ""); }
    public Instruccion(String op)            { this(op, "", ""); }
}
