package com.cruchigramma.app.games.common

data class CryptoQuote(
    val text: String,
    val author: String
)

data class NexosCategory(
    val title: String,
    val tier: Int,
    val words: List<String>
)

data class EntreLetrasTheme(
    val themeName: String,
    val temaEje: String,
    val leftWords: List<String>,
    val rightWords: List<String>
)

object CuratedBanks {

    val CRYPTO_QUOTES: List<CryptoQuote> = listOf(
        CryptoQuote("PIENSO LUEGO EXISTO", "Rene Descartes"),
        CryptoQuote("CONOCETE A TI MISMO", "Socrates"),
        CryptoQuote("EL SABER ES PODER", "Francis Bacon"),
        CryptoQuote("LA IMAGINACION ES MAS IMPORTANTE QUE EL CONOCIMIENTO", "Albert Einstein"),
        CryptoQuote("EN UN LUGAR DE LA MANCHA DE CUYO NOMBRE NO QUIERO ACORDARME", "Miguel de Cervantes"),
        CryptoQuote("CAMINANTE NO HAY CAMINO SE HACE CAMINO AL ANDAR", "Antonio Machado"),
        CryptoQuote("SOLO SE QUE NO SE NADA", "Socrates"),
        CryptoQuote("EL TIEMPO ES LA SUSTANCIA DE QUE ESTOY HECHO", "Jorge Luis Borges"),
        CryptoQuote("NADA GRANDE SE HA HECHO EN EL MUNDO SIN UNA GRAN PASION", "Georg Hegel"),
        CryptoQuote("LA DUDA ES EL PRINCIPIO DE LA SABIDURIA", "Aristoteles"),
        CryptoQuote("DONDE HAY MUSICA NO PUEDE HABER COSA MALA", "Miguel de Cervantes"),
        CryptoQuote("TODO LO QUE SE PUEDE IMAGINAR ES REAL", "Pablo Picasso"),
        CryptoQuote("EL QUE LEE MUCHO Y ANDA MUCHO VE MUCHO Y SABE MUCHO", "Miguel de Cervantes"),
        CryptoQuote("LA PACIENCIA ES AMARGA PERO SU FRUTO ES DULCE", "Jean Jacques Rousseau"),
        CryptoQuote("NO HAY VIENTO FAVORABLE PARA EL QUE NO SABE DONDE VA", "Seneca"),
        CryptoQuote("APRENDER SIN REFLEXIONAR ES MALGASTAR LA ENERGIA", "Confucio"),
        CryptoQuote("CUANTO MENOS SE SABE MAS SE GRITA", "Aristoteles"),
        CryptoQuote("EL SECRETO DE SALIR ADELANTE ES EMPEZAR", "Mark Twain"),
        CryptoQuote("LA BELLEZA COMIENZA EN EL INSTANTE EN QUE DECIDES SER TU MISMO", "Coco Chanel"),
        CryptoQuote("QUIEN TIENE UN PORQUE PARA VIVIR PUEDE SOPORTAR CASI CUALQUIER COMO", "Friedrich Nietzsche"),
        CryptoQuote("LA SUERTE FAVORECE A LA MENTE PREPARADA", "Louis Pasteur"),
        CryptoQuote("LAS PALABRAS PUEDEN CAMBIAR EL MUNDO CUANDO NACEN DE LA VERDAD", "Proverbio"),
        CryptoQuote("UN VIAJE DE MIL MILLAS COMIENZA CON UN SOLO PASO", "Lao Tse"),
        CryptoQuote("NO CUENTES LOS DIAS HAZ QUE LOS DIAS CUENTEN", "Muhammad Ali"),
        CryptoQuote("LA CREATIVIDAD ES LA INTELIGENCIA DIVIRTIENDOSE", "Albert Einstein"),
        CryptoQuote("QUIEN LEE VIVE MIL VIDAS ANTES DE MORIR", "George Martin"),
        CryptoQuote("EL CORAJE NO ES LA AUSENCIA DE MIEDO SINO EL TRIUNFO SOBRE EL", "Nelson Mandela"),
        CryptoQuote("LO ESENCIAL ES INVISIBLE A LOS OJOS", "Antoine de Saint Exupery"),
        CryptoQuote("CUANTO MAS GRANDE ES LA DIFICULTAD MAYOR ES LA GLORIA", "Ciceron"),
        CryptoQuote("NO CONFUNDAS EL MOVIMIENTO CON LA ACCION", "Ernest Hemingway"),
        CryptoQuote("LA SENCILLEZ ES LA MAXIMA SOFISTICACION", "Leonardo da Vinci"),
        CryptoQuote("EL OPTIMISMO ES LA FE QUE CONDUCE AL LOGRO", "Helen Keller"),
        CryptoQuote("LA VIDA SE ENCOGE O SE EXPANDE EN PROPORCION AL CORAJE", "Anais Nin"),
        CryptoQuote("MEDIR LA INTELIGENCIA POR LA CAPACIDAD DE CAMBIAR", "Albert Einstein"),
        CryptoQuote("EL EXITO ES LA SUMA DE PEQUENOS ESFUERZOS REPETIDOS", "Robert Collier"),
        CryptoQuote("NO IMPORTA CUAN DESPACIO VAYAS MIENTRAS NO TE DETENGAS", "Confucio"),
        CryptoQuote("LA LECTURA ES A LA MENTE LO QUE EL EJERCICIO AL CUERPO", "Joseph Addison"),
        CryptoQuote("EL FUTURO PERTENECE A QUIENES CREEN EN LA BELLEZA DE SUS SUENOS", "Eleanor Roosevelt"),
        CryptoQuote("HAZ DE CADA DIA TU OBRA MAESTRA", "John Wooden"),
        CryptoQuote("EL SILENCIO ES EL MEJOR AMIGO QUE JAMAS TRAICIONA", "Confucio"),
        CryptoQuote("BUSCA LO SIMPLE Y ENCONTRARAS LA ARMONIA EN CADA DETALLE", "Proverbio"),
        CryptoQuote("DONDE REINA LA CURIOSIDAD SIEMPRE FLORECE EL DESCUBRIMIENTO", "Proverbio"),
        CryptoQuote("LOS ARBOLES MAS ALTOS CRECEN LENTAMENTE EN SILENCIO", "Proverbio"),
        CryptoQuote("LA CURIOSIDAD ES LA MECHA EN LA VELA DEL APRENDIZAJE", "William Arthur Ward"),
        CryptoQuote("CADA PROBLEMA TIENE EN SUS MANOS UN REGALO PARA TI", "Richard Bach"),
        CryptoQuote("EL INGENIO SE AFILA CUANDO LA MENTE JUEGA SIN PRISA", "Proverbio"),
        CryptoQuote("NUNCA ES TARDE PARA SER LO QUE PODRIAS HABER SIDO", "George Eliot"),
        CryptoQuote("LA ALEGRIA COMPARTIDA ES DOBLE ALEGRIA", "Proverbio"),
        CryptoQuote("LOS PEQUENOS DETALLES FORMAN LAS GRANDES OBRAS", "Miguel Angel"),
        CryptoQuote("CON CALMA Y PACIENCIA TODA PIEZA ENCUENTRA SU LUGAR", "Proverbio"),
        CryptoQuote("MIRA CON ATENCION Y LO INVISIBLE SE VOLVERA EVIDENTE", "Proverbio"),
        CryptoQuote("LA CLARIDAD ES LA CORTESIA DEL FILOSOFO", "Jose Ortega y Gasset")
    )

