import java.util.*;

public class Parser {

    private final List<Token>  tokens;
    private int                pos = 0;
    private final List<String> errores = new ArrayList<>();

    private static final Set<TokenType> TIPOS = new HashSet<>(Arrays.asList(
        TokenType.ENTERO_TIPO, TokenType.DECIMAL_TIPO, TokenType.CADENA_TIPO, TokenType.BOOLEANO_TIPO));

    public Parser(List<Token> tokens) { this.tokens = tokens; }
    public List<String> getErrores()  { return errores; }

    private Token actual()  { return tokens.get(pos); }
    private Token avanzar() { Token t=tokens.get(pos); if(t.tipo!=TokenType.FIN) pos++; return t; }
    private boolean es(TokenType... tipos) { for(TokenType t:tipos) if(actual().tipo==t) return true; return false; }

    private Token consumir(TokenType tipo, String msg) {
        if (actual().tipo != tipo) { error(msg+" — encontrado '"+actual().valor+"'"); return new Token(tipo,"?",actual().linea,actual().columna); }
        return avanzar();
    }
    private void error(String msg) {
        errores.add("[Error Sintactico] Linea "+actual().linea+", Col "+actual().columna+": "+msg);
    }
    private void sincronizar(TokenType... hasta) {
        Set<TokenType> s=new HashSet<>(Arrays.asList(hasta));
        while(!es(TokenType.FIN)&&!s.contains(actual().tipo)) avanzar();
    }

    public ASTNode.Programa analizar() {
        Token tok = consumir(TokenType.PROGRAMA, "Se esperaba 'programa'");
        String nombre = consumir(TokenType.ID, "Se esperaba nombre del programa").valor;
        consumir(TokenType.LLA_IZQ, "Se esperaba '{'");
        List<ASTNode> cuerpo = listaSent(EnumSet.of(TokenType.LLA_DER));
        consumir(TokenType.LLA_DER, "Se esperaba '}'");
        return new ASTNode.Programa(nombre, cuerpo, tok.linea);
    }

    private List<ASTNode> listaSent(Set<TokenType> fin) {
        List<ASTNode> lista = new ArrayList<>();
        while (!es(TokenType.FIN) && !fin.contains(actual().tipo)) {
            ASTNode s = sentencia();
            if (s != null) lista.add(s);
        }
        return lista;
    }

    private ASTNode sentencia() {
        TokenType t = actual().tipo;
        if (TIPOS.contains(t))       return declaracion();
        if (t==TokenType.ID)         return asignacion();
        if (t==TokenType.IMPRIMIR)   return sentImprimir();
        if (t==TokenType.LEER)       return sentLeer();
        if (t==TokenType.SI)         return sentSi();
        if (t==TokenType.MIENTRAS)   return sentMientras();
        if (t==TokenType.HACER)      return sentHacer();
        if (t==TokenType.PARA)       return sentPara();
        if (t==TokenType.SEGUN)      return sentSegun();
        if (t==TokenType.ROMPER)     { avanzar(); consumir(TokenType.PUNTO_COMA,"Se esperaba ';'"); return null; }
        error("Sentencia no reconocida: '"+actual().valor+"'"); avanzar(); return null;
    }

    private ASTNode.Declaracion declaracion() {
        Token tt=avanzar();
        String nom = consumir(TokenType.ID, "Se esperaba identificador despues de '"+tt.valor+"'").valor;
        ASTNode ini = null;
        if (es(TokenType.ASIGNAR)) { avanzar(); ini=expresion(); }
        consumir(TokenType.PUNTO_COMA, "Se esperaba ';'");
        return new ASTNode.Declaracion(tt.valor, nom, ini, tt.linea);
    }

    private ASTNode.Asignacion asignacion() {
        Token tok=consumir(TokenType.ID,"Se esperaba identificador");
        consumir(TokenType.ASIGNAR,"Se esperaba '='");
        ASTNode expr=expresion();
        consumir(TokenType.PUNTO_COMA,"Se esperaba ';'");
        return new ASTNode.Asignacion(tok.valor, expr, tok.linea);
    }

