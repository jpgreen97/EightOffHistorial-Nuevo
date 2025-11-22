package eightoff;

import DeckOfCards.CartaInglesa;
import DeckOfCards.Mazo;
import DeckOfCards.Palo;

import java.util.*;

/**
 * EightOffGame (Logica del Juego)
 * Esta es la clase principal del 'Modelo' (la logica).
 * Contiene todas las reglas, el estado del tablero y los metodos
 * para interactuar con el juego (mover, deshacer, pista).
 */
public class EightOffGame {

    // Estado del Juego
    private List<TableauDeck> columnas;       // Las 8 columnas de juego
    private List<CartaInglesa> celdasLibres;  // Las 8 celdas libres
    private List<FoundationDeck> fundaciones; // Las 4 pilas de fundacion
    private Mazo mazo;                        // El mazo para repartir
    private HistorialJuego<EightOffGame.Movimiento> historial;     // Lista doblemente ligada para Undo/Redo
    private boolean juegoTerminado;

    /**
     * Constructor. Llama a iniciarJuego() para preparar el tablero.
     */
    public EightOffGame() {
        iniciarJuego();
    }

    /**
     * Prepara un nuevo juego.
     * Crea las listas, el mazo, y reparte las cartas.
     */
    public void iniciarJuego() {
        mazo = new Mazo(); // Mazo se baraja solo al crearse
        columnas = new ArrayList<>(8);
        celdasLibres = new ArrayList<>(8); // 8 celdas
        for (int i = 0; i < 8; i++) {
            celdasLibres.add(null); // Llena con 8 espacios vacios
        }
        fundaciones = new ArrayList<>(4);
        historial = new HistorialJuego<EightOffGame.Movimiento>(); // Inicializa la nueva estructura
        juegoTerminado = false;

        // Crea 4 fundaciones (una por palo)
        for (Palo p : Palo.values()) {
            fundaciones.add(new FoundationDeck(p));
        }

        // Crea 8 columnas vacias
        for (int i = 0; i < 8; i++) {
            columnas.add(new TableauDeck());
        }

        // Reparto de Cartas (Reglas Eight Off)

        // 48 cartas -> 8 columnas, 6 por columna
        for (int ronda = 0; ronda < 6; ronda++) {
            for (int col = 0; col < 8; col++) {
                CartaInglesa c = mazo.sacarCarta();
                if (c != null) makeUp(c); // Pone la carta boca arriba
                columnas.get(col).agregarCartaForzada(c);
            }
        }

        // 4 cartas restantes -> primeras 4 celdas libres
        for (int i = 0; i < 4; i++) {
            CartaInglesa c = mazo.sacarCarta();
            if (c != null) makeUp(c);
            celdasLibres.set(i, c);
        }
    }

    /**
     * Metodo ayudante para poner una carta boca arriba (si existe el metodo).
     */
    private static void makeUp(CartaInglesa c) {
        try { c.makeFaceUp(); } catch (Throwable ignored) { /* Ignora si no existe */ }
    }

    /**
     * Intenta mover una carta (desde celda o columna) a una fundacion.
     * @return true si el movimiento fue exitoso.
     */
    public boolean moverAFundacion(CartaInglesa carta) {
        int indiceDestino = carta.getPalo().ordinal();
        FoundationDeck destino = fundaciones.get(indiceDestino);

        //  Comprueba si esta fundacion especifica puede recibir la carta
        if (!destino.puedeRecibir(carta)) {
            return false;
        }
        //  El movimiento es legal. Busca el origen de la carta.
        TableauDeck origenColumna = buscarColumnaDe(carta);

        if (origenColumna == null) {
            // Origen es CELDA LIBRE
            int indiceOrigenCelda = celdasLibres.indexOf(carta);
            if (indiceOrigenCelda < 0) return false; // No se encontro (error)

            destino.agregarCarta(carta);
            celdasLibres.set(indiceOrigenCelda, null);
            // Guarda el movimiento con el indiceDestino CORRECTO
            historial.agregarMovimiento(new Movimiento(carta, indiceOrigenCelda, "fundacion", indiceDestino));
            return true;

        } else {
            // Origen es COLUMNA
            destino.agregarCarta(carta);
            origenColumna.eliminarUltimaCarta();
            // Guarda el movimiento con el indiceDestino CORRECTO
            historial.agregarMovimiento(new Movimiento(carta, origenColumna, "fundacion", indiceDestino));
            return true;
        }
    }

