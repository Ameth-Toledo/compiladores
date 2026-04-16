import java.util.*;

public class SemanticAnalyzer {

    public static class SimboloInfo { public String tipo; public int linea; public SimboloInfo(String t,int l){tipo=t;linea=l;} }

    public static class TablaSimbolos {
        private final Deque<Map<String,SimboloInfo>> pilas = new ArrayDeque<>();
        public TablaSimbolos() { pilas.push(new LinkedHashMap<>()); }
        public void entrarScope() { pilas.push(new LinkedHashMap<>()); }
        public void salirScope()  { if(pilas.size()>1) pilas.pop(); }
        public void declarar(String n, String t, int l) { pilas.peek().put(n, new SimboloInfo(t,l)); }
        public SimboloInfo buscar(String n) { for(Map<String,SimboloInfo> s:pilas) if(s.containsKey(n)) return s.get(n); return null; }
        public boolean estaDec(String n)    { return buscar(n)!=null; }
        public String  tipoDe(String n)     { SimboloInfo s=buscar(n); return s!=null?s.tipo:"error"; }
        public void imprimir() {
            String sep = "+"+r('-',20)+"+"+r('-',12)+"+"+r('-',8)+"+";
            System.out.println(sep);
            System.out.printf("| %-18s | %-10s | %-6s |%n","Identificador","Tipo","Linea");
            System.out.println(sep);
            Set<String> vis=new LinkedHashSet<>();
            for(Map<String,SimboloInfo> sc:pilas) for(Map.Entry<String,SimboloInfo> e:sc.entrySet()) if(!vis.contains(e.getKey())){ System.out.printf("| %-18s | %-10s | %-6d |%n",e.getKey(),e.getValue().tipo,e.getValue().linea); vis.add(e.getKey()); }
            System.out.println(sep);
        }
    }

    private static final String ENT="entero", DEC="decimal", CAD="cadena", BOOL="booleano", ERR="error";

    public final TablaSimbolos tabla   = new TablaSimbolos();
    public final List<String>  errores = new ArrayList<>();
    public final List<String>  avisos  = new ArrayList<>();

    private void error(String m,int l) { errores.add("[Error Semantico] Linea "+l+": "+m); }
    private void aviso(String m,int l) { avisos.add("[Aviso Semantico] Linea "+l+": "+m); }

    public void analizar(ASTNode.Programa p) { if(p!=null) sentencias(p.cuerpo); }

    private void sentencias(List<ASTNode> lista) { if(lista!=null) for(ASTNode s:lista) sentencia(s); }

    private void sentencia(ASTNode n) {
        if(n==null) return;
        if(n instanceof ASTNode.Declaracion)   decl((ASTNode.Declaracion)n);
        else if(n instanceof ASTNode.Asignacion)    asig((ASTNode.Asignacion)n);
        else if(n instanceof ASTNode.SentImprimir)  tipoExpr(((ASTNode.SentImprimir)n).expr);
        else if(n instanceof ASTNode.SentLeer)      leer((ASTNode.SentLeer)n);
        else if(n instanceof ASTNode.SentSi)        si((ASTNode.SentSi)n);
        else if(n instanceof ASTNode.SentMientras)  mien((ASTNode.SentMientras)n);
        else if(n instanceof ASTNode.SentHacer)     hac((ASTNode.SentHacer)n);
        else if(n instanceof ASTNode.SentPara)      para((ASTNode.SentPara)n);
        else if(n instanceof ASTNode.SentSegun)     seg((ASTNode.SentSegun)n);
    }