    private ASTNode.SentImprimir sentImprimir() {
        Token tok=consumir(TokenType.IMPRIMIR,"");
        consumir(TokenType.PAR_IZQ,"Se esperaba '('"); ASTNode e=expresion(); consumir(TokenType.PAR_DER,"Se esperaba ')'"); consumir(TokenType.PUNTO_COMA,"Se esperaba ';'");
        return new ASTNode.SentImprimir(e, tok.linea);
    }

    private ASTNode.SentLeer sentLeer() {
        Token tok=consumir(TokenType.LEER,"");
        consumir(TokenType.PAR_IZQ,"Se esperaba '('");
        String nom=consumir(TokenType.ID,"Se esperaba identificador").valor;
        consumir(TokenType.PAR_DER,"Se esperaba ')'"); consumir(TokenType.PUNTO_COMA,"Se esperaba ';'");
        return new ASTNode.SentLeer(nom, tok.linea);
    }

    private ASTNode.SentSi sentSi() {
        Token tok=consumir(TokenType.SI,"");
        consumir(TokenType.PAR_IZQ,"Se esperaba '('"); ASTNode cond=expresion(); consumir(TokenType.PAR_DER,"Se esperaba ')'");
        consumir(TokenType.LLA_IZQ,"Se esperaba '{'"); List<ASTNode> si=listaSent(EnumSet.of(TokenType.LLA_DER)); consumir(TokenType.LLA_DER,"Se esperaba '}'");
        List<ASTNode> sino=new ArrayList<>();
        if (es(TokenType.SINO)) { avanzar(); consumir(TokenType.LLA_IZQ,"Se esperaba '{'"); sino=listaSent(EnumSet.of(TokenType.LLA_DER)); consumir(TokenType.LLA_DER,"Se esperaba '}'"); }
        return new ASTNode.SentSi(cond, si, sino, tok.linea);
    }

    private ASTNode.SentMientras sentMientras() {
        Token tok=consumir(TokenType.MIENTRAS,"");
        consumir(TokenType.PAR_IZQ,"Se esperaba '('"); ASTNode cond=expresion(); consumir(TokenType.PAR_DER,"Se esperaba ')'");
        consumir(TokenType.LLA_IZQ,"Se esperaba '{'"); List<ASTNode> cu=listaSent(EnumSet.of(TokenType.LLA_DER)); consumir(TokenType.LLA_DER,"Se esperaba '}'");
        return new ASTNode.SentMientras(cond, cu, tok.linea);
    }

    private ASTNode.SentHacer sentHacer() {
        Token tok=consumir(TokenType.HACER,"");
        consumir(TokenType.LLA_IZQ,"Se esperaba '{'"); List<ASTNode> cu=listaSent(EnumSet.of(TokenType.LLA_DER)); consumir(TokenType.LLA_DER,"Se esperaba '}'");
        consumir(TokenType.MIENTRAS,"Se esperaba 'mientras'"); consumir(TokenType.PAR_IZQ,"Se esperaba '('"); ASTNode cond=expresion(); consumir(TokenType.PAR_DER,"Se esperaba ')'"); consumir(TokenType.PUNTO_COMA,"Se esperaba ';'");
        return new ASTNode.SentHacer(cu, cond, tok.linea);
    }

