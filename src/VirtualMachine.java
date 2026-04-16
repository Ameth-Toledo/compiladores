import java.util.*;

public class VirtualMachine {

    private final Map<String,Object>      vars      = new HashMap<>();
    private final Deque<Object>           pila      = new ArrayDeque<>();
    private final Map<String,Integer>     etiquetas = new HashMap<>();
    private int                           pc        = 0;
    private final List<String>            salida    = new ArrayList<>();
    private final List<String>            errores   = new ArrayList<>();
    private final SemanticAnalyzer.TablaSimbolos tabla;
    private final Queue<String>           entradas;
    private final Scanner                 scanner   = new Scanner(System.in, "UTF-8");

    public List<String> getSalida()  { return salida;  }
    public List<String> getErrores() { return errores; }

    public VirtualMachine(SemanticAnalyzer.TablaSimbolos t, List<String> ent) {
        tabla = t; entradas = new LinkedList<>(ent==null?Collections.emptyList():ent);
    }

    private void push(Object v) { pila.push(v); }
    private Object pop()        { if(pila.isEmpty()) throw new RuntimeException("Pila vacia"); return pila.pop(); }

    private void cargar(String arg) {
        if(arg==null||arg.isEmpty()){push(null);return;}
        if(arg.equals("verdadero")){push(Boolean.TRUE);return;}
        if(arg.equals("falso"))    {push(Boolean.FALSE);return;}
        if((arg.startsWith("'")&&arg.endsWith("'"))||(arg.startsWith("\"")&&arg.endsWith("\""))){push(arg.substring(1,arg.length()-1));return;}
        try{push(Integer.parseInt(arg));return;}catch(NumberFormatException e){}
        try{push(Double.parseDouble(arg));return;}catch(NumberFormatException e){}
        if(vars.containsKey(arg)){push(vars.get(arg));return;}
        String tp=tabla!=null?tabla.tipoDe(arg):"entero";
        switch(tp){case"decimal":push(0.0);break;case"cadena":push("");break;case"booleano":push(false);break;default:push(0);}
    }

    private void indexar(List<Instruccion> inst) { for(int i=0;i<inst.size();i++) if(inst.get(i).opcode.equals("LABEL")) etiquetas.put(inst.get(i).arg1,i); }

    public boolean ejecutar(List<Instruccion> inst) {
        indexar(inst); pc=0;
        System.out.println("\n"+"=".repeat(60));
        System.out.println("  EJECUCION (Maquina Virtual PS)");
        System.out.println("=".repeat(60));
        while(pc<inst.size()) {
            Instruccion ins=inst.get(pc);
            try { if(!exec(ins,inst)) pc++; }
            catch(Exception e) { String m="[Error MV] PC="+pc+" ("+ins.opcode+"): "+e.getMessage(); errores.add(m); System.out.println("  !! "+m); return false; }
        }
        System.out.println("=".repeat(60));
        return true;
    }

