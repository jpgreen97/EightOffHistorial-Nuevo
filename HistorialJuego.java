package eightoff;

import java.util.Iterator;
import java.util.NoSuchElementException;


/**
 * HistorialJuego (Lista Doblemente Ligada)
 * Implementa una lista doblemente ligada para manejar el historial de Undo/Redo.
 * Usa un "puntero" (estadoActual) para saber en que punto del historial estamos.
 *
 * @param <T> El tipo de dato a almacenar (en este caso, 'Movimiento').
 */
public class HistorialJuego<T> implements Iterable<T> {

    /**
     * Nodo interno de la lista.
     */
    private static class Nodo<T> {
        T dato;
        Nodo<T> anterior;
        Nodo<T> siguiente;

        Nodo(T dato) {
            this.dato = dato;
        }
    }

    private Nodo<T> cabeza;
    private Nodo<T> cola;
    private Nodo<T> estadoActual; // Puntero al estado "presente"
    private int indiceActual;

    /**
     * Constructor. Inicializa la lista con nodos centinela.
     * El estado actual es el inicio (0 movimientos).
     */
    public HistorialJuego() {
        cabeza = new Nodo<>(null);
        cola = new Nodo<>(null);
        cabeza.siguiente = cola;
        cola.anterior = cabeza;
        estadoActual = cabeza; // Empezamos en el inicio
        indiceActual=-1;
    }

    /**
     * Añade un nuevo movimiento al historial.
     * Esto BORRA cualquier movimiento "futuro" (la pila de Redo).
     * @param dato El nuevo movimiento hecho por el jugador.
     */
    public void agregarMovimiento(T dato) {
        Nodo<T> nuevoNodo = new Nodo<>(dato);

        // Conecta el nuevo nodo DESPUES del estado actual
        nuevoNodo.anterior = estadoActual;
        nuevoNodo.siguiente = cola; // Por ahora, apunta al final

        // "Borra" la pila de Redo
        estadoActual.siguiente = nuevoNodo;
        cola.anterior = nuevoNodo;

        // Mueve el puntero al nuevo "presente"
        estadoActual = nuevoNodo;
        indiceActual++;
    }

    public void cometer() {
        cola.anterior = estadoActual;
        estadoActual.siguiente = cola;
    }

    /**
     * Mueve el puntero hacia atras (Undo).
     * @return El movimiento que DEBE SER REVERTIDO.
     */
    public T retroceder() {
        if (!puedeHacerUndo()) {
            return null;
        }
        // Devuelve el dato del nodo que estamos dejando atras
        T datoARevertir = estadoActual.dato;
        estadoActual = estadoActual.anterior; // Mueve el puntero
        indiceActual--;
        return datoARevertir;
    }

    /**
     * Mueve el puntero hacia adelante (Redo).
     * @return El movimiento que DEBE SER RE-APLICADO.
     */
    public T avanzar() {
        if (!puedeHacerRedo()) {
            return null;
        }
        estadoActual = estadoActual.siguiente; // Mueve el puntero
        indiceActual++;
        return estadoActual.dato; // Devuelve el dato del nuevo estado
    }

    /**
     * Comprueba si hay movimientos para deshacer.
     */
    public boolean puedeHacerUndo() {
        return estadoActual != cabeza;
    }

    /**
     * Comprueba si hay movimientos para rehacer.
     */
    public boolean puedeHacerRedo() {
        // No podemos rehacer si el siguiente nodo es la 'cola'
        return estadoActual.siguiente != cola;
    }

    public int getIndiceActual(){
        return indiceActual;
    }

    // Calcula la diferencia de pasos para saltar a un indice especifico.
    public int saltarA(int indiceDestino){
        int diferencia = indiceDestino - this.indiceActual;
        return diferencia;
    }

    /**
     * Proporciona un Iterador.
     * Esto permite que la clase se use en bucles for-each.
     */
    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            // El iterador empieza en el primer *movimiento real*
            private Nodo<T> actual = cabeza.siguiente;

            @Override
            public boolean hasNext() {
                // Hay un proximo mientras no estemos en el nodo 'cola'
                return actual != null && actual != cola;
            }

            @Override
            public T next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }
                T dato = actual.dato;
                actual = actual.siguiente;
                return dato;
            }
        };
    }
}