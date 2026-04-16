import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class Main {

    private static PrintStream out;
    static { try { out=new PrintStream(System.out,true,"UTF-8"); } catch(Exception e){ out=System.out; } }

    private static void cab(String t) { out.println("\n"+"=".repeat(64)); out.println(" ".repeat((64-t.length())/2)+t); out.println("=".repeat(64)); }
    private static void errores(String e, List<String> lista) {
        if(!lista.isEmpty()){ out.println("\n  +-- Errores en "+e+":"); for(String s:lista) out.println("  |  "+s); out.println("  +-- Total: "+lista.size()+" error(es)"); }
        else out.println("  OK Sin errores en "+e+".");
    }

    public static void main(String[] args) throws Exception {
        String fuente="programa_fuente.ps"; boolean ejecutar=true; List<String> entradas=new ArrayList<>();
        for(int i=0;i<args.length;i++){
            if(args[i].equals("--no-ejecutar")) ejecutar=false;
            else if(args[i].equals("--entradas")&&i+1<args.length) entradas=Arrays.asList(args[++i].split(","));
            else fuente=args[i];
        }
        compilar(fuente, ejecutar, entradas);
    }

    public static void compilar(String ruta, boolean ejecutar, List<String> entradas) throws Exception {
        Path path=Paths.get(ruta);
        if(!Files.exists(path)){ out.println("[Error] Archivo no encontrado: "+ruta); return; }
        String src=new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
        out.println("\n+================================================================+");
        out.println("|    COMPILADOR PS -- Universidad Politecnica de Chiapas         |");
        out.println("+================================================================+");
        out.println("  Archivo: "+ruta+"  |  "+src.lines().count()+" lineas");
        boolean hayErr=false;

        cab("FASE 1: ANALISIS LEXICO");
        Lexer lexer=new Lexer(src); List<Token> tokens=lexer.tokenizar();
        out.println("\n  Tokens encontrados: "+(tokens.size()-1)+"\n");
        lexer.imprimirTabla(); errores("Analisis Lexico",lexer.getErrores());
        if(!lexer.getErrores().isEmpty()) hayErr=true;

        cab("FASE 2: ANALISIS SINTACTICO");
        Parser parser=new Parser(tokens); ASTNode.Programa ast=parser.analizar();
        errores("Analisis Sintactico",parser.getErrores());
        if(!parser.getErrores().isEmpty()) hayErr=true;
        if(ast!=null){ out.println("\n  Arbol Sintactico (ASA):\n"); parser.imprimirArbol(ast,"",true,true); }
        else out.println("\n  [!] ASA no generado por errores sintacticos.");

        cab("FASE 3: ANALISIS SEMANTICO");
        SemanticAnalyzer sem=new SemanticAnalyzer(); sem.analizar(ast);
        errores("Analisis Semantico",sem.errores);
        if(!sem.avisos.isEmpty()){ out.println("\n  Avisos:"); for(String a:sem.avisos) out.println("    "+a); }
        if(!sem.errores.isEmpty()) hayErr=true;
        out.println("\n  Tabla de Simbolos:\n"); sem.tabla.imprimir();

        cab("FASE 4: CODIGO INTERMEDIO (Cuadruplos / TAC)");
        if(ast==null||hayErr){ out.println("\n  [!] Se omite por errores previos."); resumen(lexer,parser,sem); return; }
        CodeGenerator gen=new CodeGenerator(sem.tabla); gen.generar(ast);
        out.println("\n  Cuadruplos generados: "+gen.getCuadruplos().size()+"\n"); gen.imprimirTabla();

        cab("FASE 5: CODIGO OBJETO (Instrucciones MV-PS)");
        List<Instruccion> obj=gen.generarCodObjeto();
        out.println("\n  Instrucciones: "+obj.size()+"\n"); gen.imprimirCodObjeto(obj);

        if(ejecutar){
            cab("FASE 6: EJECUCION DEL PROGRAMA");
            VirtualMachine mv=new VirtualMachine(sem.tabla,entradas); boolean ok=mv.ejecutar(obj);
            if(!ok||!mv.getErrores().isEmpty()) errores("Ejecucion",mv.getErrores());
            else out.println("\n  OK Programa termino. Salida: "+mv.getSalida().size()+" linea(s).");
        }
        resumen(lexer,parser,sem);
    }

    private static void resumen(Lexer l, Parser p, SemanticAnalyzer s){
        cab("RESUMEN");
        int t=l.getErrores().size()+p.getErrores().size()+s.errores.size();
        if(t==0) out.println("  OK Compilacion exitosa.");
        else{ out.println("  !! "+t+" error(es) en total."); out.println("     Lexico: "+l.getErrores().size()+"  Sintactico: "+p.getErrores().size()+"  Semantico: "+s.errores.size()); }
        out.println();
    }
}