    /**
     * Intenta mover una carta (desde celda o columna) a una celda libre.
     * @return true si el movimiento fue exitoso.
     */
    public boolean moverACelda(CartaInglesa carta, int celdaIndex) {
        // Si celdaIndex es -1, busca la primera celda vacia
        if (celdaIndex < 0) {
            for (int i = 0; i < celdasLibres.size(); i++) {
                if (celdasLibres.get(i) == null)
                    return moverACelda(carta, i); // Llama de nuevo con el indice encontrado
            }
            return false; // No hay celdas vacias
        }
        if (celdaIndex >= celdasLibres.size()) return false; // Indice fuera de rango

        TableauDeck origen = buscarColumnaDe(carta);

        if (origen != null) {
            // Origen es COLUMNA
            if (celdasLibres.get(celdaIndex) != null) return false; // Celda destino no esta vacia
            celdasLibres.set(celdaIndex, carta);
            origen.eliminarUltimaCarta();
            historial.agregarMovimiento(new Movimiento(carta, origen, "celda", celdaIndex));
            return true;
        }

        // Origen es CELDA (moviendo de celda a celda)
        int idx = celdasLibres.indexOf(carta);
        if (idx >= 0){
            if (celdasLibres.get(celdaIndex) == null){ // Destino debe estar vacio
                celdasLibres.set(celdaIndex, carta);
                celdasLibres.set(idx, null); // Vacia celda origen
                historial.agregarMovimiento(new Movimiento(carta, idx, "celda", celdaIndex));
                return true;
            }
            return false;
        }
        return false;
    }

    /**
     * Intenta mover UNA SOLA carta (desde celda o columna) a una columna.
     * @return true si el movimiento fue exitoso.
     */
    public boolean moverAColumna(CartaInglesa carta, int destIndex) {
        if (destIndex < 0 || destIndex >= columnas.size()) return false;
        TableauDeck destino = columnas.get(destIndex);
        if (!destino.puedeRecibir(carta)) return false; // Comprueba regla de columna

        TableauDeck origen = buscarColumnaDe(carta);
        if (origen != null) {
            // Origen es COLUMNA
            destino.agregarCartaForzada(carta);
            origen.eliminarUltimaCarta();
            historial.agregarMovimiento(new Movimiento(carta, origen, "columna", destIndex));
            return true;
        }
        int idx = celdasLibres.indexOf(carta);
        if (idx >= 0) {
            // Origen es CELDA
            destino.agregarCartaForzada(carta);
            celdasLibres.set(idx, null);
            historial.agregarMovimiento(new Movimiento(carta, idx, "columna", destIndex));
            return true;
        }
        return false;
    }