    val NEXOS_CATEGORIES: List<NexosCategory> = listOf(
        // Tier 0 (más directas)
        NexosCategory("Planetas del sistema solar", 0, listOf("MERCURIO", "VENUS", "MARTE", "SATURNO")),
        NexosCategory("Colores primarios y secundarios", 0, listOf("ROJO", "AZUL", "VERDE", "VIOLETA")),
        NexosCategory("Estaciones del año", 0, listOf("VERANO", "OTOÑO", "INVIERNO", "PRIMAVERA")),
        NexosCategory("Instrumentos de cuerda", 0, listOf("GUITARRA", "VIOLIN", "ARPA", "CHELO")),
        NexosCategory("Frutas cítricas", 0, listOf("LIMON", "NARANJA", "POMELO", "MANDARINA")),
        NexosCategory("Metales preciosos y comunes", 0, listOf("ORO", "PLATA", "COBRE", "HIERRO")),
        NexosCategory("Días festivos de calendario", 0, listOf("LUNES", "MARTES", "JUEVES", "SABADO")),
        NexosCategory("Puntos cardinales", 0, listOf("NORTE", "SUR", "ESTE", "OESTE")),
        NexosCategory("Partes de una flor", 0, listOf("PETALO", "TALLO", "POLEN", "RAIZ")),
        NexosCategory("Deportes con raqueta", 0, listOf("TENIS", "PADEL", "SQUASH", "BADMINTON")),
        NexosCategory("Monedas del mundo", 0, listOf("EURO", "DOLAR", "YEN", "LIBRA")),
        NexosCategory("Tipos de café", 0, listOf("ESPRESSO", "CORTADO", "LATTE", "MOCACCINO")),
        NexosCategory("Piezas de ajedrez", 0, listOf("ALFIL", "TORRE", "CABALLO", "PEON")),
        NexosCategory("Sentidos humanos", 0, listOf("VISTA", "OIDO", "OLFATO", "TACTO")),
        NexosCategory("Océanos de la Tierra", 0, listOf("PACIFICO", "ATLANTICO", "INDICO", "ARTICO")),

        // Tier 1 (temáticas)
        NexosCategory("Gases nobles", 1, listOf("HELIO", "NEON", "ARGON", "XENON")),
        NexosCategory("Capitales europeas", 1, listOf("MADRID", "LISBOA", "PRAGA", "VIENA")),
        NexosCategory("Huesos del cuerpo", 1, listOf("FEMUR", "TIBIA", "RADIO", "CUBITO")),
        NexosCategory("Géneros literarios", 1, listOf("NOVELA", "CUENTO", "ENSAYO", "POESIA")),
        NexosCategory("Quesos clásicos", 1, listOf("BRIE", "GOUDA", "CHEDDAR", "ROQUEFORT")),
        NexosCategory("Árboles frutales o de bosque", 1, listOf("ROBLE", "ALAMO", "SAUCE", "CEDRO")),
        NexosCategory("Signos de puntuación", 1, listOf("COMA", "GUION", "PUNTO", "DIERESIS")),
        NexosCategory("Vientos y fenómenos", 1, listOf("BRISA", "CICLON", "RAFAGA", "MONZON")),
        NexosCategory("Utensilios de cocina", 1, listOf("SARTEN", "COLADOR", "BATIDOR", "CUCHARON")),
        NexosCategory("Formas geométricas", 1, listOf("ROMBO", "PRISMA", "ELIPSE", "TRAPECIO")),
        NexosCategory("Bailes del mundo", 1, listOf("VALS", "SALSA", "FLAMENCO", "SAMBA")),
        NexosCategory("Aves rapaces", 1, listOf("AGUILA", "HALCON", "BUHO", "LECHUZA")),
        NexosCategory("Piedras semipreciosas", 1, listOf("JADE", "OPALO", "CUARZO", "AMATISTA")),
        NexosCategory("Herramientas de taller", 1, listOf("MARTILLO", "TENAZA", "ESCUADRA", "FORMON")),
        NexosCategory("Pastas italianas", 1, listOf("FUSILLI", "RAVIOLI", "GNOCCHI", "PENNE")),

        // Tier 2 (requieren pensar)
        NexosCategory("Partes de un libro", 2, listOf("LOMO", "PROLOGO", "SOLAPA", "INDICE")),
        NexosCategory("Elementos de un barco", 2, listOf("PROA", "POPA", "TIMON", "MASTIL")),
        NexosCategory("Palabras que riman en -AL", 2, listOf("CORAL", "CRISTAL", "PORTAL", "UMBRAL")),
        NexosCategory("Unidades de medida", 2, listOf("LITRO", "METRO", "VATIO", "AMPERIO")),
        NexosCategory("Sinónimos de rápido", 2, listOf("VELOZ", "AGIL", "RAUDO", "PRESTO")),
        NexosCategory("Ingredientes de pastelería", 2, listOf("HARINA", "VAINILLA", "CANELA", "GLASEADO")),
        NexosCategory("Tipos de nubes", 2, listOf("CIRRO", "CUMULO", "ESTRATO", "NIMBO")),
        NexosCategory("Componentes de una cámara", 2, listOf("LENTE", "VISOR", "OBTURADOR", "FLASH")),
        NexosCategory("Figuras musicales", 2, listOf("REDONDA", "BLANCA", "NEGRA", "CORCHEA")),
        NexosCategory("Picos y cordilleras", 2, listOf("ANDES", "ALPES", "HIMALAYA", "PIRINEOS")),
        NexosCategory("Especias aromáticas", 2, listOf("OREGANO", "TOMILLO", "COMINO", "AZAFRAN")),
        NexosCategory("Verbos de movimiento en el agua", 2, listOf("NADAR", "BUCEAR", "REMAR", "SURFEAR")),
        NexosCategory("Partes de una bicicleta", 2, listOf("PEDAL", "CADENA", "MANUBRIO", "SILLIN")),
        NexosCategory("Profesiones del cine", 2, listOf("GUIONISTA", "MONTADOR", "SONIDISTA", "DIRECTOR")),
        NexosCategory("Conceptos de astronomía", 2, listOf("ECLIPSE", "ORBITA", "NEBULOSA", "QUASAR")),

        // Tier 3 (asociaciones ingeniosas / juegos de palabras)
        NexosCategory("Cosas que tienen dientes", 3, listOf("PEINE", "SIERRA", "CREMALLERA", "ENGRANAJE")),
        NexosCategory("Cosas con corona", 3, listOf("DIENTE", "RELOJ", "MONARCA", "ARBOL")),
        NexosCategory("Palabras que llevan Ñ", 3, listOf("OTOÑAL", "SEÑAL", "CABAÑA", "MONTAÑA")),
        NexosCategory("Palíndromos cortos", 3, listOf("RADAR", "RECONOCER", "SALAS", "NEUQUEN")),
        NexosCategory("Cosas que se pueden romper sin tocar", 3, listOf("PROMESA", "SILENCIO", "RECORD", "HECHIZO")),
        NexosCategory("Cosas que tienen agujas", 3, listOf("BRUJULA", "PINO", "JERINGA", "TOCADO")),
        NexosCategory("Palabras que empiezan con TRI-", 3, listOf("TRIDENTE", "TRILOGIA", "TRICICLO", "TRIPODE")),
        NexosCategory("Tipos de puentes o conexiones", 3, listOf("VIADUCTO", "PASARELA", "ENLACE", "NEXOS")),
        NexosCategory("Cosas con llaves", 3, listOf("CERRADURA", "SOL", "CASCADA", "ARCO")),
        NexosCategory("Instrumentos de medición del tiempo", 3, listOf("CLEPSIDRA", "CRONOMETRO", "PENDULO", "GNOMON")),
        NexosCategory("Colores que nombran frutas", 3, listOf("CEREZA", "LIMA", "CIRUELA", "DURAZNO")),
        NexosCategory("Cosas que tienen hojas", 3, listOf("NAVAJA", "PUERTA", "CUADERNO", "LECHUGA")),
        NexosCategory("Términos de tipografía", 3, listOf("SERIFA", "CURSIVA", "SANGRIA", "VERSALITA")),
        NexosCategory("Palabras con cinco vocales", 3, listOf("MURCIELAGO", "EUCALIPTO", "ORQUIDEA", "ESTUARIO")),
        NexosCategory("Elementos con tecla", 3, listOf("ACORDEON", "MAQUINA", "TECLADO", "ORGANO"))
    )

