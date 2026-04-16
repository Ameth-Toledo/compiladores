# =============================================================================
#  semantic.py — Analizador Semántico
#  Universidad Politécnica de Chiapas
# =============================================================================

from ast_nodes import (
    Programa, Declaracion, Asignacion,
    OpBinario, OpUnario,
    LiteralEntero, LiteralDecimal, LiteralCadena, LiteralBool, Variable,
    SentImprimir, SentLeer,
    SentSi, SentMientras, SentHacer, SentPara, SentSegun,
)


# Tipos del lenguaje
T_ENTERO   = 'entero'
T_DECIMAL  = 'decimal'
T_CADENA   = 'cadena'
T_BOOLEANO = 'booleano'
T_ERROR    = 'error'   # tipo especial para propagar errores


# =============================================================================
class TablaSimbolos:
    """
    Tabla de símbolos con soporte para alcances (scopes) anidados.
    Cada scope es un diccionario nombre → {tipo, valor, linea}
    """

    def __init__(self):
        self._pilas = [{}]   # pila de scopes; el último es el más interno

    def entrar_scope(self):
        self._pilas.append({})

    def salir_scope(self):
        if len(self._pilas) > 1:
            self._pilas.pop()

    def declarar(self, nombre: str, tipo: str, linea: int = 0):
        """Declara la variable en el scope actual."""
        self._pilas[-1][nombre] = {'tipo': tipo, 'valor': None, 'linea': linea}

    def buscar(self, nombre: str):
        """Busca la variable desde el scope más interno hacia el más externo."""
        for scope in reversed(self._pilas):
            if nombre in scope:
                return scope[nombre]
        return None

    def esta_declarada(self, nombre: str) -> bool:
        return self.buscar(nombre) is not None

    def tipo_de(self, nombre: str):
        info = self.buscar(nombre)
        return info['tipo'] if info else T_ERROR

    def imprimir(self):
        sep = "+" + "-"*20 + "+" + "-"*12 + "+" + "-"*8 + "+"
        print(sep)
        print(f"| {'Identificador':<18} | {'Tipo':<10} | {'Línea':<6} |")
        print(sep)
        vistos = set()
        for scope in self._pilas:
            for nombre, info in scope.items():
                if nombre not in vistos:
                    print(f"| {nombre:<18} | {info['tipo']:<10} | {info['linea']:<6} |")
                    vistos.add(nombre)
        print(sep)