    /**
     * Logica de pista simple. Devuelve la *primera* carta que encuentre
     * que se pueda mover a *algun* lado.
     */
    public Pista darPista() {

        //  Revisar celdas libres -> fundacion
        for (int i = 0; i < celdasLibres.size(); i++) {
            CartaInglesa c = celdasLibres.get(i);
            if (c == null) continue;
            for (FoundationDeck f : fundaciones) {
                if (f.puedeRecibir(c)) {
                    return new Pista(c, "Mueve el " + c.getValor() + " de " + c.getPalo() + " (Celda) a la fundacion.");
                }
            }
        }

        //  Revisar columnas -> fundacion
        for (int i = 0; i < columnas.size(); i++) {
            CartaInglesa c = columnas.get(i).getUltimaCarta();
            if (c == null) continue;
            for (FoundationDeck f : fundaciones) {
                if (f.puedeRecibir(c)) {
                    return new Pista(c, "Mueve el " + c.getValor() + " de " + c.getPalo() + " (Columna " + (i + 1) + ") a la fundacion.");
                }
            }
        }

        // Revisar celdas libres -> columna
        for (int i = 0; i < celdasLibres.size(); i++) {
            CartaInglesa c = celdasLibres.get(i);
            if (c == null) continue;
            for (int j = 0; j < columnas.size(); j++) {
                if (columnas.get(j).puedeRecibir(c)) {
                    return new Pista(c, "Mueve el " + c.getValor() + " de " + c.getPalo() + " (Celda) a la Columna " + (j + 1) + ".");
                }
            }
        }

        // Revisar columnas -> columna (movimiento de pila)
        for (int i = 0; i < columnas.size(); i++) {
            TableauDeck colOrigen = columnas.get(i);
            if (colOrigen.getCartas().isEmpty()) continue;

            // Detectar la pila movible
            int stackStartIndex = colOrigen.getCartas().size() - 1;
            for (int k = colOrigen.getCartas().size() - 2; k >= 0; k--) {
                CartaInglesa top = colOrigen.getCartas().get(k + 1);
                CartaInglesa bottom = colOrigen.getCartas().get(k);
                if (bottom.getPalo() == top.getPalo() && bottom.getValor() == top.getValor() + 1) {
                    stackStartIndex = k;
                } else {
                    break;
                }
            }

            // Para cada carta en esa pila valida, ver si se puede mover
            for (int k = stackStartIndex; k < colOrigen.getCartas().size(); k++) {
                List<CartaInglesa> pila = new ArrayList<>(colOrigen.getCartas().subList(k, colOrigen.getCartas().size()));
                CartaInglesa cartaDeAbajo = pila.get(0);

                // Buscar un destino
                for (int j = 0; j < columnas.size(); j++) {
                    if (i == j) continue; // Misma columna
                    TableauDeck colDestino = columnas.get(j);
                    if (colDestino.puedeRecibir(cartaDeAbajo)) {
                        String pilaStr = (pila.size() > 1) ? " la pila (" + cartaDeAbajo.getValor() + "...)" : " el " + cartaDeAbajo.getValor() + " de " + cartaDeAbajo.getPalo();
                        return new Pista(cartaDeAbajo, "Mueve" + pilaStr + " (Columna " + (i + 1) + ") a la Columna " + (j + 1) + ".");
                    }
                }
            }
        }

        if (getCeldasLibresVacias() > 0) {
            for (int i = 0; i < columnas.size(); i++) {
                TableauDeck col = columnas.get(i);

                // Solo nos interesa si hay al menos 2 cartas (una arriba, una abajo)
                if (col.getCartas().size() < 2) continue;

                CartaInglesa cartaDeArriba = col.getUltimaCarta();
                CartaInglesa cartaDeAbajo = col.getCartas().get(col.getCartas().size() - 2);

                // Ahora, comprueba si 'cartaDeAbajo' (la que se desbloquearia)
                // tiene un movimiento PRODUCTIVO (a Fundacion o Columna).
                boolean movDesbloqueado = false;

                // 1. Comprueba si 'cartaDeAbajo' puede ir a una Fundacion
                for (FoundationDeck f : fundaciones) {
                    if (f.puedeRecibir(cartaDeAbajo)) {
                        movDesbloqueado = true;
                        break;
                    }
                }

                // 2. Comprueba si 'cartaDeAbajo' puede ir a otra Columna
                if (!movDesbloqueado) {
                    for (int j = 0; j < columnas.size(); j++) {
                        if (i == j) continue; // No mover a la misma columna
                        if (columnas.get(j).puedeRecibir(cartaDeAbajo)) {
                            movDesbloqueado = true;
                            break;
                        }
                    }
                }

                if (movDesbloqueado) {
                    return new Pista(cartaDeArriba, "Mueve el " + cartaDeArriba.getValor() + " de " + cartaDeArriba.getPalo() + " (Columna " + (i + 1) + ") a una celda libre (para desbloquear el " + cartaDeAbajo.getValor() + ").");
                }
            }
        }

        return null; // No hay movimientos
    }

    /**
     * Metodo ayudante de 'darPista'. Comprueba si una carta
     * tiene algun destino legal.
     */
    private boolean hayLugarPara(CartaInglesa carta) {
        // 1. A fundacion
        for (FoundationDeck f : fundaciones) {
            if (f.puedeRecibir(carta)) return true;
        }
        // 2. A columna
        for (TableauDeck t : columnas) {
            if (t.puedeRecibir(carta)) return true;
        }
        // 3. A celda libre
        for (CartaInglesa c : celdasLibres) {
            if (c == null) return true; // Hay un slot vacio
        }
        return false;
    }

    /**
     * Metodo ayudante. Encuentra en que columna esta una carta.
     * @return El TableauDeck o null si no esta en ninguna.
     */
    private TableauDeck buscarColumnaDe(CartaInglesa carta) {
        for (TableauDeck t : columnas) {
            if (t.contieneCarta(carta)) return t;
        }
        return null;
    }

    /**
     * Ejecuta la accion INVERSA de un movimiento (para Undo).
     */
    private void ejecutarMovimientoInverso(Movimiento mov) {
        List<CartaInglesa> pilaARegresar = new ArrayList<>();
        switch (mov.destino) {
            case "celda" -> {
                pilaARegresar.add(celdasLibres.get(mov.indiceDestino));
                celdasLibres.set(mov.indiceDestino, null);
            }
            case "fundacion" -> {
                pilaARegresar.add(fundaciones.get(mov.indiceDestino).eliminarUltimaCarta());
            }
            case "columna" -> {
                TableauDeck destino = columnas.get(mov.indiceDestino);
                for (int i = 0; i < mov.numCartas; i++) {
                    pilaARegresar.add(0, destino.eliminarUltimaCarta());
                }
            }
        }
        if (mov.origen != null) {
            // Origen era COLUMNA
            for (CartaInglesa c : pilaARegresar) {
                mov.origen.agregarCartaForzada(c);
            }
        } else if (mov.indiceOrigenCelda != -1) {
            // Origen era CELDA
            celdasLibres.set(mov.indiceOrigenCelda, pilaARegresar.get(0));
        }
    }