    // Cada tema garantiza: temaEje.length == 8, sum(leftWords) == 20, sum(rightWords) == 20 (6x8 = 48 celdas)
    val ENTRE_LETRAS_THEMES: List<EntreLetrasTheme> = listOf(
        EntreLetrasTheme("Sistema solar", "PLANETAS", listOf("LUNA", "MARTE", "VENUS", "TIERRA"), listOf("SOL", "COMETA", "ORBITA", "ASTRO")),
        EntreLetrasTheme("Océanos y costa", "OCEANICO", listOf("OLAS", "ARRECIFE", "MAREA", "SAL"), listOf("CORAL", "BRISA", "PUERTO", "FARO")),
        EntreLetrasTheme("Cocina y mesa", "BANQUETE", listOf("SARTEN", "HORNO", "PLATO", "VASO"), listOf("CUCHARA", "TENEDOR", "MANTEL")),
        EntreLetrasTheme("Bosque vivo", "ARBOLEDA", listOf("ARBOL", "ROBLE", "MUSGO", "SELVA"), listOf("TRONCO", "RAIZ", "FRUTO", "HOJAS")),
        EntreLetrasTheme("Música y ritmo", "MELODIAS", listOf("PIANO", "VIOLIN", "CORO", "TONOS"), listOf("TAMBOR", "FLAUTA", "RITMO", "VOZ")),
        EntreLetrasTheme("Clima y cielo", "TORMENTA", listOf("NUBE", "LLUVIA", "VIENTO", "RAYO"), listOf("NIEVE", "BRUMA", "TRUENO", "ARCO")),
        EntreLetrasTheme("Deportes", "ATLETICO", listOf("TENIS", "FUTBOL", "GOLF", "BOXEO"), listOf("VELA", "REMO", "SALTO", "CARRERA")),
        EntreLetrasTheme("Arte y pintura", "ACUARELA", listOf("PINCEL", "LIENZO", "OLEO", "TONO"), listOf("BOCETO", "PALETA", "MUSEO", "LUZ")),
        EntreLetrasTheme("Libros y letras", "ESCRITOR", listOf("NOVELA", "POEMA", "HOJA", "TINTA"), listOf("INDICE", "VERSO", "PROSA", "TEMA")),
        EntreLetrasTheme("Viajes por el mundo", "TRAVESIA", listOf("VUELO", "TREN", "EQUIPAJE", "GPS"), listOf("HOTEL", "GUIA", "SENDERO", "RUTA")),
        EntreLetrasTheme("Aves en vuelo", "BANDADAS", listOf("AGUILA", "GARZA", "CISNE", "LORO"), listOf("PALOMA", "HALCON", "BUHO", "NIDO")),
        EntreLetrasTheme("Panadería y dulces", "PANADERO", listOf("TARTA", "CREMA", "HARINA", "MIEL"), listOf("BIZCOCHO", "DULCE", "FLAN", "PAN")),
        EntreLetrasTheme("Alta montaña", "MONTAÑAS", listOf("CUMBRE", "VALLE", "ROCA", "NIEVE"), listOf("LADERA", "CIMA", "PIEDRA", "ALUD")),
        EntreLetrasTheme("Oficios clásicos", "ARTESANO", listOf("ALBAÑIL", "HERRERO", "PINTOR"), listOf("CARTERO", "SASTRE", "TEJEDOR")),
        EntreLetrasTheme("Cuerpo humano", "ANATOMIA", listOf("CORAZON", "MANO", "PULMON", "OJO"), listOf("CEREBRO", "HUESO", "DEDO", "PIEL")),
        EntreLetrasTheme("Cine y escenario", "CINEASTA", listOf("DRAMA", "CAMARA", "ACTOR", "FOCO"), listOf("GUION", "TELON", "PLATEA", "CINE")),
        EntreLetrasTheme("Química y materia", "QUIMICOS", listOf("ATOMO", "PROTON", "CELULA", "GAS"), listOf("NEUTRON", "OXIGENO", "IMANES")),
        EntreLetrasTheme("El paso del tiempo", "MINUTERO", listOf("HORA", "SIGLO", "DECADA", "MESES"), listOf("RELOJ", "MINUTO", "EPOCA", "ALBA")),
        EntreLetrasTheme("Frutas de huerta", "FRUTALES", listOf("PERA", "NARANJA", "LIMON", "MORA"), listOf("MANZANA", "CEREZA", "HIGO", "UVA")),
        EntreLetrasTheme("Arquitectura", "CATEDRAL", listOf("PILAR", "CUPULA", "TORRE", "MURO"), listOf("VITRAL", "TECHO", "ATRIO", "ARCO")),
        EntreLetrasTheme("Jardín botánico", "BOTANICA", listOf("ROSA", "CLAVEL", "JAZMIN", "LOTO"), listOf("POLEN", "PETALO", "BROTE", "FLOR")),
        EntreLetrasTheme("Tecnología digital", "SISTEMAS", listOf("TECLA", "DATOS", "CODIGO", "NUBE"), listOf("PANTALLA", "MEMORIA", "AUDIO")),
        EntreLetrasTheme("Las estaciones", "ESTACION", listOf("OTOÑO", "VERANO", "BRISA", "FLOR"), listOf("INVIERNO", "CALOR", "FRIO", "SOL")),
        EntreLetrasTheme("Navegación", "MARINERO", listOf("TIMON", "MASTIL", "ANCLA", "PROA"), listOf("VELERO", "POPA", "BRISA", "FAROS"))
    )
}
