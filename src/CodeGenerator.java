import java.util.*;

public class CodeGenerator {

    private final List<Cuadruplo> cuadruplos = new ArrayList<>();
    private final SemanticAnalyzer.TablaSimbolos tabla;
    private int ct=0, cl=0;

    public CodeGenerator(SemanticAnalyzer.TablaSimbolos tabla) { this.tabla=tabla; }
    public List<Cuadruplo> getCuadruplos() { return cuadruplos; }

    private String temp()           { return "t"+(++ct); }
    private String etiq(String p)   { return p+(++cl); }
    private void emit(String op,String a1,String a2,String r) { cuadruplos.add(new Cuadruplo(op,a1,a2,r)); }

    public void generar(ASTNode.Programa prog) { if(prog!=null) sents(prog.cuerpo); }

    private void sents(List<ASTNode> lista) { if(lista!=null) for(ASTNode n:lista) sent(n); }

    private void sent(ASTNode n) {
        if(n==null) return;
        if(n instanceof ASTNode.Declaracion)   decl((ASTNode.Declaracion)n);
        else if(n instanceof ASTNode.Asignacion)    asig((ASTNode.Asignacion)n);
        else if(n instanceof ASTNode.SentImprimir)  { emit("print",expr(((ASTNode.SentImprimir)n).expr),null,null); }
        else if(n instanceof ASTNode.SentLeer)      { ASTNode.SentLeer sl=(ASTNode.SentLeer)n; emit("read_"+(tabla!=null?tabla.tipoDe(sl.nombre):"cadena"),null,null,sl.nombre); }
        else if(n instanceof ASTNode.SentSi)        si((ASTNode.SentSi)n);
        else if(n instanceof ASTNode.SentMientras)  mien((ASTNode.SentMientras)n);
        else if(n instanceof ASTNode.SentHacer)     hac((ASTNode.SentHacer)n);
        else if(n instanceof ASTNode.SentPara)      para((ASTNode.SentPara)n);
        else if(n instanceof ASTNode.SentSegun)     seg((ASTNode.SentSegun)n);
    }

    private void decl(ASTNode.Declaracion n) { if(n.inicio!=null){ String v=expr(n.inicio); emit("=",v,null,n.nombre); } }
    private void asig(ASTNode.Asignacion n)  { emit("=",expr(n.expr),null,n.nombre); }

    private void si(ASTNode.SentSi n) {
        String cond=expr(n.condicion), lS=etiq("L_sino"), lF=etiq("L_fin_si");
        emit("if_false",cond,lS,null); sents(n.cuerpoSi);
        boolean hay=n.cuerpoSino!=null&&!n.cuerpoSino.isEmpty();
        if(hay) emit("goto",lF,null,null);
        emit("label",lS,null,null);
        if(hay){ sents(n.cuerpoSino); emit("label",lF,null,null); }
    }

    private void mien(ASTNode.SentMientras n) {
        String lI=etiq("L_ini_mien"), lF=etiq("L_fin_mien");
        emit("label",lI,null,null); emit("if_false",expr(n.condicion),lF,null); sents(n.cuerpo); emit("goto",lI,null,null); emit("label",lF,null,null);
    }

    private void hac(ASTNode.SentHacer n) {
        String lI=etiq("L_ini_hac");
        emit("label",lI,null,null); sents(n.cuerpo); emit("if_true",expr(n.condicion),lI,null);
    }

    private void para(ASTNode.SentPara n) {
        if(n.inicio instanceof ASTNode.Declaracion) decl((ASTNode.Declaracion)n.inicio);
        else if(n.inicio instanceof ASTNode.Asignacion) asig((ASTNode.Asignacion)n.inicio);
        String lI=etiq("L_ini_par"), lF=etiq("L_fin_par");
        emit("label",lI,null,null); emit("if_false",expr(n.condicion),lF,null); sents(n.cuerpo);
        if(n.actualizacion instanceof ASTNode.Asignacion) asig((ASTNode.Asignacion)n.actualizacion);
        emit("goto",lI,null,null); emit("label",lF,null,null);
    }

    private void seg(ASTNode.SentSegun n) {
        String ve=expr(n.expr), lF=etiq("L_fin_seg");
        List<String> etqs=new ArrayList<>(); for(int i=0;i<n.casos.size();i++) etqs.add(etiq("L_caso"));
        String lD=etiq("L_defecto");
        for(int i=0;i<n.casos.size();i++){ String vc=expr(n.casos.get(i).valor); String t=temp(); emit("==",ve,vc,t); emit("if_true",t,etqs.get(i),null); }
        emit("goto",lD,null,null);
        for(int i=0;i<n.casos.size();i++){ emit("label",etqs.get(i),null,null); sents(n.casos.get(i).cuerpo); emit("goto",lF,null,null); }
        emit("label",lD,null,null); if(n.pordefecto!=null) sents(n.pordefecto); emit("label",lF,null,null);
    }