    private boolean exec(Instruccion ins, List<Instruccion> inst) {
        switch(ins.opcode) {
            case "LOAD":  cargar(ins.arg1); break;
            case "STORE": vars.put(ins.arg1,pop()); break;
            case "ADD": { Object b=pop(),a=pop(); push((a instanceof String||b instanceof String)?aStr(a)+aStr(b):suma(a,b)); break; }
            case "SUB": { Object b=pop(),a=pop(); push(resta(a,b)); break; }
            case "MUL": { Object b=pop(),a=pop(); push(mult(a,b)); break; }
            case "DIV": { Object b=pop(),a=pop(); double db=toDbl(b); if(db==0) throw new RuntimeException("Division entre cero"); push((a instanceof Double||b instanceof Double)?toDbl(a)/db:toInt(a)/toInt(b)); break; }
            case "MOD": { Object b=pop(),a=pop(); push(toInt(a)%toInt(b)); break; }
            case "NEG": { Object a=pop(); push(a instanceof Double?-(Double)a:-toInt(a)); break; }
            case "NOT": push(!toBool(pop())); break;
            case "AND": { Object b=pop(),a=pop(); push(toBool(a)&&toBool(b)); break; }
            case "OR":  { Object b=pop(),a=pop(); push(toBool(a)||toBool(b)); break; }
            case "EQ":  { Object b=pop(),a=pop(); push(iguales(a,b));    break; }
            case "NEQ": { Object b=pop(),a=pop(); push(!iguales(a,b));   break; }
            case "LT":  { Object b=pop(),a=pop(); push(cmp(a,b)<0);  break; }
            case "GT":  { Object b=pop(),a=pop(); push(cmp(a,b)>0);  break; }
            case "LE":  { Object b=pop(),a=pop(); push(cmp(a,b)<=0); break; }
            case "GE":  { Object b=pop(),a=pop(); push(cmp(a,b)>=0); break; }
            case "LABEL": break;
            case "JMP":       if(!etiquetas.containsKey(ins.arg1)) throw new RuntimeException("Etiqueta no encontrada: "+ins.arg1); pc=etiquetas.get(ins.arg1); return true;
            case "JMP_FALSE": if(!toBool(pop())){ if(!etiquetas.containsKey(ins.arg1)) throw new RuntimeException("Etiqueta: "+ins.arg1); pc=etiquetas.get(ins.arg1); return true; } break;
            case "JMP_TRUE":  if( toBool(pop())){ if(!etiquetas.containsKey(ins.arg1)) throw new RuntimeException("Etiqueta: "+ins.arg1); pc=etiquetas.get(ins.arg1); return true; } break;
            case "PRINT": { String s=aStr(pop()); salida.add(s); System.out.println("  >> "+s); break; }
            case "READ":  { vars.put(ins.arg1, leerEntrada(ins.arg1, ins.arg2.isEmpty()?"cadena":ins.arg2)); break; }
            default: errores.add("[Aviso MV] Instruccion no reconocida: "+ins.opcode);
        }
        return false;
    }

    private Object leerEntrada(String nom, String tipo) {
        String raw;
        if(!entradas.isEmpty()){ raw=entradas.poll(); System.out.printf("  [leer] %s <- \"%s\"  (entrada predefinida)%n",nom,raw); }
        else { System.out.printf("  Ingrese '%s' (%s): ",nom,tipo); raw=scanner.hasNextLine()?scanner.nextLine():""; }
        try { switch(tipo){ case"entero":return Integer.parseInt(raw.trim()); case"decimal":return Double.parseDouble(raw.trim()); case"booleano":{ String r=raw.trim().toLowerCase(); return r.equals("verdadero")||r.equals("true")||r.equals("1")||r.equals("si"); } } } catch(NumberFormatException e){}
        return raw;
    }

    private int    toInt(Object v)  { if(v instanceof Integer)return(Integer)v; if(v instanceof Double)return((Double)v).intValue(); try{return Integer.parseInt(v.toString());}catch(Exception e){return 0;} }
    private double toDbl(Object v)  { if(v instanceof Double)return(Double)v; if(v instanceof Integer)return(double)(Integer)v; try{return Double.parseDouble(v.toString());}catch(Exception e){return 0;} }
    private boolean toBool(Object v){ if(v instanceof Boolean)return(Boolean)v; if(v instanceof Integer)return(Integer)v!=0; if(v instanceof String)return!((String)v).isEmpty(); return v!=null; }
    private boolean iguales(Object a,Object b){ if(a instanceof Number&&b instanceof Number) return toDbl(a)==toDbl(b); return a!=null?a.equals(b):b==null; }
    private int cmp(Object a,Object b){ if(a instanceof Number&&b instanceof Number) return Double.compare(toDbl(a),toDbl(b)); if(a instanceof String&&b instanceof String) return((String)a).compareTo((String)b); return 0; }
    private Object suma(Object a,Object b)  { if(a instanceof Double||b instanceof Double) return toDbl(a)+toDbl(b); return toInt(a)+toInt(b); }
    private Object resta(Object a,Object b) { if(a instanceof Double||b instanceof Double) return toDbl(a)-toDbl(b); return toInt(a)-toInt(b); }
    private Object mult(Object a,Object b)  { if(a instanceof Double||b instanceof Double) return toDbl(a)*toDbl(b); return toInt(a)*toInt(b); }
    private String aStr(Object v) {
        if(v==null) return "null";
        if(v instanceof Boolean) return(Boolean)v?"verdadero":"falso";
        if(v instanceof Double){ double d=(Double)v; return(d==Math.floor(d)&&!Double.isInfinite(d))?String.valueOf((long)d):String.valueOf(d); }
        return v.toString();
    }
}