    private void decl(ASTNode.Declaracion n) {
        if(tabla.estaDec(n.nombre)){error("Variable '"+n.nombre+"' ya fue declarada.",n.linea);return;}
        tabla.declarar(n.nombre,n.tipo,n.linea);
        if(n.inicio!=null) verificar(n.tipo,tipoExpr(n.inicio),n.nombre,n.linea);
    }
    private void asig(ASTNode.Asignacion n) {
        if(!tabla.estaDec(n.nombre)){error("Variable '"+n.nombre+"' usada sin declarar.",n.linea);return;}
        verificar(tabla.tipoDe(n.nombre),tipoExpr(n.expr),n.nombre,n.linea);
    }
    private void verificar(String dest,String orig,String nom,int l) {
        if(orig.equals(ERR)||dest.equals(orig)) return;
        if(dest.equals(DEC)&&orig.equals(ENT)){aviso("Conversion implicita entero->decimal en '"+nom+"'.",l);return;}
        if(dest.equals(CAD)){aviso("Valor tipo '"+orig+"' convertido a cadena en '"+nom+"'.",l);return;}
        error("Tipos incompatibles en '"+nom+"': esperaba '"+dest+"', obtuvo '"+orig+"'.",l);
    }
    private void leer(ASTNode.SentLeer n)        { if(!tabla.estaDec(n.nombre)) error("Variable '"+n.nombre+"' sin declarar en 'leer'.",n.linea); }
    private void si(ASTNode.SentSi n)             { chkBool(tipoExpr(n.condicion),n.linea,"si"); tabla.entrarScope();sentencias(n.cuerpoSi);tabla.salirScope(); if(n.cuerpoSino!=null&&!n.cuerpoSino.isEmpty()){tabla.entrarScope();sentencias(n.cuerpoSino);tabla.salirScope();} }
    private void mien(ASTNode.SentMientras n)     { chkBool(tipoExpr(n.condicion),n.linea,"mientras"); tabla.entrarScope();sentencias(n.cuerpo);tabla.salirScope(); }
    private void hac(ASTNode.SentHacer n)         { tabla.entrarScope();sentencias(n.cuerpo);tabla.salirScope(); chkBool(tipoExpr(n.condicion),n.linea,"hacer-mientras"); }
    private void chkBool(String t,int l,String s) { if(!t.equals(BOOL)&&!t.equals(ERR)) error("Condicion de '"+s+"' debe ser booleana, se obtuvo '"+t+"'.",l); }
    private void para(ASTNode.SentPara n) {
        tabla.entrarScope();
        if(n.inicio instanceof ASTNode.Declaracion) decl((ASTNode.Declaracion)n.inicio);
        else if(n.inicio instanceof ASTNode.Asignacion) asig((ASTNode.Asignacion)n.inicio);
        chkBool(tipoExpr(n.condicion),n.linea,"para");
        sentencias(n.cuerpo);
        if(n.actualizacion instanceof ASTNode.Asignacion) asig((ASTNode.Asignacion)n.actualizacion);
        tabla.salirScope();
    }
    private void seg(ASTNode.SentSegun n) {
        String te=tipoExpr(n.expr);
        for(ASTNode.Caso c:n.casos){ String tv=tipoExpr(c.valor); if(!tv.equals(te)&&!te.equals(ERR)) aviso("Tipo del caso ("+tv+") difiere del segun ("+te+").",n.linea); tabla.entrarScope();sentencias(c.cuerpo);tabla.salirScope(); }
        if(n.pordefecto!=null){tabla.entrarScope();sentencias(n.pordefecto);tabla.salirScope();}
    }

    public String tipoExpr(ASTNode n) {
        if(n==null) return ERR;
        if(n instanceof ASTNode.LiteralEntero)  return ENT;
        if(n instanceof ASTNode.LiteralDecimal) return DEC;
        if(n instanceof ASTNode.LiteralCadena)  return CAD;
        if(n instanceof ASTNode.LiteralBool)    return BOOL;
        if(n instanceof ASTNode.Variable) {
            ASTNode.Variable v=(ASTNode.Variable)n;
            if(!tabla.estaDec(v.nombre)){error("Variable '"+v.nombre+"' usada sin declarar.",v.linea);return ERR;}
            return tabla.tipoDe(v.nombre);
        }
        if(n instanceof ASTNode.OpUnario) {
            ASTNode.OpUnario u=(ASTNode.OpUnario)n; String to=tipoExpr(u.operando);
            if(u.op.equals("-")){ if(to.equals(ENT)||to.equals(DEC)) return to; if(!to.equals(ERR)) error("Operador '-' no aplica a '"+to+"'.",u.linea); return ERR; }
            if(u.op.equals("!")){ if(to.equals(BOOL)) return BOOL; if(!to.equals(ERR)) error("'!' solo aplica a booleano.",u.linea); return ERR; }
        }
        if(n instanceof ASTNode.OpBinario) return tipoBin((ASTNode.OpBinario)n);
        return ERR;
    }

    private String tipoBin(ASTNode.OpBinario n) {
        String ti=tipoExpr(n.izq), td=tipoExpr(n.der); String op=n.op;
        if(ti.equals(ERR)||td.equals(ERR)) return ERR;
        if(op.equals("&&")||op.equals("||")) { if(ti.equals(BOOL)&&td.equals(BOOL)) return BOOL; error("'"+op+"' requiere booleanos.",n.linea); return ERR; }
        if(op.equals("==")||op.equals("!=")||op.equals("<")||op.equals(">")||op.equals("<=")||op.equals(">=")) {
            if(numComp(ti,td)||(ti.equals(CAD)&&td.equals(CAD))||(ti.equals(BOOL)&&td.equals(BOOL))) return BOOL;
            error("'"+op+"' no valido entre '"+ti+"' y '"+td+"'.",n.linea); return ERR;
        }
        if(op.equals("+")&&(ti.equals(CAD)||td.equals(CAD))) return CAD;
        if(op.equals("+")||op.equals("-")||op.equals("*")||op.equals("/")||op.equals("%")) {
            if(numComp(ti,td)) return (ti.equals(DEC)||td.equals(DEC))?DEC:ENT;
            error("'"+op+"' no valido entre '"+ti+"' y '"+td+"'.",n.linea); return ERR;
        }
        return ERR;
    }

    private boolean numComp(String a,String b) { return (a.equals(ENT)||a.equals(DEC))&&(b.equals(ENT)||b.equals(DEC)); }
    private static String r(char c,int n){ StringBuilder s=new StringBuilder(n); for(int i=0;i<n;i++)s.append(c); return s.toString(); }
}
