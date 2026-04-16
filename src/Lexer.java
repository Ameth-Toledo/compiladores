import java.util.*;

public class Lexer {

    private final String       fuente;
    private int                pos, linea, columna;
    private final List<Token>  tokens  = new ArrayList<>();
    private final List<String> errores = new ArrayList<>();

    private static final Map<String, TokenType> RESERVADAS = new HashMap<>();
    static {
        RESERVADAS.put("entero",     TokenType.ENTERO_TIPO);
        RESERVADAS.put("decimal",    TokenType.DECIMAL_TIPO);
        RESERVADAS.put("cadena",     TokenType.CADENA_TIPO);
        RESERVADAS.put("booleano",   TokenType.BOOLEANO_TIPO);
        RESERVADAS.put("si",         TokenType.SI);
        RESERVADAS.put("sino",       TokenType.SINO);
        RESERVADAS.put("mientras",   TokenType.MIENTRAS);
        RESERVADAS.put("hacer",      TokenType.HACER);
        RESERVADAS.put("para",       TokenType.PARA);
        RESERVADAS.put("segun",      TokenType.SEGUN);
        RESERVADAS.put("caso",       TokenType.CASO);
        RESERVADAS.put("romper",     TokenType.ROMPER);
        RESERVADAS.put("pordefecto", TokenType.PORDEFECTO);
        RESERVADAS.put("imprimir",   TokenType.IMPRIMIR);
        RESERVADAS.put("leer",       TokenType.LEER);
        RESERVADAS.put("programa",   TokenType.PROGRAMA);
        RESERVADAS.put("verdadero",  TokenType.VERDADERO);
        RESERVADAS.put("falso",      TokenType.FALSO);
    }

    public Lexer(String fuente) { this.fuente = fuente; this.pos = 0; this.linea = 1; this.columna = 1; }

    public List<Token>  getTokens()  { return tokens;  }
    public List<String> getErrores() { return errores; }

    private char ver()        { return ver(0); }
    private char ver(int off) { int p = pos+off; return p < fuente.length() ? fuente.charAt(p) : '\0'; }
    private char avanzar()    { char c = fuente.charAt(pos++); if(c=='\n'){linea++;columna=1;}else{columna++;} return c; }
    private void error(String m) { errores.add("[Error Lexico] Linea "+linea+", Col "+columna+": "+m); }

    private void omitir() {
        while (pos < fuente.length()) {
            char c = ver();
            if (c==' '||c=='\t'||c=='\r'||c=='\n') { avanzar(); }
            else if (c=='/'&&ver(1)=='/') { while(pos<fuente.length()&&ver()!='\n') avanzar(); }
            else if (c=='/'&&ver(1)=='*') {
                avanzar(); avanzar();
                boolean ok = false;
                while(pos<fuente.length()){ if(ver()=='*'&&ver(1)=='/'){avanzar();avanzar();ok=true;break;} avanzar(); }
                if(!ok) error("Comentario de bloque sin cerrar");
            } else break;
        }
    }

    private Token leerCadena() {
        int lin=linea, col=columna; avanzar();
        StringBuilder sb = new StringBuilder();
        while (pos<fuente.length()&&ver()!='"') {
            if (ver()=='\n') { error("Cadena sin cerrar"); break; }
            if (ver()=='\\') {
                avanzar(); char e=avanzar();
                switch(e){ case 'n':sb.append('\n');break; case 't':sb.append('\t');break;
                           case '"':sb.append('"');break; case '\\':sb.append('\\');break; default:sb.append(e); }
            } else sb.append(avanzar());
        }
        if (pos<fuente.length()) avanzar(); else error("Cadena sin cerrar al final del archivo");
        return new Token(TokenType.CADENA_LIT, sb.toString(), lin, col);
    }

    private Token leerNumero() {
        int lin=linea, col=columna; StringBuilder sb=new StringBuilder();
        while(pos<fuente.length()&&Character.isDigit(ver())) sb.append(avanzar());
        boolean dec = (ver()=='.'&&Character.isDigit(ver(1)));
        if (dec) { sb.append(avanzar()); while(pos<fuente.length()&&Character.isDigit(ver())) sb.append(avanzar()); }
        return new Token(dec?TokenType.NUM_DECIMAL:TokenType.NUM_ENTERO, sb.toString(), lin, col);
    }

    private Token leerIdOReservada() {
        int lin=linea, col=columna; StringBuilder sb=new StringBuilder();
        while(pos<fuente.length()&&(Character.isLetterOrDigit(ver())||ver()=='_')) sb.append(avanzar());
        String s=sb.toString();
        return new Token(RESERVADAS.getOrDefault(s, TokenType.ID), s, lin, col);
    }