    private ASTNode.SentPara sentPara() {
        Token tok=consumir(TokenType.PARA,"");
        consumir(TokenType.PAR_IZQ,"Se esperaba '('");
        ASTNode inicio;
        if (TIPOS.contains(actual().tipo)) {
            Token tt=avanzar(); String nom=consumir(TokenType.ID,"Se esperaba identificador").valor;
            consumir(TokenType.ASIGNAR,"Se esperaba '='"); ASTNode v=expresion();
            inicio=new ASTNode.Declaracion(tt.valor,nom,v,tt.linea);
        } else {
            String nom=consumir(TokenType.ID,"Se esperaba identificador").valor;
            consumir(TokenType.ASIGNAR,"Se esperaba '='"); ASTNode v=expresion();
            inicio=new ASTNode.Asignacion(nom,v,tok.linea);
        }
        consumir(TokenType.PUNTO_COMA,"Se esperaba ';'");
        ASTNode cond=expresion();
        consumir(TokenType.PUNTO_COMA,"Se esperaba ';'");
        String nomU=consumir(TokenType.ID,"Se esperaba identificador").valor;
        consumir(TokenType.ASIGNAR,"Se esperaba '='"); ASTNode valU=expresion();
        ASTNode upd=new ASTNode.Asignacion(nomU,valU,tok.linea);
        consumir(TokenType.PAR_DER,"Se esperaba ')'");
        consumir(TokenType.LLA_IZQ,"Se esperaba '{'"); List<ASTNode> cu=listaSent(EnumSet.of(TokenType.LLA_DER)); consumir(TokenType.LLA_DER,"Se esperaba '}'");
        return new ASTNode.SentPara(inicio,cond,upd,cu,tok.linea);
    }

    private ASTNode.SentSegun sentSegun() {
        Token tok=consumir(TokenType.SEGUN,"");
        consumir(TokenType.PAR_IZQ,"Se esperaba '('"); ASTNode expr=expresion(); consumir(TokenType.PAR_DER,"Se esperaba ')'");
        consumir(TokenType.LLA_IZQ,"Se esperaba '{'");
        List<ASTNode.Caso> casos=new ArrayList<>(); List<ASTNode> defecto=null;
        while (!es(TokenType.LLA_DER,TokenType.FIN)) {
            if (es(TokenType.CASO)) {
                avanzar(); ASTNode v=litCaso(); consumir(TokenType.DOS_PUNTOS,"Se esperaba ':'");
                List<ASTNode> cu=new ArrayList<>();
                while(!es(TokenType.ROMPER,TokenType.CASO,TokenType.PORDEFECTO,TokenType.LLA_DER,TokenType.FIN)){ ASTNode s=sentencia(); if(s!=null) cu.add(s); }
                if(es(TokenType.ROMPER)){ avanzar(); consumir(TokenType.PUNTO_COMA,"Se esperaba ';'"); }
                casos.add(new ASTNode.Caso(v,cu));
            } else if (es(TokenType.PORDEFECTO)) {
                avanzar(); consumir(TokenType.DOS_PUNTOS,"Se esperaba ':'");
                defecto=new ArrayList<>();
                while(!es(TokenType.LLA_DER,TokenType.FIN)){ ASTNode s=sentencia(); if(s!=null) defecto.add(s); }
            } else { error("Se esperaba 'caso' o 'pordefecto'"); avanzar(); }
        }
        consumir(TokenType.LLA_DER,"Se esperaba '}'");
        return new ASTNode.SentSegun(expr,casos,defecto,tok.linea);
    }

    private ASTNode litCaso() {
        Token tok=actual();
        if(es(TokenType.NUM_ENTERO)){avanzar();return new ASTNode.LiteralEntero(Integer.parseInt(tok.valor),tok.linea);}
        if(es(TokenType.NUM_DECIMAL)){avanzar();return new ASTNode.LiteralDecimal(Double.parseDouble(tok.valor),tok.linea);}
        if(es(TokenType.CADENA_LIT)){avanzar();return new ASTNode.LiteralCadena(tok.valor,tok.linea);}
        error("Se esperaba literal en 'caso'"); return new ASTNode.LiteralEntero(0,tok.linea);
    }

