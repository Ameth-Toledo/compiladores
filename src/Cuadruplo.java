public class Cuadruplo {
    public final String operacion, arg1, arg2, resultado;

    public Cuadruplo(String op, String a1, String a2, String r) {
        operacion = op!=null?op:""; arg1=a1!=null?a1:""; arg2=a2!=null?a2:""; resultado=r!=null?r:"";
    }
}