    public List<Token> tokenizar() {
        while (pos < fuente.length()) {
            omitir();
            if (pos >= fuente.length()) break;
            char c=ver(); int lin=linea, col=columna;
            if      (c=='"')                           tokens.add(leerCadena());
            else if (Character.isDigit(c))             tokens.add(leerNumero());
            else if (Character.isLetter(c)||c=='_')    tokens.add(leerIdOReservada());
            else if (c=='='&&ver(1)=='=')  { avanzar();avanzar(); tokens.add(new Token(TokenType.IGUAL,       "==",lin,col)); }
            else if (c=='!'&&ver(1)=='=')  { avanzar();avanzar(); tokens.add(new Token(TokenType.DIFERENTE,   "!=",lin,col)); }
            else if (c=='<'&&ver(1)=='=')  { avanzar();avanzar(); tokens.add(new Token(TokenType.MENOR_IGUAL, "<=",lin,col)); }
            else if (c=='>'&&ver(1)=='=')  { avanzar();avanzar(); tokens.add(new Token(TokenType.MAYOR_IGUAL, ">=",lin,col)); }
            else if (c=='&'&&ver(1)=='&')  { avanzar();avanzar(); tokens.add(new Token(TokenType.Y,           "&&",lin,col)); }
            else if (c=='|'&&ver(1)=='|')  { avanzar();avanzar(); tokens.add(new Token(TokenType.O,           "||",lin,col)); }
            else {
                switch(c) {
                    case '=': avanzar(); tokens.add(new Token(TokenType.ASIGNAR,    "=", lin,col)); break;
                    case '+': avanzar(); tokens.add(new Token(TokenType.MAS,        "+", lin,col)); break;
                    case '-': avanzar(); tokens.add(new Token(TokenType.MENOS,      "-", lin,col)); break;
                    case '*': avanzar(); tokens.add(new Token(TokenType.POR,        "*", lin,col)); break;
                    case '/': avanzar(); tokens.add(new Token(TokenType.ENTRE,      "/", lin,col)); break;
                    case '%': avanzar(); tokens.add(new Token(TokenType.MODULO,     "%", lin,col)); break;
                    case '!': avanzar(); tokens.add(new Token(TokenType.NO,         "!", lin,col)); break;
                    case '<': avanzar(); tokens.add(new Token(TokenType.MENOR,      "<", lin,col)); break;
                    case '>': avanzar(); tokens.add(new Token(TokenType.MAYOR,      ">", lin,col)); break;
                    case '(': avanzar(); tokens.add(new Token(TokenType.PAR_IZQ,    "(", lin,col)); break;
                    case ')': avanzar(); tokens.add(new Token(TokenType.PAR_DER,    ")", lin,col)); break;
                    case '{': avanzar(); tokens.add(new Token(TokenType.LLA_IZQ,    "{", lin,col)); break;
                    case '}': avanzar(); tokens.add(new Token(TokenType.LLA_DER,    "}", lin,col)); break;
                    case ';': avanzar(); tokens.add(new Token(TokenType.PUNTO_COMA, ";", lin,col)); break;
                    case ',': avanzar(); tokens.add(new Token(TokenType.COMA,       ",", lin,col)); break;
                    case ':': avanzar(); tokens.add(new Token(TokenType.DOS_PUNTOS, ":", lin,col)); break;
                    default:
                        error("Caracter no reconocido: '"+c+"'");
                        avanzar();
                        tokens.add(new Token(TokenType.ERROR, String.valueOf(c), lin, col));
                }
            }
        }
        tokens.add(new Token(TokenType.FIN, "EOF", linea, columna));
        return tokens;
    }

    public void imprimirTabla() {
        String sep = "+"+r('-',5)+"+"+r('-',22)+"+"+r('-',30)+"+"+r('-',8)+"+"+r('-',6)+"+";
        System.out.println(sep);
        System.out.printf("| %-3s | %-20s | %-28s | %-6s | %-4s |%n","#","Tipo","Valor","Linea","Col");
        System.out.println(sep);
        for (int i=0;i<tokens.size();i++) {
            Token t=tokens.get(i);
            String v = t.tipo==TokenType.CADENA_LIT ? "\""+t.valor+"\"" : (t.valor==null?"EOF":t.valor);
            System.out.printf("| %-3d | %-20s | %-28s | %-6d | %-4d |%n",i+1,t.tipo.name(),v,t.linea,t.columna);
        }
        System.out.println(sep);
    }

    private static String r(char c,int n){ StringBuilder s=new StringBuilder(n); for(int i=0;i<n;i++)s.append(c); return s.toString(); }
}