    /**
     * Ejecuta la accion HACIA ADELANTE de un movimiento (para Redo).
     */
    private void ejecutarMovimientoAdelante(Movimiento mov) {
        TableauDeck origenCol = mov.origen;
        int origenCelda = mov.indiceOrigenCelda;

        List<CartaInglesa> pilaAMover = new ArrayList<>();

        //  Quitar cartas del ORIGEN
        if (origenCol != null) {
            // Origen es Columna
            for(int i=0; i < mov.numCartas; i++) {
                pilaAMover.add(0, origenCol.eliminarUltimaCarta());
            }
        } else if (origenCelda != -1) {
            // Origen es Celda
            pilaAMover.add(celdasLibres.get(origenCelda));
            celdasLibres.set(origenCelda, null);
        }

        //  Añadir cartas al DESTINO
        switch (mov.destino) {
            case "celda" -> {
                celdasLibres.set(mov.indiceDestino, pilaAMover.get(0));
            }
            case "fundacion" -> {
                fundaciones.get(mov.indiceDestino).agregarCartaForzada(pilaAMover.get(0));
            }
            case "columna" -> {
                TableauDeck destino = columnas.get(mov.indiceDestino);
                for (CartaInglesa c : pilaAMover) {
                    destino.agregarCartaForzada(c);
                }
            }
        }
    }

    public void saltarAEstadoDelHistorial(int indiceDestino) {
        // Pide al historial que calcule cuantos pasos dar
        int pasos = historial.saltarA(indiceDestino);

        if (pasos < 0) {
            // Debemos hacer UNDO (pasos es negativo)
            for (int i = 0; i > pasos; i--) {
                this.undo();
            }
        } else if (pasos > 0) {
            // Debemos hacer REDO (pasos es positivo)
            for (int i = 0; i < pasos; i++) {
                this.redo();
            }
        }
    }

    /**
     * Deshace el ultimo movimiento.
     * @return true si se pudo deshacer, false si no habia historial.
     */
    public boolean undo() {
        if (!historial.puedeHacerUndo()) {
            return false;
        }
        Movimiento movARevertir = historial.retroceder();
        ejecutarMovimientoInverso(movARevertir);
        return true;
    }

    /**
     * Rehace el ultimo movimiento deshecho.
     * @return true si se pudo rehacer, false si no habia nada que rehacer.
     */
    public boolean redo() {
        if (!historial.puedeHacerRedo()) {
            return false;
        }
        Movimiento movARehacer = historial.avanzar();
        ejecutarMovimientoAdelante(movARehacer);
        return true;
    }

    /**
     * Comprueba si el juego termino (victoria o bloqueo).
     * @return Un String con el mensaje de fin, o null si el juego sigue.
     */
    public String verificarFinJuego() {
        // 1. Comprobar Victoria (todas las fundaciones llenas)
        boolean todasCompletas = fundaciones.stream().allMatch(FoundationDeck::estaCompleta);
        if (todasCompletas) {
            juegoTerminado = true;
            return "Felicidades, ganaste!";
        }

        // 2. Comprobar Bloqueo (revisando movimientos desde columnas)
        if (darPista() != null) {
            return null; // Hay un movimiento posible, el juego sigue
        }

        // 3. Si darPista() devuelve null, no hay movimientos.
        juegoTerminado = true;
        return "No hay mas movimientos posibles. Fin del juego.";
    }

    /**
     * Metodo que cuenta cuantas celdas libres estan vacias.
     */
    private int getCeldasLibresVacias(){
        int count = 0;
        for (CartaInglesa c : celdasLibres) {
            if (c == null) count++;
        }
        return count;
    }

