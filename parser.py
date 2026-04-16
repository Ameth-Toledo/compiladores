# =============================================================================
#  parser.py — Analizador Sintáctico (Descenso Recursivo)
#  Universidad Politécnica de Chiapas
# =============================================================================

from lexer     import TipoToken, Token
from ast_nodes import (
    Programa, Declaracion, Asignacion,
    OpBinario, OpUnario,
    LiteralEntero, LiteralDecimal, LiteralCadena, LiteralBool, Variable,
    SentImprimir, SentLeer,
    SentSi, SentMientras, SentHacer, SentPara, SentSegun,
)

TT = TipoToken   # alias corto

TIPOS = {TT.ENTERO_TIPO, TT.DECIMAL_TIPO, TT.CADENA_TIPO, TT.BOOLEANO_TIPO}


class ErrorSintactico(Exception):
    def __init__(self, mensaje, linea=0, col=0):
        super().__init__(mensaje)
        self.linea = linea
        self.col   = col


# =============================================================================
class AnalizadorSintactico:
    """
    Convierte la secuencia de tokens en un AST.
    Usa análisis de descenso recursivo predictivo.
    """

    def __init__(self, tokens: list):
        self.tokens  = tokens
        self.pos     = 0
        self.errores = []

    # ── Primitivas de navegación ─────────────────────────────────────────────

    def _actual(self) -> Token:
        return self.tokens[self.pos]

    def _avanzar(self) -> Token:
        tok = self.tokens[self.pos]
        if tok.tipo != TT.FIN:
            self.pos += 1
        return tok

    def _consumir(self, tipo: TipoToken, msg: str = "") -> Token:
        tok = self._actual()
        if tok.tipo != tipo:
            err = (msg or
                   f"Se esperaba '{tipo.name}' pero se encontró "
                   f"'{tok.tipo.name}' ('{tok.valor}')")
            raise ErrorSintactico(err, tok.linea, tok.columna)
        return self._avanzar()

    def _es(self, *tipos) -> bool:
        return self._actual().tipo in tipos

    def _error(self, msg: str):
        tok = self._actual()
        self.errores.append(
            f"[Error Sintáctico] Línea {tok.linea}, Col {tok.columna}: {msg}"
        )

    # ── Recuperación de errores (sincronización) ─────────────────────────────

    def _sincronizar(self, hasta):
        """Descarta tokens hasta encontrar uno de los tipos en 'hasta'."""
        while not self._es(TT.FIN) and not self._es(*hasta):
            self._avanzar()

    # =========================================================================
    # Regla inicial
    # =========================================================================

    def analizar(self) -> Programa:
        try:
            return self._programa()
        except ErrorSintactico as e:
            self.errores.append(
                f"[Error Sintáctico] Línea {e.linea}, Col {e.col}: {e}"
            )
            return None

    # ── programa → 'programa' ID '{' lista_sent '}' ──────────────────────────

    def _programa(self) -> Programa:
        tok = self._consumir(TT.PROGRAMA, "Se esperaba la palabra 'programa'")
        nombre = self._consumir(TT.ID, "Se esperaba el nombre del programa").valor
        self._consumir(TT.LLA_IZQ, "Se esperaba '{' para abrir el programa")
        cuerpo = self._lista_sentencias({TT.LLA_DER})
        self._consumir(TT.LLA_DER, "Se esperaba '}' para cerrar el programa")
        return Programa(nombre, cuerpo, tok.linea)

    # ── lista_sent → sent* ───────────────────────────────────────────────────

    def _lista_sentencias(self, terminadores: set) -> list:
        sentencias = []
        while not self._es(TT.FIN) and self._actual().tipo not in terminadores:
            try:
                s = self._sentencia()
                if s is not None:
                    sentencias.append(s)
            except ErrorSintactico as e:
                self.errores.append(
                    f"[Error Sintáctico] Línea {e.linea}, Col {e.col}: {e}"
                )
                self._sincronizar({TT.PUNTO_COMA, TT.LLA_DER} | terminadores)
                if self._es(TT.PUNTO_COMA):
                    self._avanzar()
        return sentencias

    # ── sentencia ────────────────────────────────────────────────────────────

    def _sentencia(self):
        tok = self._actual()
        t   = tok.tipo

        if t in TIPOS:
            return self._declaracion()
        if t == TT.ID:
            return self._asignacion()
        if t == TT.IMPRIMIR:
            return self._sent_imprimir()
        if t == TT.LEER:
            return self._sent_leer()
        if t == TT.SI:
            return self._sent_si()
        if t == TT.MIENTRAS:
            return self._sent_mientras()
        if t == TT.HACER:
            return self._sent_hacer()
        if t == TT.PARA:
            return self._sent_para()
        if t == TT.SEGUN:
            return self._sent_segun()
        if t == TT.ROMPER:
            self._avanzar()
            self._consumir(TT.PUNTO_COMA, "Se esperaba ';' después de 'romper'")
            return None   # 'romper' se maneja en el contexto de segun
        raise ErrorSintactico(
            f"Sentencia no reconocida: '{tok.valor}'", tok.linea, tok.columna
        )

    # ── declaracion → tipo ID ('=' expr)? ';' ────────────────────────────────

    def _declaracion(self) -> Declaracion:
        tok_tipo = self._avanzar()
        tipo     = tok_tipo.valor
        nombre   = self._consumir(TT.ID, f"Se esperaba identificador después de '{tipo}'").valor
        inicio   = None
        if self._es(TT.ASIGNAR):
            self._avanzar()
            inicio = self._expresion()
        self._consumir(TT.PUNTO_COMA,
                       f"Se esperaba ';' al final de la declaración de '{nombre}'")
        return Declaracion(tipo, nombre, inicio, tok_tipo.linea)

    # ── asignacion → ID '=' expr ';' ─────────────────────────────────────────

    def _asignacion(self) -> Asignacion:
        tok    = self._consumir(TT.ID)
        nombre = tok.valor
        self._consumir(TT.ASIGNAR, f"Se esperaba '=' después de '{nombre}'")
        expr = self._expresion()
        self._consumir(TT.PUNTO_COMA,
                       f"Se esperaba ';' al final de la asignación de '{nombre}'")
        return Asignacion(nombre, expr, tok.linea)

    # ── sent_imprimir → 'imprimir' '(' expr ')' ';' ─────────────────────────

    def _sent_imprimir(self) -> SentImprimir:
        tok = self._consumir(TT.IMPRIMIR)
        self._consumir(TT.PAR_IZQ, "Se esperaba '(' después de 'imprimir'")
        expr = self._expresion()
        self._consumir(TT.PAR_DER, "Se esperaba ')' en 'imprimir'")
        self._consumir(TT.PUNTO_COMA, "Se esperaba ';' después de 'imprimir'")
        return SentImprimir(expr, tok.linea)

    # ── sent_leer → 'leer' '(' ID ')' ';' ───────────────────────────────────

    def _sent_leer(self) -> SentLeer:
        tok    = self._consumir(TT.LEER)
        self._consumir(TT.PAR_IZQ, "Se esperaba '(' después de 'leer'")
        nombre = self._consumir(TT.ID, "Se esperaba identificador en 'leer'").valor
        self._consumir(TT.PAR_DER, "Se esperaba ')' en 'leer'")
        self._consumir(TT.PUNTO_COMA, "Se esperaba ';' después de 'leer'")
        return SentLeer(nombre, tok.linea)

    # ── sent_si → 'si' '(' expr ')' '{' lista '}' ('sino' '{' lista '}')? ───

    def _sent_si(self) -> SentSi:
        tok = self._consumir(TT.SI)
        self._consumir(TT.PAR_IZQ, "Se esperaba '(' después de 'si'")
        cond = self._expresion()
        self._consumir(TT.PAR_DER, "Se esperaba ')' en 'si'")
        self._consumir(TT.LLA_IZQ, "Se esperaba '{' en 'si'")
        cuerpo_si = self._lista_sentencias({TT.LLA_DER})
        self._consumir(TT.LLA_DER, "Se esperaba '}' en 'si'")
        cuerpo_sino = []
        if self._es(TT.SINO):
            self._avanzar()
            self._consumir(TT.LLA_IZQ, "Se esperaba '{' después de 'sino'")
            cuerpo_sino = self._lista_sentencias({TT.LLA_DER})
            self._consumir(TT.LLA_DER, "Se esperaba '}' en 'sino'")
        return SentSi(cond, cuerpo_si, cuerpo_sino, tok.linea)

    # ── sent_mientras → 'mientras' '(' expr ')' '{' lista '}' ──────────────

    def _sent_mientras(self) -> SentMientras:
        tok = self._consumir(TT.MIENTRAS)
        self._consumir(TT.PAR_IZQ, "Se esperaba '(' después de 'mientras'")
        cond = self._expresion()
        self._consumir(TT.PAR_DER, "Se esperaba ')' en 'mientras'")
        self._consumir(TT.LLA_IZQ, "Se esperaba '{' en 'mientras'")
        cuerpo = self._lista_sentencias({TT.LLA_DER})
        self._consumir(TT.LLA_DER, "Se esperaba '}' en 'mientras'")
        return SentMientras(cond, cuerpo, tok.linea)

    # ── sent_hacer → 'hacer' '{' lista '}' 'mientras' '(' expr ')' ';' ──────

    def _sent_hacer(self) -> SentHacer:
        tok = self._consumir(TT.HACER)
        self._consumir(TT.LLA_IZQ, "Se esperaba '{' después de 'hacer'")
        cuerpo = self._lista_sentencias({TT.LLA_DER})
        self._consumir(TT.LLA_DER, "Se esperaba '}' en 'hacer'")
        self._consumir(TT.MIENTRAS, "Se esperaba 'mientras' después del bloque 'hacer'")
        self._consumir(TT.PAR_IZQ, "Se esperaba '(' en 'hacer-mientras'")
        cond = self._expresion()
        self._consumir(TT.PAR_DER, "Se esperaba ')' en 'hacer-mientras'")
        self._consumir(TT.PUNTO_COMA, "Se esperaba ';' al final de 'hacer-mientras'")
        return SentHacer(cuerpo, cond, tok.linea)

    # ── sent_para → 'para' '(' inicio_para ';' expr ';' ID '=' expr ')' '{' '}' ─

    def _sent_para(self) -> SentPara:
        tok = self._consumir(TT.PARA)
        self._consumir(TT.PAR_IZQ, "Se esperaba '(' después de 'para'")

        # inicio: puede ser "tipo ID = expr" o "ID = expr"
        if self._es(*TIPOS):
            tok_tipo = self._avanzar()
            nombre   = self._consumir(TT.ID).valor
            self._consumir(TT.ASIGNAR)
            val    = self._expresion()
            inicio = Declaracion(tok_tipo.valor, nombre, val, tok_tipo.linea)
        else:
            nombre = self._consumir(TT.ID).valor
            self._consumir(TT.ASIGNAR,
                           f"Se esperaba '=' en la inicialización del 'para'")
            val    = self._expresion()
            inicio = Asignacion(nombre, val, self._actual().linea)

        self._consumir(TT.PUNTO_COMA, "Se esperaba ';' en 'para' (después del inicio)")
        cond = self._expresion()
        self._consumir(TT.PUNTO_COMA, "Se esperaba ';' en 'para' (después de la condición)")

        # actualización: ID '=' expr
        nom_upd = self._consumir(TT.ID,
                                 "Se esperaba identificador en la actualización del 'para'").valor
        self._consumir(TT.ASIGNAR)
        val_upd      = self._expresion()
        actualizacion = Asignacion(nom_upd, val_upd, self._actual().linea)

        self._consumir(TT.PAR_DER, "Se esperaba ')' en 'para'")
        self._consumir(TT.LLA_IZQ, "Se esperaba '{' en 'para'")
        cuerpo = self._lista_sentencias({TT.LLA_DER})
        self._consumir(TT.LLA_DER, "Se esperaba '}' en 'para'")
        return SentPara(inicio, cond, actualizacion, cuerpo, tok.linea)

    # ── sent_segun ───────────────────────────────────────────────────────────

    def _sent_segun(self) -> SentSegun:
        tok = self._consumir(TT.SEGUN)
        self._consumir(TT.PAR_IZQ, "Se esperaba '(' después de 'segun'")
        expr = self._expresion()
        self._consumir(TT.PAR_DER, "Se esperaba ')' en 'segun'")
        self._consumir(TT.LLA_IZQ, "Se esperaba '{' en 'segun'")

        casos      = []
        pordefecto = None

        while not self._es(TT.LLA_DER, TT.FIN):
            if self._es(TT.CASO):
                self._avanzar()
                val = self._literal_caso()
                self._consumir(TT.DOS_PUNTOS, "Se esperaba ':' después del valor en 'caso'")
                # sentencias hasta 'romper'
                cuerpo_caso = []
                while not self._es(TT.ROMPER, TT.CASO, TT.PORDEFECTO,
                                   TT.LLA_DER, TT.FIN):
                    try:
                        s = self._sentencia()
                        if s is not None:
                            cuerpo_caso.append(s)
                    except ErrorSintactico as e:
                        self.errores.append(
                            f"[Error Sintáctico] Línea {e.linea}, Col {e.col}: {e}"
                        )
                        self._sincronizar({TT.ROMPER, TT.CASO,
                                           TT.PORDEFECTO, TT.LLA_DER})
                if self._es(TT.ROMPER):
                    self._avanzar()
                    self._consumir(TT.PUNTO_COMA,
                                   "Se esperaba ';' después de 'romper'")
                casos.append((val, cuerpo_caso))

            elif self._es(TT.PORDEFECTO):
                self._avanzar()
                self._consumir(TT.DOS_PUNTOS,
                               "Se esperaba ':' después de 'pordefecto'")
                pordefecto = []
                while not self._es(TT.LLA_DER, TT.FIN):
                    try:
                        s = self._sentencia()
                        if s is not None:
                            pordefecto.append(s)
                    except ErrorSintactico as e:
                        self.errores.append(
                            f"[Error Sintáctico] Línea {e.linea}, Col {e.col}: {e}"
                        )
                        self._sincronizar({TT.LLA_DER})
            else:
                self._error(f"Se esperaba 'caso' o 'pordefecto', "
                            f"se encontró '{self._actual().valor}'")
                self._avanzar()

        self._consumir(TT.LLA_DER, "Se esperaba '}' para cerrar 'segun'")
        return SentSegun(expr, casos, pordefecto, tok.linea)

    def _literal_caso(self):
        """Lee un literal válido como valor de caso (entero, decimal o cadena)."""
        tok = self._actual()
        if tok.tipo == TT.NUM_ENTERO:
            self._avanzar()
            return LiteralEntero(tok.valor, tok.linea)
        if tok.tipo == TT.NUM_DECIMAL:
            self._avanzar()
            return LiteralDecimal(tok.valor, tok.linea)
        if tok.tipo == TT.CADENA_LIT:
            self._avanzar()
            return LiteralCadena(tok.valor, tok.linea)
        raise ErrorSintactico(
            f"Se esperaba un literal en 'caso', se encontró '{tok.valor}'",
            tok.linea, tok.columna
        )

    # =========================================================================
    # Expresiones (precedencia de operadores)
    # =========================================================================

    def _expresion(self):
        return self._expr_o()

    # ── expr_o → expr_y ('||' expr_y)* ──────────────────────────────────────

    def _expr_o(self):
        izq = self._expr_y()
        while self._es(TT.O):
            op  = self._avanzar()
            der = self._expr_y()
            izq = OpBinario('||', izq, der, op.linea)
        return izq

    # ── expr_y → expr_igualdad ('&&' expr_igualdad)* ────────────────────────

    def _expr_y(self):
        izq = self._expr_igualdad()
        while self._es(TT.Y):
            op  = self._avanzar()
            der = self._expr_igualdad()
            izq = OpBinario('&&', izq, der, op.linea)
        return izq

    # ── expr_igualdad → expr_rel (('=='|'!=') expr_rel)* ────────────────────

    def _expr_igualdad(self):
        izq = self._expr_relacional()
        while self._es(TT.IGUAL, TT.DIFERENTE):
            op  = self._avanzar()
            der = self._expr_relacional()
            izq = OpBinario(op.valor, izq, der, op.linea)
        return izq

    # ── expr_relacional → expr_aditiva (('<'|'>'|'<='|'>=') expr_aditiva)* ──

    def _expr_relacional(self):
        izq = self._expr_aditiva()
        while self._es(TT.MENOR, TT.MAYOR, TT.MENOR_IGUAL, TT.MAYOR_IGUAL):
            op  = self._avanzar()
            der = self._expr_aditiva()
            izq = OpBinario(op.valor, izq, der, op.linea)
        return izq

    # ── expr_aditiva → expr_mult (('+' | '-') expr_mult)* ───────────────────

    def _expr_aditiva(self):
        izq = self._expr_mult()
        while self._es(TT.MAS, TT.MENOS):
            op  = self._avanzar()
            der = self._expr_mult()
            izq = OpBinario(op.valor, izq, der, op.linea)
        return izq

    # ── expr_mult → expr_unaria (('*' | '/' | '%') expr_unaria)* ────────────

    def _expr_mult(self):
        izq = self._expr_unaria()
        while self._es(TT.POR, TT.ENTRE, TT.MODULO):
            op  = self._avanzar()
            der = self._expr_unaria()
            izq = OpBinario(op.valor, izq, der, op.linea)
        return izq

    # ── expr_unaria → ('!' | '-') expr_unaria | primaria ────────────────────

    def _expr_unaria(self):
        if self._es(TT.NO):
            op = self._avanzar()
            return OpUnario('!', self._expr_unaria(), op.linea)
        if self._es(TT.MENOS):
            op = self._avanzar()
            return OpUnario('-', self._expr_unaria(), op.linea)
        return self._primaria()

    # ── primaria ─────────────────────────────────────────────────────────────

    def _primaria(self):
        tok = self._actual()

        if tok.tipo == TT.NUM_ENTERO:
            self._avanzar()
            return LiteralEntero(tok.valor, tok.linea)

        if tok.tipo == TT.NUM_DECIMAL:
            self._avanzar()
            return LiteralDecimal(tok.valor, tok.linea)

        if tok.tipo == TT.CADENA_LIT:
            self._avanzar()
            return LiteralCadena(tok.valor, tok.linea)

        if tok.tipo == TT.VERDADERO:
            self._avanzar()
            return LiteralBool(True, tok.linea)

        if tok.tipo == TT.FALSO:
            self._avanzar()
            return LiteralBool(False, tok.linea)

        if tok.tipo == TT.ID:
            self._avanzar()
            return Variable(tok.valor, tok.linea)

        if tok.tipo == TT.PAR_IZQ:
            self._avanzar()
            expr = self._expresion()
            self._consumir(TT.PAR_DER, "Se esperaba ')' cerrando la expresión")
            return expr

        raise ErrorSintactico(
            f"Expresión no reconocida: '{tok.valor}' ({tok.tipo.name})",
            tok.linea, tok.columna
        )

    # =========================================================================
    # Utilidades de visualización del árbol
    # =========================================================================

    def imprimir_arbol(self, nodo=None, prefijo="", es_ultimo=True, raiz=True):
        """Imprime el AST con formato de árbol ASCII."""
        if nodo is None:
            return

        conector = "" if raiz else ("└── " if es_ultimo else "├── ")
        etiqueta = self._etiqueta(nodo)
        print(prefijo + conector + etiqueta)

        hijos    = self._hijos(nodo)
        nuevo_pf = prefijo + ("    " if es_ultimo or raiz else "│   ")

        for i, hijo in enumerate(hijos):
            self.imprimir_arbol(hijo, nuevo_pf, i == len(hijos) - 1, raiz=False)

    def _etiqueta(self, nodo) -> str:
        """Devuelve la etiqueta legible de un nodo."""
        from ast_nodes import (
            Programa, Declaracion, Asignacion,
            OpBinario, OpUnario,
            LiteralEntero, LiteralDecimal, LiteralCadena, LiteralBool, Variable,
            SentImprimir, SentLeer,
            SentSi, SentMientras, SentHacer, SentPara, SentSegun,
        )
        if isinstance(nodo, Programa):
            return f"[PROGRAMA] {nodo.nombre}"
        if isinstance(nodo, Declaracion):
            return f"[DECL] {nodo.tipo} {nodo.nombre}"
        if isinstance(nodo, Asignacion):
            return f"[ASIGN] {nodo.nombre} ="
        if isinstance(nodo, OpBinario):
            return f"[OP] '{nodo.op}'"
        if isinstance(nodo, OpUnario):
            return f"[OP_UNARIO] '{nodo.op}'"
        if isinstance(nodo, LiteralEntero):
            return f"[ENT] {nodo.valor}"
        if isinstance(nodo, LiteralDecimal):
            return f"[DEC] {nodo.valor}"
        if isinstance(nodo, LiteralCadena):
            return f"[CAD] \"{nodo.valor}\""
        if isinstance(nodo, LiteralBool):
            return f"[BOOL] {'verdadero' if nodo.valor else 'falso'}"
        if isinstance(nodo, Variable):
            return f"[VAR] {nodo.nombre}"
        if isinstance(nodo, SentImprimir):
            return "[IMPRIMIR]"
        if isinstance(nodo, SentLeer):
            return f"[LEER] {nodo.nombre}"
        if isinstance(nodo, SentSi):
            return "[SI-SINO]"
        if isinstance(nodo, SentMientras):
            return "[MIENTRAS]"
        if isinstance(nodo, SentHacer):
            return "[HACER-MIENTRAS]"
        if isinstance(nodo, SentPara):
            return "[PARA]"
        if isinstance(nodo, SentSegun):
            return "[SEGUN]"
        if isinstance(nodo, list):
            return "[BLOQUE]"
        return f"[?] {type(nodo).__name__}"

    def _hijos(self, nodo) -> list:
        """Devuelve los hijos relevantes de un nodo para el árbol."""
        from ast_nodes import (
            Programa, Declaracion, Asignacion,
            OpBinario, OpUnario,
            LiteralEntero, LiteralDecimal, LiteralCadena, LiteralBool, Variable,
            SentImprimir, SentLeer,
            SentSi, SentMientras, SentHacer, SentPara, SentSegun,
        )
        if isinstance(nodo, Programa):
            return nodo.cuerpo
        if isinstance(nodo, Declaracion):
            return [nodo.inicio] if nodo.inicio else []
        if isinstance(nodo, Asignacion):
            return [nodo.expr]
        if isinstance(nodo, OpBinario):
            return [nodo.izq, nodo.der]
        if isinstance(nodo, OpUnario):
            return [nodo.operando]
        if isinstance(nodo, SentImprimir):
            return [nodo.expr]
        if isinstance(nodo, SentLeer):
            return []
        if isinstance(nodo, SentSi):
            hijos = [("condición", nodo.condicion)]
            bloque_si   = [("si",   nodo.cuerpo_si)]
            bloque_sino = [("sino", nodo.cuerpo_sino)] if nodo.cuerpo_sino else []
            return [nodo.condicion] + nodo.cuerpo_si + nodo.cuerpo_sino
        if isinstance(nodo, SentMientras):
            return [nodo.condicion] + nodo.cuerpo
        if isinstance(nodo, SentHacer):
            return nodo.cuerpo + [nodo.condicion]
        if isinstance(nodo, SentPara):
            return [nodo.inicio, nodo.condicion, nodo.actualizacion] + nodo.cuerpo
        if isinstance(nodo, SentSegun):
            hijos = [nodo.expr]
            for val, cuerpo in nodo.casos:
                hijos.append(val)
                hijos.extend(cuerpo)
            if nodo.pordefecto:
                hijos.extend(nodo.pordefecto)
            return hijos
        return []
