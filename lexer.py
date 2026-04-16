# =============================================================================
#  lexer.py — Analizador Léxico del Lenguaje PS
#  Universidad Politécnica de Chiapas
# =============================================================================

from enum import Enum, auto


class TipoToken(Enum):
    # ── Tipos de dato ──────────────────────────────────────────────────────────
    ENTERO_TIPO   = auto()
    DECIMAL_TIPO  = auto()
    CADENA_TIPO   = auto()
    BOOLEANO_TIPO = auto()
    # ── Sentencias de control ──────────────────────────────────────────────────
    SI            = auto()
    SINO          = auto()
    MIENTRAS      = auto()
    HACER         = auto()
    PARA          = auto()
    SEGUN         = auto()
    CASO          = auto()
    ROMPER        = auto()
    PORDEFECTO    = auto()
    # ── E/S y estructura ───────────────────────────────────────────────────────
    IMPRIMIR      = auto()
    LEER          = auto()
    PROGRAMA      = auto()
    # ── Literales booleanos ────────────────────────────────────────────────────
    VERDADERO     = auto()
    FALSO         = auto()
    # ── Identificadores y literales ────────────────────────────────────────────
    ID            = auto()
    NUM_ENTERO    = auto()
    NUM_DECIMAL   = auto()
    CADENA_LIT    = auto()
    # ── Operadores aritméticos ─────────────────────────────────────────────────
    MAS           = auto()   # +
    MENOS         = auto()   # -
    POR           = auto()   # *
    ENTRE         = auto()   # /
    MODULO        = auto()   # %
    # ── Asignación ────────────────────────────────────────────────────────────
    ASIGNAR       = auto()   # =
    # ── Operadores relacionales ────────────────────────────────────────────────
    IGUAL         = auto()   # ==
    DIFERENTE     = auto()   # !=
    MENOR         = auto()   # <
    MAYOR         = auto()   # >
    MENOR_IGUAL   = auto()   # <=
    MAYOR_IGUAL   = auto()   # >=
    # ── Operadores lógicos ────────────────────────────────────────────────────
    Y             = auto()   # &&
    O             = auto()   # ||
    NO            = auto()   # !
    # ── Delimitadores ─────────────────────────────────────────────────────────
    PAR_IZQ       = auto()   # (
    PAR_DER       = auto()   # )
    LLA_IZQ       = auto()   # {
    LLA_DER       = auto()   # }
    PUNTO_COMA    = auto()   # ;
    COMA          = auto()   # ,
    DOS_PUNTOS    = auto()   # :
    # ── Especiales ────────────────────────────────────────────────────────────
    FIN           = auto()   # EOF
    ERROR         = auto()


# Tabla de palabras reservadas → tipo de token
PALABRAS_RESERVADAS = {
    'entero':      TipoToken.ENTERO_TIPO,
    'decimal':     TipoToken.DECIMAL_TIPO,
    'cadena':      TipoToken.CADENA_TIPO,
    'booleano':    TipoToken.BOOLEANO_TIPO,
    'si':          TipoToken.SI,
    'sino':        TipoToken.SINO,
    'mientras':    TipoToken.MIENTRAS,
    'hacer':       TipoToken.HACER,
    'para':        TipoToken.PARA,
    'segun':       TipoToken.SEGUN,
    'caso':        TipoToken.CASO,
    'romper':      TipoToken.ROMPER,
    'pordefecto':  TipoToken.PORDEFECTO,
    'imprimir':    TipoToken.IMPRIMIR,
    'leer':        TipoToken.LEER,
    'programa':    TipoToken.PROGRAMA,
    'verdadero':   TipoToken.VERDADERO,
    'falso':       TipoToken.FALSO,
}


class Token:
    """Unidad léxica reconocida por el analizador."""

    def __init__(self, tipo: TipoToken, valor, linea: int, columna: int):
        self.tipo    = tipo
        self.valor   = valor
        self.linea   = linea
        self.columna = columna

    def __repr__(self):
        return (f"Token({self.tipo.name:<18} | valor={str(self.valor):<20} "
                f"| línea={self.linea}, col={self.columna})")


