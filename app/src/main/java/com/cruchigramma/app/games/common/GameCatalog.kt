package com.cruchigramma.app.games.common

import java.time.LocalDate
import java.util.concurrent.atomic.AtomicLong

enum class GameCategory(val label: String) {
    ALL("Todos"),
    WORDS("Letras"),
    NUMBERS("Números y lógica")
}

enum class GameMode(val routeKey: String, val label: String) {
    DAILY("daily", "Diario"),
    INFINITE("infinite", "Infinito");

    companion object {
        fun fromRouteKey(raw: String?): GameMode {
            return entries.firstOrNull { it.routeKey == raw } ?: DAILY
        }
    }
}

enum class MiniGameId(
    val id: String,
    val title: String,
    val tagline: String,
    val category: GameCategory,
    val rules: List<String>
) {
    CRUCIGRAMA(
        id = "crucigrama",
        title = "Crucigrama",
        tagline = "Definiciones cruzadas en 7×7, 11×11 y 13×13",
        category = GameCategory.WORDS,
        rules = listOf(
            "Completá cada casilla cruzando pistas horizontales y verticales.",
            "Tocá dos veces una casilla o usá H/V para cambiar de dirección.",
            "Elegí entre los tableros diarios o generá partidas infinitas sin conexión."
        )
    ),
    PALABRA_OCULTA(
        id = "palabra_oculta",
        title = "Palabra oculta",
        tagline = "Descifrá la palabra de 5 letras en 6 intentos",
        category = GameCategory.WORDS,
        rules = listOf(
            "Escribí una palabra válida de 5 letras del diccionario y presioná Enviar.",
            "Verde indica letra en posición exacta; amarillo, letra presente en otro lugar; gris, ausente.",
            "Descubrí la palabra secreta antes de agotar tus 6 intentos."
        )
    ),
    PANAL_DE_LETRAS(
        id = "panal_de_letras",
        title = "Panal de letras",
        tagline = "Formá palabras con 7 letras y una central obligatoria",
        category = GameCategory.WORDS,
        rules = listOf(
            "Armá palabras de al menos 4 letras usando solo las 7 letras del panal (podés repetir letras).",
            "La letra central destacada debe aparecer siempre en cada palabra.",
            "Las palabras que usan las 7 letras (Superpack) suman +10 puntos extra."
        )
    ),
    SOPA_DE_LETRAS(
        id = "sopa_de_letras",
        title = "Sopa de letras",
        tagline = "Encontrá palabras ocultas en 8 direcciones",
        category = GameCategory.WORDS,
        rules = listOf(
            "Deslizá el dedo en línea recta (horizontal, vertical o diagonal) para marcar cada palabra.",
            "Las palabras pueden leerse al derecho o al revés.",
            "Completá toda la lista para ganar la partida."
        )
    ),
    COMBINADAS(
        id = "combinadas",
        title = "Combinadas",
        tagline = "Deslizá columnas para alinear palabras en el centro",
        category = GameCategory.WORDS,
        rules = listOf(
            "Deslizá o tocá cada columna para desplazar letras hacia arriba o abajo.",
            "Cuando el renglón central forma una palabra válida, esas letras quedan liberadas.",
            "El renglón brilla en dorado si descubrís una palabra núcleo; ganás al liberar todas las letras."
        )
    ),
    CRIPTOGRAMA(
        id = "criptograma",
        title = "Criptograma",
        tagline = "Cada número esconde una letra en una cita",
        category = GameCategory.WORDS,
        rules = listOf(
            "Cada número representa siempre la misma letra en toda la frase.",
            "Tocá una casilla y escribí la letra; se completará automáticamente donde se repita ese número.",
            "Descubrí toda la cita para completar el desafío."
        )
    ),
    NEXOS(
        id = "nexos",
        title = "Nexos",
        tagline = "Agrupá 16 palabras en 4 categorías ocultas",
        category = GameCategory.WORDS,
        rules = listOf(
            "Elegí 4 palabras que compartan una categoría en común y presioná Enviar.",
            "Tenés 4 vidas: si fallás un grupo perdés una vida.",
            "Resolvé los 4 grupos temáticos para ganar."
        )
    ),
    ENTRE_LETRAS(
        id = "entre_letras",
        title = "Entre letras",
        tagline = "Uní palabras temáticas y el Tema eje en el tablero",
        category = GameCategory.WORDS,
        rules = listOf(
            "Deslizá por letras contiguas (en 8 direcciones) para encontrar palabras ocultas del tema.",
            "Cada palabra temática queda marcada en azul; el Tema eje cruza de borde a borde en dorado.",
            "Las palabras válidas que no son del tema cargan el botón de Pista."
        )
    ),
    EL_TELAR(
        id = "el_telar",
        title = "El telar",
        tagline = "Entrelazá fragmentos para reconstruir el tablero",
        category = GameCategory.WORDS,
        rules = listOf(
            "Seleccioná un bloque de letras en la bandeja y tocá su casilla inicial en el esquema.",
            "Los bloques deben encajar horizontalmente formando palabras válidas en todo el tejido.",
            "Podés tocar una casilla ocupada para devolver su bloque a la bandeja."
        )
    ),
    SUDOKU(
        id = "sudoku",
        title = "Sudoku",
        tagline = "Completá la grilla de 9×9 del 1 al 9 sin repetir",
        category = GameCategory.NUMBERS,
        rules = listOf(
            "Colocá números del 1 al 9 sin repetir en ninguna fila, columna ni bloque de 3×3.",
            "Activá Notas (Lápiz) para anotar candidatos en casillas vacías.",
            "Cada tablero tiene solución única verificada."
        )
    ),
    CUADRAMENTE(
        id = "cuadramente",
        title = "Cuadramente",
        tagline = "Dividí el tablero en rectángulos según cada número",
        category = GameCategory.NUMBERS,
        rules = listOf(
            "Arrastrá sobre la grilla para trazar rectángulos que cubran todo el tablero sin superponerse.",
            "Cada rectángulo debe encerrar exactamente un número igual a su cantidad de casillas.",
            "Tocá cualquier rectángulo dibujado para borrarlo y probar otra partición."
        )
    ),
    NUNCA_CUATRO(
        id = "nunca_cuatro",
        title = "Nunca cuatro",
        tagline = "Alterná × y ○ sin juntar cuatro iguales seguidos",
        category = GameCategory.NUMBERS,
        rules = listOf(
            "Tocá una casilla libre para alternar entre ×, ○ y vacío.",
            "Nunca pueden quedar cuatro símbolos iguales consecutivos en fila, columna ni diagonal.",
            "Completá todo el tablero sin errores para ganar."
        )
    ),
    MENTE_MAESTRA(
        id = "mente_maestra",
        title = "Mente maestra",
        tagline = "Descifrá el código secreto de 4 colores y dígitos",
        category = GameCategory.NUMBERS,
        rules = listOf(
            "Armá una secuencia de 4 dígitos (del 1 al 6) y presioná Probar.",
            "El indicador sólido muestra cuántos están en lugar exacto; el contorno indica presentes en otro lugar.",
            "Descubrí el código oculto en 8 intentos o menos."
        )
    ),
    CIRCUITOS(
        id = "circuitos",
        title = "Circuitos",
        tagline = "Conectá pares de nodos cubriendo todo el tablero",
        category = GameCategory.NUMBERS,
        rules = listOf(
            "Arrastrá desde cada número hasta su par del mismo color con trazos horizontales o verticales.",
            "Los circuitos no pueden cruzarse ni salirse de la grilla.",
            "Para ganar debés conectar todos los pares y llenar el 100 % de las casillas."
        )
    );

    companion object {
        fun fromId(raw: String?): MiniGameId? = entries.firstOrNull { it.id == raw }
    }
}

private val infiniteSeedCounter = AtomicLong(1L)

fun dailySeedFor(gameId: MiniGameId, date: LocalDate = LocalDate.now()): Long {
    return date.toEpochDay() * 1_000_003L + (gameId.ordinal + 17L) * 9_721L
}

fun infiniteSeed(): Long {
    val seq = infiniteSeedCounter.getAndIncrement() * -7046029254386353131L
    return System.nanoTime() xor (System.currentTimeMillis() * 31L) xor seq
}
