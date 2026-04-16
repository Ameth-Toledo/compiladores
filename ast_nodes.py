# =============================================================================
#  ast_nodes.py — Nodos del Árbol Sintáctico Abstracto (ASA/AST)
#  Universidad Politécnica de Chiapas
# =============================================================================


class Nodo:
    """Clase base para todos los nodos del AST."""
    pass


# ── Programa ──────────────────────────────────────────────────────────────────

class Programa(Nodo):
    def __init__(self, nombre: str, cuerpo: list, linea: int = 0):
        self.nombre = nombre
        self.cuerpo = cuerpo    # lista de sentencias
        self.linea  = linea

    def __repr__(self):
        return f"Programa({self.nombre!r})"


# ── Declaraciones y asignaciones ─────────────────────────────────────────────

class Declaracion(Nodo):
    """Declaración de variable: tipo id [= expr];"""
    def __init__(self, tipo: str, nombre: str, inicio=None, linea: int = 0):
        self.tipo   = tipo     # 'entero', 'decimal', 'cadena', 'booleano'
        self.nombre = nombre
        self.inicio = inicio   # expresión de inicialización (puede ser None)
        self.linea  = linea

    def __repr__(self):
        return f"Declaracion({self.tipo} {self.nombre})"


class Asignacion(Nodo):
    """Sentencia de asignación: id = expr;"""
    def __init__(self, nombre: str, expr, linea: int = 0):
        self.nombre = nombre
        self.expr   = expr
        self.linea  = linea

    def __repr__(self):
        return f"Asignacion({self.nombre})"


# ── Expresiones ───────────────────────────────────────────────────────────────

class OpBinario(Nodo):
    """Operación binaria: expr op expr"""
    def __init__(self, op: str, izq, der, linea: int = 0):
        self.op    = op
        self.izq   = izq
        self.der   = der
        self.linea = linea

    def __repr__(self):
        return f"OpBinario({self.op!r})"


class OpUnario(Nodo):
    """Operación unaria: op expr  (e.g. -x, !b)"""
    def __init__(self, op: str, operando, linea: int = 0):
        self.op       = op
        self.operando = operando
        self.linea    = linea

    def __repr__(self):
        return f"OpUnario({self.op!r})"


class LiteralEntero(Nodo):
    def __init__(self, valor: int, linea: int = 0):
        self.valor = valor
        self.linea = linea

    def __repr__(self):
        return f"LiteralEntero({self.valor})"


class LiteralDecimal(Nodo):
    def __init__(self, valor: float, linea: int = 0):
        self.valor = valor
        self.linea = linea

    def __repr__(self):
        return f"LiteralDecimal({self.valor})"


class LiteralCadena(Nodo):
    def __init__(self, valor: str, linea: int = 0):
        self.valor = valor
        self.linea = linea

    def __repr__(self):
        return f"LiteralCadena({self.valor!r})"


class LiteralBool(Nodo):
    def __init__(self, valor: bool, linea: int = 0):
        self.valor = valor
        self.linea = linea

    def __repr__(self):
        return f"LiteralBool({self.valor})"


class Variable(Nodo):
    """Referencia a una variable: id"""
    def __init__(self, nombre: str, linea: int = 0):
        self.nombre = nombre
        self.linea  = linea

    def __repr__(self):
        return f"Variable({self.nombre!r})"


# ── E/S ───────────────────────────────────────────────────────────────────────

class SentImprimir(Nodo):
    def __init__(self, expr, linea: int = 0):
        self.expr  = expr
        self.linea = linea

    def __repr__(self):
        return "SentImprimir"


class SentLeer(Nodo):
    def __init__(self, nombre: str, linea: int = 0):
        self.nombre = nombre
        self.linea  = linea

    def __repr__(self):
        return f"SentLeer({self.nombre!r})"


# ── Sentencias de control ─────────────────────────────────────────────────────

class SentSi(Nodo):
    def __init__(self, condicion, cuerpo_si: list,
                 cuerpo_sino: list = None, linea: int = 0):
        self.condicion   = condicion
        self.cuerpo_si   = cuerpo_si
        self.cuerpo_sino = cuerpo_sino or []
        self.linea       = linea

    def __repr__(self):
        return "SentSi"


class SentMientras(Nodo):
    def __init__(self, condicion, cuerpo: list, linea: int = 0):
        self.condicion = condicion
        self.cuerpo    = cuerpo
        self.linea     = linea

    def __repr__(self):
        return "SentMientras"


class SentHacer(Nodo):
    def __init__(self, cuerpo: list, condicion, linea: int = 0):
        self.cuerpo    = cuerpo
        self.condicion = condicion
        self.linea     = linea

    def __repr__(self):
        return "SentHacer"


class SentPara(Nodo):
    def __init__(self, inicio, condicion, actualizacion,
                 cuerpo: list, linea: int = 0):
        self.inicio        = inicio         # Declaracion o Asignacion
        self.condicion     = condicion
        self.actualizacion = actualizacion  # Asignacion
        self.cuerpo        = cuerpo
        self.linea         = linea

    def __repr__(self):
        return "SentPara"


class SentSegun(Nodo):
    def __init__(self, expr, casos: list,
                 pordefecto: list = None, linea: int = 0):
        self.expr       = expr
        self.casos      = casos        # lista de (valor_literal, [sentencias])
        self.pordefecto = pordefecto   # lista de sentencias o None
        self.linea      = linea

    def __repr__(self):
        return "SentSegun"