# =============================================================================
class AnalizadorLexico:
    """Convierte el código fuente en una secuencia de tokens."""

    def __init__(self, fuente: str):
        self.fuente   = fuente
        self.pos      = 0
        self.linea    = 1
        self.columna  = 1
        self.tokens   = []
        self.errores  = []

    # ── Auxiliares de lectura ─────────────────────────────────────────────────

    def _ver(self, offset: int = 0):
        """Mira el carácter en pos+offset sin consumirlo."""
        p = self.pos + offset
        return self.fuente[p] if p < len(self.fuente) else None

    def _avanzar(self) -> str:
        """Consume y retorna el carácter actual."""
        ch = self.fuente[self.pos]
        self.pos += 1
        if ch == '\n':
            self.linea   += 1
            self.columna  = 1
        else:
            self.columna += 1
        return ch

    def _error(self, msg: str):
        self.errores.append(
            f"[Error Léxico] Línea {self.linea}, Col {self.columna}: {msg}"
        )

    # ── Omisión de espacios y comentarios ────────────────────────────────────

    def _omitir(self):
        while self.pos < len(self.fuente):
            ch = self._ver()
            if ch in ' \t\r\n':
                self._avanzar()
            elif ch == '/' and self._ver(1) == '/':           # comentario línea
                while self.pos < len(self.fuente) and self._ver() != '\n':
                    self._avanzar()
            elif ch == '/' and self._ver(1) == '*':           # comentario bloque
                self._avanzar(); self._avanzar()
                cerrado = False
                while self.pos < len(self.fuente):
                    if self._ver() == '*' and self._ver(1) == '/':
                        self._avanzar(); self._avanzar()
                        cerrado = True
                        break
                    self._avanzar()
                if not cerrado:
                    self._error("Comentario de bloque sin cerrar")
            else:
                break

    # ── Lectores especializados ───────────────────────────────────────────────

    def _leer_cadena(self) -> Token:
        lin, col = self.linea, self.columna
        self._avanzar()   # consume la " inicial
        valor = ''
        while self.pos < len(self.fuente) and self._ver() != '"':
            if self._ver() == '\n':
                self._error("Cadena sin cerrar (salto de línea no permitido)")
                break
            if self._ver() == '\\':
                self._avanzar()
                esc = self._avanzar()
                valor += {'n': '\n', 't': '\t', '"': '"',
                          '\\': '\\', 'r': '\r'}.get(esc, esc)
            else:
                valor += self._avanzar()
        if self.pos < len(self.fuente):
            self._avanzar()   # consume la " final
        else:
            self._error("Cadena sin cerrar al final del archivo")
        return Token(TipoToken.CADENA_LIT, valor, lin, col)

    def _leer_numero(self) -> Token:
        lin, col = self.linea, self.columna
        valor = ''
        es_decimal = False
        while self.pos < len(self.fuente) and self._ver().isdigit():
            valor += self._avanzar()
        if (self.pos < len(self.fuente)
                and self._ver() == '.'
                and self._ver(1) is not None
                and self._ver(1).isdigit()):
            es_decimal = True
            valor += self._avanzar()   # consume el punto
            while self.pos < len(self.fuente) and self._ver().isdigit():
                valor += self._avanzar()
        if es_decimal:
            return Token(TipoToken.NUM_DECIMAL, float(valor), lin, col)
        return Token(TipoToken.NUM_ENTERO, int(valor), lin, col)

    def _leer_id_o_reservada(self) -> Token:
        lin, col = self.linea, self.columna
        valor = ''
        while self.pos < len(self.fuente) and (
                self._ver().isalnum() or self._ver() == '_'):
            valor += self._avanzar()
        tipo = PALABRAS_RESERVADAS.get(valor, TipoToken.ID)
        return Token(tipo, valor, lin, col)

    # ── Tokenización principal ────────────────────────────────────────────────

    def tokenizar(self) -> list:
        """
        Recorre el código fuente y produce la lista de tokens.
        Retorna la lista; los errores se acumulan en self.errores.
        """
        while self.pos < len(self.fuente):
            self._omitir()
            if self.pos >= len(self.fuente):
                break

            ch  = self._ver()
            lin = self.linea
            col = self.columna

            # ── Cadena de texto ──────────────────────────────────────────────
            if ch == '"':
                self.tokens.append(self._leer_cadena())

            # ── Número ──────────────────────────────────────────────────────
            elif ch.isdigit():
                self.tokens.append(self._leer_numero())

            # ── Identificador / palabra reservada ───────────────────────────
            elif ch.isalpha() or ch == '_':
                self.tokens.append(self._leer_id_o_reservada())

            # ── Operadores de dos caracteres y asignación ───────────────────
            elif ch == '=' and self._ver(1) == '=':
                self._avanzar(); self._avanzar()
                self.tokens.append(Token(TipoToken.IGUAL, '==', lin, col))
            elif ch == '!' and self._ver(1) == '=':
                self._avanzar(); self._avanzar()
                self.tokens.append(Token(TipoToken.DIFERENTE, '!=', lin, col))
            elif ch == '<' and self._ver(1) == '=':
                self._avanzar(); self._avanzar()
                self.tokens.append(Token(TipoToken.MENOR_IGUAL, '<=', lin, col))
            elif ch == '>' and self._ver(1) == '=':
                self._avanzar(); self._avanzar()
                self.tokens.append(Token(TipoToken.MAYOR_IGUAL, '>=', lin, col))
            elif ch == '&' and self._ver(1) == '&':
                self._avanzar(); self._avanzar()
                self.tokens.append(Token(TipoToken.Y, '&&', lin, col))
            elif ch == '|' and self._ver(1) == '|':
                self._avanzar(); self._avanzar()
                self.tokens.append(Token(TipoToken.O, '||', lin, col))

            # ── Operadores de un carácter ────────────────────────────────────
            elif ch == '=':
                self._avanzar()
                self.tokens.append(Token(TipoToken.ASIGNAR, '=', lin, col))
            elif ch == '+':
                self._avanzar()
                self.tokens.append(Token(TipoToken.MAS, '+', lin, col))
            elif ch == '-':
                self._avanzar()
                self.tokens.append(Token(TipoToken.MENOS, '-', lin, col))
            elif ch == '*':
                self._avanzar()
                self.tokens.append(Token(TipoToken.POR, '*', lin, col))
            elif ch == '/':
                self._avanzar()
                self.tokens.append(Token(TipoToken.ENTRE, '/', lin, col))
            elif ch == '%':
                self._avanzar()
                self.tokens.append(Token(TipoToken.MODULO, '%', lin, col))
            elif ch == '!':
                self._avanzar()
                self.tokens.append(Token(TipoToken.NO, '!', lin, col))
            elif ch == '<':
                self._avanzar()
                self.tokens.append(Token(TipoToken.MENOR, '<', lin, col))
            elif ch == '>':
                self._avanzar()
                self.tokens.append(Token(TipoToken.MAYOR, '>', lin, col))
            elif ch == '(':
                self._avanzar()
                self.tokens.append(Token(TipoToken.PAR_IZQ, '(', lin, col))
            elif ch == ')':
                self._avanzar()
                self.tokens.append(Token(TipoToken.PAR_DER, ')', lin, col))
            elif ch == '{':
                self._avanzar()
                self.tokens.append(Token(TipoToken.LLA_IZQ, '{', lin, col))
            elif ch == '}':
                self._avanzar()
                self.tokens.append(Token(TipoToken.LLA_DER, '}', lin, col))
            elif ch == ';':
                self._avanzar()
                self.tokens.append(Token(TipoToken.PUNTO_COMA, ';', lin, col))
            elif ch == ',':
                self._avanzar()
                self.tokens.append(Token(TipoToken.COMA, ',', lin, col))
            elif ch == ':':
                self._avanzar()
                self.tokens.append(Token(TipoToken.DOS_PUNTOS, ':', lin, col))

            # ── Carácter no reconocido ───────────────────────────────────────
            else:
                self._error(f"Carácter no reconocido: '{ch}'")
                self._avanzar()
                self.tokens.append(Token(TipoToken.ERROR, ch, lin, col))

        self.tokens.append(Token(TipoToken.FIN, None, self.linea, self.columna))
        return self.tokens

    # ── Reporte tabular ───────────────────────────────────────────────────────

    def imprimir_tabla(self):
        """Imprime la tabla de tokens encontrados."""
        sep = "+" + "-"*5 + "+" + "-"*22 + "+" + "-"*28 + "+" + "-"*8 + "+" + "-"*6 + "+"
        print(sep)
        print(f"| {'#':<3} | {'Tipo':<20} | {'Valor':<26} | {'Línea':<6} | {'Col':<4} |")
        print(sep)
        for i, tok in enumerate(self.tokens, 1):
            v = repr(tok.valor) if isinstance(tok.valor, str) else str(tok.valor)
            print(f"| {i:<3} | {tok.tipo.name:<20} | {v:<26} | {tok.linea:<6} | {tok.columna:<4} |")
        print(sep)