# =============================================================================
class AnalizadorSemantico:
    """
    Recorre el AST verificando:
      - Variables declaradas antes de uso
      - Compatibilidad de tipos en asignaciones y expresiones
      - Condiciones de tipo booleano en si/mientras/hacer/para
    """

    def __init__(self):
        self.tabla   = TablaSimbolos()
        self.errores = []
        self.avisos  = []

    # ── Reporte de problemas ──────────────────────────────────────────────────

    def _error(self, msg: str, linea: int = 0):
        self.errores.append(f"[Error Semántico] Línea {linea}: {msg}")

    def _aviso(self, msg: str, linea: int = 0):
        self.avisos.append(f"[Aviso Semántico] Línea {linea}: {msg}")

    # ── Entrada principal ─────────────────────────────────────────────────────

    def analizar(self, programa: Programa):
        if programa is None:
            return
        self._sentencias(programa.cuerpo)

    # ── Sentencias ────────────────────────────────────────────────────────────

    def _sentencias(self, lista: list):
        for s in lista:
            self._sentencia(s)

    def _sentencia(self, nodo):
        if isinstance(nodo, Declaracion):
            self._declaracion(nodo)
        elif isinstance(nodo, Asignacion):
            self._asignacion(nodo)
        elif isinstance(nodo, SentImprimir):
            self._expr_tipo(nodo.expr)
        elif isinstance(nodo, SentLeer):
            self._sent_leer(nodo)
        elif isinstance(nodo, SentSi):
            self._sent_si(nodo)
        elif isinstance(nodo, SentMientras):
            self._sent_mientras(nodo)
        elif isinstance(nodo, SentHacer):
            self._sent_hacer(nodo)
        elif isinstance(nodo, SentPara):
            self._sent_para(nodo)
        elif isinstance(nodo, SentSegun):
            self._sent_segun(nodo)

    # ── Declaración ───────────────────────────────────────────────────────────

    def _declaracion(self, nodo: Declaracion):
        if self.tabla.esta_declarada(nodo.nombre):
            self._error(
                f"Variable '{nodo.nombre}' ya fue declarada anteriormente.",
                nodo.linea
            )
            return
        self.tabla.declarar(nodo.nombre, nodo.tipo, nodo.linea)
        if nodo.inicio is not None:
            tipo_expr = self._expr_tipo(nodo.inicio)
            self._verificar_asignacion(nodo.tipo, tipo_expr, nodo.nombre, nodo.linea)

    # ── Asignación ────────────────────────────────────────────────────────────

    def _asignacion(self, nodo: Asignacion):
        if not self.tabla.esta_declarada(nodo.nombre):
            self._error(
                f"Variable '{nodo.nombre}' usada sin declarar.", nodo.linea
            )
            return
        tipo_var  = self.tabla.tipo_de(nodo.nombre)
        tipo_expr = self._expr_tipo(nodo.expr)
        self._verificar_asignacion(tipo_var, tipo_expr, nodo.nombre, nodo.linea)

    def _verificar_asignacion(self, tipo_dest: str, tipo_orig: str,
                               nombre: str, linea: int):
        if tipo_orig == T_ERROR:
            return
        if tipo_dest == tipo_orig:
            return
        # Conversión implícita: entero → decimal
        if tipo_dest == T_DECIMAL and tipo_orig == T_ENTERO:
            self._aviso(
                f"Conversión implícita de '{T_ENTERO}' a '{T_DECIMAL}' "
                f"en la asignación de '{nombre}'.", linea
            )
            return
        # Concatenación: cadena + cualquier cosa
        if tipo_dest == T_CADENA:
            self._aviso(
                f"Valor de tipo '{tipo_orig}' se convertirá a cadena "
                f"en la asignación de '{nombre}'.", linea
            )
            return
        self._error(
            f"Tipos incompatibles en asignación de '{nombre}': "
            f"se esperaba '{tipo_dest}', se obtuvo '{tipo_orig}'.", linea
        )

    # ── Leer ─────────────────────────────────────────────────────────────────

    def _sent_leer(self, nodo: SentLeer):
        if not self.tabla.esta_declarada(nodo.nombre):
            self._error(
                f"Variable '{nodo.nombre}' usada sin declarar en 'leer'.",
                nodo.linea
            )

    # ── Sentencias de control ─────────────────────────────────────────────────

    def _sent_si(self, nodo: SentSi):
        tipo_cond = self._expr_tipo(nodo.condicion)
        if tipo_cond not in (T_BOOLEANO, T_ERROR):
            self._error(
                f"La condición de 'si' debe ser de tipo booleano, "
                f"se obtuvo '{tipo_cond}'.", nodo.linea
            )
        self.tabla.entrar_scope()
        self._sentencias(nodo.cuerpo_si)
        self.tabla.salir_scope()
        if nodo.cuerpo_sino:
            self.tabla.entrar_scope()
            self._sentencias(nodo.cuerpo_sino)
            self.tabla.salir_scope()

    def _sent_mientras(self, nodo: SentMientras):
        tipo_cond = self._expr_tipo(nodo.condicion)
        if tipo_cond not in (T_BOOLEANO, T_ERROR):
            self._error(
                f"La condición de 'mientras' debe ser de tipo booleano, "
                f"se obtuvo '{tipo_cond}'.", nodo.linea
            )
        self.tabla.entrar_scope()
        self._sentencias(nodo.cuerpo)
        self.tabla.salir_scope()

    def _sent_hacer(self, nodo: SentHacer):
        self.tabla.entrar_scope()
        self._sentencias(nodo.cuerpo)
        self.tabla.salir_scope()
        tipo_cond = self._expr_tipo(nodo.condicion)
        if tipo_cond not in (T_BOOLEANO, T_ERROR):
            self._error(
                f"La condición de 'hacer-mientras' debe ser booleana, "
                f"se obtuvo '{tipo_cond}'.", nodo.linea
            )

    def _sent_para(self, nodo: SentPara):
        self.tabla.entrar_scope()
        # inicio puede ser Declaracion o Asignacion
        if isinstance(nodo.inicio, Declaracion):
            self._declaracion(nodo.inicio)
        elif isinstance(nodo.inicio, Asignacion):
            self._asignacion(nodo.inicio)
        # condición
        tipo_cond = self._expr_tipo(nodo.condicion)
        if tipo_cond not in (T_BOOLEANO, T_ERROR):
            self._error(
                f"La condición del 'para' debe ser booleana, "
                f"se obtuvo '{tipo_cond}'.", nodo.linea
            )
        # cuerpo
        self._sentencias(nodo.cuerpo)
        # actualización
        if isinstance(nodo.actualizacion, Asignacion):
            self._asignacion(nodo.actualizacion)
        self.tabla.salir_scope()

    def _sent_segun(self, nodo: SentSegun):
        tipo_expr = self._expr_tipo(nodo.expr)
        if tipo_expr not in (T_ENTERO, T_CADENA, T_DECIMAL, T_ERROR):
            self._error(
                f"La expresión de 'segun' debe ser entera, decimal o cadena, "
                f"se obtuvo '{tipo_expr}'.", nodo.linea
            )
        for val_nodo, cuerpo in nodo.casos:
            tipo_val = self._expr_tipo(val_nodo)
            if tipo_val != tipo_expr and tipo_expr != T_ERROR:
                self._aviso(
                    f"El valor del 'caso' ({tipo_val}) difiere del tipo "
                    f"de la expresión ({tipo_expr}).", nodo.linea
                )
            self.tabla.entrar_scope()
            self._sentencias(cuerpo)
            self.tabla.salir_scope()
        if nodo.pordefecto:
            self.tabla.entrar_scope()
            self._sentencias(nodo.pordefecto)
            self.tabla.salir_scope()

    # ── Tipo de expresión ─────────────────────────────────────────────────────

    def _expr_tipo(self, nodo) -> str:
        """Devuelve el tipo del nodo de expresión y reporta errores si hay."""
        if isinstance(nodo, LiteralEntero):
            return T_ENTERO
        if isinstance(nodo, LiteralDecimal):
            return T_DECIMAL
        if isinstance(nodo, LiteralCadena):
            return T_CADENA
        if isinstance(nodo, LiteralBool):
            return T_BOOLEANO

        if isinstance(nodo, Variable):
            if not self.tabla.esta_declarada(nodo.nombre):
                self._error(
                    f"Variable '{nodo.nombre}' usada sin declarar.", nodo.linea
                )
                return T_ERROR
            return self.tabla.tipo_de(nodo.nombre)

        if isinstance(nodo, OpUnario):
            tipo_op = self._expr_tipo(nodo.operando)
            if nodo.op == '-':
                if tipo_op in (T_ENTERO, T_DECIMAL):
                    return tipo_op
                if tipo_op != T_ERROR:
                    self._error(
                        f"Operador '-' no aplicable al tipo '{tipo_op}'.",
                        nodo.linea
                    )
                return T_ERROR
            if nodo.op == '!':
                if tipo_op == T_BOOLEANO:
                    return T_BOOLEANO
                if tipo_op != T_ERROR:
                    self._error(
                        f"Operador '!' solo aplica a tipo booleano, "
                        f"se obtuvo '{tipo_op}'.", nodo.linea
                    )
                return T_ERROR

        if isinstance(nodo, OpBinario):
            return self._tipo_binario(nodo)

        self._error(f"Expresión desconocida: {type(nodo).__name__}")
        return T_ERROR

    def _tipo_binario(self, nodo: OpBinario) -> str:
        t_izq = self._expr_tipo(nodo.izq)
        t_der = self._expr_tipo(nodo.der)
        op    = nodo.op

        if t_izq == T_ERROR or t_der == T_ERROR:
            return T_ERROR

        # ── Operadores lógicos ────────────────────────────────────────────────
        if op in ('&&', '||'):
            if t_izq == T_BOOLEANO and t_der == T_BOOLEANO:
                return T_BOOLEANO
            self._error(
                f"Operador '{op}' requiere operandos booleanos, "
                f"se obtuvo '{t_izq}' y '{t_der}'.", nodo.linea
            )
            return T_ERROR

        # ── Operadores relacionales ───────────────────────────────────────────
        if op in ('==', '!=', '<', '>', '<=', '>='):
            pares_validos = {
                (T_ENTERO, T_ENTERO), (T_DECIMAL, T_DECIMAL),
                (T_ENTERO, T_DECIMAL), (T_DECIMAL, T_ENTERO),
                (T_CADENA, T_CADENA), (T_BOOLEANO, T_BOOLEANO),
            }
            if (t_izq, t_der) in pares_validos:
                return T_BOOLEANO
            self._error(
                f"Operador '{op}' no válido entre '{t_izq}' y '{t_der}'.",
                nodo.linea
            )
            return T_ERROR

        # ── Concatenación de cadenas con '+' ──────────────────────────────────
        if op == '+':
            if t_izq == T_CADENA:
                return T_CADENA   # cadena + cualquier cosa → cadena
            if t_der == T_CADENA:
                return T_CADENA

        # ── Operadores aritméticos ────────────────────────────────────────────
        if op in ('+', '-', '*', '/', '%'):
            if t_izq in (T_ENTERO, T_DECIMAL) and t_der in (T_ENTERO, T_DECIMAL):
                return T_DECIMAL if T_DECIMAL in (t_izq, t_der) else T_ENTERO
            self._error(
                f"Operador '{op}' no válido entre '{t_izq}' y '{t_der}'.",
                nodo.linea
            )
            return T_ERROR

        self._error(f"Operador desconocido: '{op}'.", nodo.linea)
        return T_ERROR