    private String expr(ASTNode n) {
        if(n instanceof ASTNode.LiteralEntero)  return String.valueOf(((ASTNode.LiteralEntero)n).valor);
        if(n instanceof ASTNode.LiteralDecimal) return String.valueOf(((ASTNode.LiteralDecimal)n).valor);
        if(n instanceof ASTNode.LiteralCadena)  return "'"+((ASTNode.LiteralCadena)n).valor+"'";
        if(n instanceof ASTNode.LiteralBool)    return ((ASTNode.LiteralBool)n).valor?"verdadero":"falso";
        if(n instanceof ASTNode.Variable)       return ((ASTNode.Variable)n).nombre;
        if(n instanceof ASTNode.OpUnario)       { ASTNode.OpUnario u=(ASTNode.OpUnario)n; String op=u.op.equals("-")?"neg":"not"; String t=temp(); emit(op,expr(u.operando),null,t); return t; }
        if(n instanceof ASTNode.OpBinario)      { ASTNode.OpBinario b=(ASTNode.OpBinario)n; String t=temp(); emit(b.op,expr(b.izq),expr(b.der),t); return t; }
        return "???";
    }

    public void imprimirTabla() {
        String sep="+"+r('-',5)+"+"+r('-',14)+"+"+r('-',18)+"+"+r('-',18)+"+"+r('-',18)+"+";
        System.out.println(sep);
        System.out.printf("| %-3s | %-12s | %-16s | %-16s | %-16s |%n","#","Operacion","Arg 1","Arg 2","Resultado");
        System.out.println(sep);
        for(int i=0;i<cuadruplos.size();i++){Cuadruplo c=cuadruplos.get(i);System.out.printf("| %-3d | %-12s | %-16s | %-16s | %-16s |%n",i+1,c.operacion,c.arg1,c.arg2,c.resultado);}
        System.out.println(sep);
    }

    public List<Instruccion> generarCodObjeto() {
        List<Instruccion> ins=new ArrayList<>();
        for(Cuadruplo c:cuadruplos) {
            switch(c.operacion){
                case "=":   ins.add(new Instruccion("LOAD",c.arg1)); ins.add(new Instruccion("STORE",c.resultado)); break;
                case "+": case "-": case "*": case "/": case "%": ins.add(new Instruccion("LOAD",c.arg1)); ins.add(new Instruccion("LOAD",c.arg2)); ins.add(new Instruccion(opA(c.operacion))); ins.add(new Instruccion("STORE",c.resultado)); break;
                case "==": case "!=": case "<": case ">": case "<=": case ">=": ins.add(new Instruccion("LOAD",c.arg1)); ins.add(new Instruccion("LOAD",c.arg2)); ins.add(new Instruccion(opR(c.operacion))); ins.add(new Instruccion("STORE",c.resultado)); break;
                case "&&": ins.add(new Instruccion("LOAD",c.arg1)); ins.add(new Instruccion("LOAD",c.arg2)); ins.add(new Instruccion("AND")); ins.add(new Instruccion("STORE",c.resultado)); break;
                case "||": ins.add(new Instruccion("LOAD",c.arg1)); ins.add(new Instruccion("LOAD",c.arg2)); ins.add(new Instruccion("OR")); ins.add(new Instruccion("STORE",c.resultado)); break;
                case "neg": ins.add(new Instruccion("LOAD",c.arg1)); ins.add(new Instruccion("NEG")); ins.add(new Instruccion("STORE",c.resultado)); break;
                case "not": ins.add(new Instruccion("LOAD",c.arg1)); ins.add(new Instruccion("NOT")); ins.add(new Instruccion("STORE",c.resultado)); break;
                case "label":    ins.add(new Instruccion("LABEL",c.arg1)); break;
                case "goto":     ins.add(new Instruccion("JMP",c.arg1)); break;
                case "if_false": ins.add(new Instruccion("LOAD",c.arg1)); ins.add(new Instruccion("JMP_FALSE",c.arg2)); break;
                case "if_true":  ins.add(new Instruccion("LOAD",c.arg1)); ins.add(new Instruccion("JMP_TRUE",c.arg2)); break;
                case "print":    ins.add(new Instruccion("LOAD",c.arg1)); ins.add(new Instruccion("PRINT")); break;
                default: if(c.operacion.startsWith("read_")) ins.add(new Instruccion("READ",c.resultado,c.operacion.substring(5)));
            }
        }
        return ins;
    }

    public void imprimirCodObjeto(List<Instruccion> inst) {
        String sep="+"+r('-',5)+"+"+r('-',14)+"+"+r('-',34)+"+";
        System.out.println(sep);
        System.out.printf("| %-3s | %-12s | %-32s |%n","#","OpCode","Operandos");
        System.out.println(sep);
        for(int i=0;i<inst.size();i++){ Instruccion in=inst.get(i); String ops=in.arg1.isEmpty()?"":in.arg2.isEmpty()?in.arg1:in.arg1+"  "+in.arg2; System.out.printf("| %-3d | %-12s | %-32s |%n",i+1,in.opcode,ops); }
        System.out.println(sep);
    }

    private String opA(String op){switch(op){case"+":return"ADD";case"-":return"SUB";case"*":return"MUL";case"/":return"DIV";default:return"MOD";}}
    private String opR(String op){switch(op){case"==":return"EQ";case"!=":return"NEQ";case"<":return"LT";case">":return"GT";case"<=":return"LE";default:return"GE";}}
    private static String r(char c,int n){StringBuilder s=new StringBuilder(n);for(int i=0;i<n;i++)s.append(c);return s.toString();}
}