    private ASTNode expresion()      { return exprO(); }
    private ASTNode exprO()          { ASTNode i=exprY(); while(es(TokenType.O)){Token op=avanzar();i=new ASTNode.OpBinario("||",i,exprY(),op.linea);} return i; }
    private ASTNode exprY()          { ASTNode i=exprIg(); while(es(TokenType.Y)){Token op=avanzar();i=new ASTNode.OpBinario("&&",i,exprIg(),op.linea);} return i; }
    private ASTNode exprIg()         { ASTNode i=exprRel(); while(es(TokenType.IGUAL,TokenType.DIFERENTE)){Token op=avanzar();i=new ASTNode.OpBinario(op.valor,i,exprRel(),op.linea);} return i; }
    private ASTNode exprRel()        { ASTNode i=exprAd(); while(es(TokenType.MENOR,TokenType.MAYOR,TokenType.MENOR_IGUAL,TokenType.MAYOR_IGUAL)){Token op=avanzar();i=new ASTNode.OpBinario(op.valor,i,exprAd(),op.linea);} return i; }
    private ASTNode exprAd()         { ASTNode i=exprMul(); while(es(TokenType.MAS,TokenType.MENOS)){Token op=avanzar();i=new ASTNode.OpBinario(op.valor,i,exprMul(),op.linea);} return i; }
    private ASTNode exprMul()        { ASTNode i=exprUn(); while(es(TokenType.POR,TokenType.ENTRE,TokenType.MODULO)){Token op=avanzar();i=new ASTNode.OpBinario(op.valor,i,exprUn(),op.linea);} return i; }
    private ASTNode exprUn()         { if(es(TokenType.NO)){Token op=avanzar();return new ASTNode.OpUnario("!",exprUn(),op.linea);} if(es(TokenType.MENOS)){Token op=avanzar();return new ASTNode.OpUnario("-",exprUn(),op.linea);} return primaria(); }
    private ASTNode primaria() {
        Token tok=actual();
        if(es(TokenType.NUM_ENTERO)){avanzar();return new ASTNode.LiteralEntero(Integer.parseInt(tok.valor),tok.linea);}
        if(es(TokenType.NUM_DECIMAL)){avanzar();return new ASTNode.LiteralDecimal(Double.parseDouble(tok.valor),tok.linea);}
        if(es(TokenType.CADENA_LIT)){avanzar();return new ASTNode.LiteralCadena(tok.valor,tok.linea);}
        if(es(TokenType.VERDADERO)){avanzar();return new ASTNode.LiteralBool(true,tok.linea);}
        if(es(TokenType.FALSO)){avanzar();return new ASTNode.LiteralBool(false,tok.linea);}
        if(es(TokenType.ID)){avanzar();return new ASTNode.Variable(tok.valor,tok.linea);}
        if(es(TokenType.PAR_IZQ)){avanzar();ASTNode e=expresion();consumir(TokenType.PAR_DER,"Se esperaba ')'");return e;}
        error("Expresion no reconocida: '"+tok.valor+"'"); avanzar(); return new ASTNode.LiteralEntero(0,tok.linea);
    }

    public void imprimirArbol(ASTNode nodo, String pf, boolean esUlt, boolean esRaiz) {
        if (nodo==null) return;
        String con = esRaiz?"" : (esUlt?"\\-- ":"+-- ");
        System.out.println(pf+con+etq(nodo));
        List<ASTNode> h=hijos(nodo);
        String npf = pf+(esRaiz?"    ":(esUlt?"    ":"|   "));
        for(int i=0;i<h.size();i++) imprimirArbol(h.get(i),npf,i==h.size()-1,false);
    }

