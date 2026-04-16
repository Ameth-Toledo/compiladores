import java.util.List;

public abstract class ASTNode {
    public int linea;

    public static class Programa extends ASTNode {
        public String nombre; public List<ASTNode> cuerpo;
        public Programa(String nombre, List<ASTNode> cuerpo, int linea) { this.nombre=nombre; this.cuerpo=cuerpo; this.linea=linea; }
    }
    public static class Declaracion extends ASTNode {
        public String tipo, nombre; public ASTNode inicio;
        public Declaracion(String tipo, String nombre, ASTNode inicio, int linea) { this.tipo=tipo; this.nombre=nombre; this.inicio=inicio; this.linea=linea; }
    }
    public static class Asignacion extends ASTNode {
        public String nombre; public ASTNode expr;
        public Asignacion(String nombre, ASTNode expr, int linea) { this.nombre=nombre; this.expr=expr; this.linea=linea; }
    }
    public static class OpBinario extends ASTNode {
        public String op; public ASTNode izq, der;
        public OpBinario(String op, ASTNode izq, ASTNode der, int linea) { this.op=op; this.izq=izq; this.der=der; this.linea=linea; }
    }
    public static class OpUnario extends ASTNode {
        public String op; public ASTNode operando;
        public OpUnario(String op, ASTNode operando, int linea) { this.op=op; this.operando=operando; this.linea=linea; }
    }
    public static class LiteralEntero  extends ASTNode { public int     valor; public LiteralEntero (int     v,int l){valor=v;linea=l;} }
    public static class LiteralDecimal extends ASTNode { public double  valor; public LiteralDecimal(double  v,int l){valor=v;linea=l;} }
    public static class LiteralCadena  extends ASTNode { public String  valor; public LiteralCadena (String  v,int l){valor=v;linea=l;} }
    public static class LiteralBool    extends ASTNode { public boolean valor; public LiteralBool   (boolean v,int l){valor=v;linea=l;} }
    public static class Variable       extends ASTNode { public String  nombre; public Variable(String n,int l){nombre=n;linea=l;} }

    public static class SentImprimir extends ASTNode {
        public ASTNode expr;
        public SentImprimir(ASTNode expr, int linea) { this.expr=expr; this.linea=linea; }
    }
    public static class SentLeer extends ASTNode {
        public String nombre;
        public SentLeer(String nombre, int linea) { this.nombre=nombre; this.linea=linea; }
    }
    public static class SentSi extends ASTNode {
        public ASTNode condicion; public List<ASTNode> cuerpoSi, cuerpoSino;
        public SentSi(ASTNode c, List<ASTNode> si, List<ASTNode> sino, int l) { condicion=c; cuerpoSi=si; cuerpoSino=sino; linea=l; }
    }
    public static class SentMientras extends ASTNode {
        public ASTNode condicion; public List<ASTNode> cuerpo;
        public SentMientras(ASTNode c, List<ASTNode> cu, int l) { condicion=c; cuerpo=cu; linea=l; }
    }
    public static class SentHacer extends ASTNode {
        public List<ASTNode> cuerpo; public ASTNode condicion;
        public SentHacer(List<ASTNode> cu, ASTNode c, int l) { cuerpo=cu; condicion=c; linea=l; }
    }
    public static class SentPara extends ASTNode {
        public ASTNode inicio, condicion, actualizacion; public List<ASTNode> cuerpo;
        public SentPara(ASTNode i, ASTNode c, ASTNode a, List<ASTNode> cu, int l) { inicio=i; condicion=c; actualizacion=a; cuerpo=cu; linea=l; }
    }
    public static class Caso {
        public ASTNode valor; public List<ASTNode> cuerpo;
        public Caso(ASTNode v, List<ASTNode> c) { valor=v; cuerpo=c; }
    }
    public static class SentSegun extends ASTNode {
        public ASTNode expr; public List<Caso> casos; public List<ASTNode> pordefecto;
        public SentSegun(ASTNode e, List<Caso> ca, List<ASTNode> pd, int l) { expr=e; casos=ca; pordefecto=pd; linea=l; }
    }
}