    /**
     * Intenta mover una pila de cartas (desde una columna) a otra columna.
     * @return true si el movimiento fue exitoso.
     */
    public boolean moverPilaAColumna(List<CartaInglesa> pila, TableauDeck origen, int destIndex) {
        if (pila == null || pila.isEmpty()) return false;
        if (destIndex < 0 || destIndex >= columnas.size()) return false;
        // La carta de abajo de la pila (la que se conecta) debe ser legal
        CartaInglesa cartaDeAbajoPila = pila.get(0);
        TableauDeck destino = columnas.get(destIndex);

        if (!destino.puedeRecibir(cartaDeAbajoPila)) {
            // El destino no acepta esta carta
            return false;
        }
        // Obtenemos 'k' (tamaño de la pila) que se usa en los pasos
        int k = pila.size();

        // Quitar 'k' cartas de la columna origen
        for (int i = 0; i < k; i++) {
            origen.eliminarUltimaCarta();
        }

        //  Añadir la pila (carta por carta) al destino
        for (CartaInglesa c : pila) {
            destino.agregarCartaForzada(c);
        }

        // Guardar UN movimiento en el historial con 'k' numero de cartas
        historial.agregarMovimiento(new Movimiento(cartaDeAbajoPila, origen, "columna", destIndex, k));

        return true; // Movimiento hecho
    }

    /**
     * Objeto de datos que guarda toda la informacion de un solo movimiento
     * para poder revertirlo (Undo).
     */
    public static class Movimiento {
        CartaInglesa carta;        // La carta principal movida
        TableauDeck origen;        // La columna origen (null si fue celda)
        String destino;            // "celda", "fundacion" o "columna"
        int indiceDestino;         // Indice del destino
        int numCartas;             // 1 para movimientos normales, >1 para pilas
        int indiceOrigenCelda;     // Indice de la celda origen (-1 si fue columna)

        // Constructor para mover PILA (desde Columna)
        Movimiento(CartaInglesa carta, TableauDeck origen, String destino, int indiceDestino, int numCartas) {
            this(carta, origen, destino, indiceDestino, numCartas, -1);
        }

        // Constructor para mover 1 CARTA (desde Columna)
        Movimiento(CartaInglesa carta, TableauDeck origen, String destino, int indiceDestino) {
            this(carta, origen, destino, indiceDestino, 1, -1);
        }

        // Constructor para mover 1 CARTA (desde Celda)
        Movimiento(CartaInglesa carta, int indiceOrigenCelda, String destino, int indiceDestino) {
            this(carta, null, destino, indiceDestino, 1, indiceOrigenCelda);
        }

        // Constructor universal que usan los otros
        Movimiento(CartaInglesa carta, TableauDeck origen, String destino, int indiceDestino, int numCartas, int indiceOrigenCelda) {
            this.carta = carta;
            this.origen = origen;
            this.destino = destino;
            this.indiceDestino = indiceDestino;
            this.numCartas = numCartas;
            this.indiceOrigenCelda = indiceOrigenCelda;
        }
        @Override
        public String toString() {
            String origenStr;
            // Construye el texto del origen
            if (origen != null) {
                origenStr = "Columna"; // No sabemos el indice, simplificamos
            } else if (indiceOrigenCelda != -1) {
                origenStr = "Celda " + (indiceOrigenCelda + 1);
            } else {
                origenStr = "??";
            }

            // Construye el texto del destino
            String destinoStr;
            if (destino.equals("columna")) {
                destinoStr = "Columna " + (indiceDestino + 1);
            } else if (destino.equals("fundacion")) {
                destinoStr = "Fundacion";
            } else {
                destinoStr = "Celda " + (indiceDestino + 1);
            }

            String cartaStr = "Moviste " + carta.getValor() + " de " + carta.getPalo();
            if (numCartas > 1) {
                cartaStr += " (Pila " + numCartas + ")";
            }
            return cartaStr + " de " + origenStr + " a " + destinoStr;
        }
    }

    /**
     * Clase interna para almacenar la informacion de una pista.
     * Guarda la carta y el mensaje especifico.
     */
    public static class Pista {
        private final CartaInglesa carta;
        private final String mensaje;

        // Constructor
        Pista(CartaInglesa carta, String mensaje) {
            this.carta = carta;
            this.mensaje = mensaje;
        }

        public CartaInglesa getCarta() { return carta; }
        public String getMensaje() { return mensaje; }
    }

    //  Getters para la UI

    public List<TableauDeck> getColumnas() { return columnas; }
    public List<CartaInglesa> getCeldasLibres() { return celdasLibres; }
    public List<FoundationDeck> getFundaciones() { return fundaciones; }
    public HistorialJuego<EightOffGame.Movimiento> getHistorial(){
        return historial;
    }
    //  Metodos para habilitar/deshabilitar botones

    public boolean puedeHacerUndo() {
        return historial.puedeHacerUndo();
    }

    public boolean puedeHacerRedo() {
        return historial.puedeHacerRedo();
    }

    public void cometerHistorial() {
        historial.cometer();
    }

}