    private String etq(ASTNode n) {
        if(n instanceof ASTNode.Programa)      return "[PROGRAMA] "+((ASTNode.Programa)n).nombre;
        if(n instanceof ASTNode.Declaracion)   { ASTNode.Declaracion d=(ASTNode.Declaracion)n; return "[DECL] "+d.tipo+" "+d.nombre; }
        if(n instanceof ASTNode.Asignacion)    return "[ASIGN] "+((ASTNode.Asignacion)n).nombre+" =";
        if(n instanceof ASTNode.OpBinario)     return "[OP] '"+((ASTNode.OpBinario)n).op+"'";
        if(n instanceof ASTNode.OpUnario)      return "[OP_UNARIO] '"+((ASTNode.OpUnario)n).op+"'";
        if(n instanceof ASTNode.LiteralEntero) return "[ENT] "+((ASTNode.LiteralEntero)n).valor;
        if(n instanceof ASTNode.LiteralDecimal)return "[DEC] "+((ASTNode.LiteralDecimal)n).valor;
        if(n instanceof ASTNode.LiteralCadena) return "[CAD] \""+((ASTNode.LiteralCadena)n).valor+"\"";
        if(n instanceof ASTNode.LiteralBool)   return "[BOOL] "+(((ASTNode.LiteralBool)n).valor?"verdadero":"falso");
        if(n instanceof ASTNode.Variable)      return "[VAR] "+((ASTNode.Variable)n).nombre;
        if(n instanceof ASTNode.SentImprimir)  return "[IMPRIMIR]";
        if(n instanceof ASTNode.SentLeer)      return "[LEER] "+((ASTNode.SentLeer)n).nombre;
        if(n instanceof ASTNode.SentSi)        return "[SI-SINO]";
        if(n instanceof ASTNode.SentMientras)  return "[MIENTRAS]";
        if(n instanceof ASTNode.SentHacer)     return "[HACER-MIENTRAS]";
        if(n instanceof ASTNode.SentPara)      return "[PARA]";
        if(n instanceof ASTNode.SentSegun)     return "[SEGUN]";
        return "[?] "+n.getClass().getSimpleName();
    }

    private List<ASTNode> hijos(ASTNode n) {
        List<ASTNode> h=new ArrayList<>();
        if(n instanceof ASTNode.Programa)      h.addAll(((ASTNode.Programa)n).cuerpo);
        else if(n instanceof ASTNode.Declaracion)  { if(((ASTNode.Declaracion)n).inicio!=null) h.add(((ASTNode.Declaracion)n).inicio); }
        else if(n instanceof ASTNode.Asignacion)   h.add(((ASTNode.Asignacion)n).expr);
        else if(n instanceof ASTNode.OpBinario)    { h.add(((ASTNode.OpBinario)n).izq); h.add(((ASTNode.OpBinario)n).der); }
        else if(n instanceof ASTNode.OpUnario)     h.add(((ASTNode.OpUnario)n).operando);
        else if(n instanceof ASTNode.SentImprimir) h.add(((ASTNode.SentImprimir)n).expr);
        else if(n instanceof ASTNode.SentSi)       { ASTNode.SentSi s=(ASTNode.SentSi)n; h.add(s.condicion); h.addAll(s.cuerpoSi); if(s.cuerpoSino!=null) h.addAll(s.cuerpoSino); }
        else if(n instanceof ASTNode.SentMientras) { ASTNode.SentMientras s=(ASTNode.SentMientras)n; h.add(s.condicion); h.addAll(s.cuerpo); }
        else if(n instanceof ASTNode.SentHacer)    { ASTNode.SentHacer s=(ASTNode.SentHacer)n; h.addAll(s.cuerpo); h.add(s.condicion); }
        else if(n instanceof ASTNode.SentPara)     { ASTNode.SentPara s=(ASTNode.SentPara)n; h.add(s.inicio); h.add(s.condicion); h.add(s.actualizacion); h.addAll(s.cuerpo); }
        else if(n instanceof ASTNode.SentSegun)    { ASTNode.SentSegun s=(ASTNode.SentSegun)n; h.add(s.expr); for(ASTNode.Caso c:s.casos){h.add(c.valor);h.addAll(c.cuerpo);} if(s.pordefecto!=null) h.addAll(s.pordefecto); }
        return h;
    }
}
