public class Token {
    public final TokenType tipo;
    public final String    valor;
    public final int       linea;
    public final int       columna;

    public Token(TokenType tipo, String valor, int linea, int columna) {
        this.tipo    = tipo;
        this.valor   = valor;
        this.linea   = linea;
        this.columna = columna;
    }

    @Override
    public String toString() {
        String v = valor == null ? "EOF" : valor;
        return String.format("Token(%-18s | %-22s | lin=%d, col=%d)", tipo.name(), v, linea, columna);
    }
}
