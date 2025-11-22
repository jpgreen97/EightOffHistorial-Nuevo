package eightoff;

import DeckOfCards.CartaInglesa;
import DeckOfCards.Palo;
import java.util.ArrayList;
import java.util.List;

public class FoundationDeck {

    // 'final' significa que este palo NO PUEDE CAMBIAR.
    private final Palo palo;
    private final List<CartaInglesa> cartas = new ArrayList<>();

    public FoundationDeck(Palo paloInicial) {
        this.palo = paloInicial; // El palo se asigna y es permanente.
    }

    public Palo getPalo() { return palo; }

    public List<CartaInglesa> getCartas() { return cartas; }

    public boolean estaCompleta() { return cartas.size() == 13; }

    public boolean puedeRecibir(CartaInglesa c) {
        if (c == null) return false;

        // Regla 1: El palo DEBE coincidir
        if (c.getPalo() != this.palo) {
            return false;
        }

        // Si el palo coincide, comprueba el valor
        if (cartas.isEmpty()) {
            // Regla 2: Solo el As de este palo
            return c.esAs();
        } else {
            // Regla 3: El valor siguiente
            CartaInglesa top = cartas.get(cartas.size() - 1);
            return c.getValor() == top.getValor() + 1;
        }
    }

    /**
     * Agrega la carta si cumple las reglas (logica simplificada).
     */
    public void agregarCarta(CartaInglesa c) {
        if (puedeRecibir(c)) {
            cartas.add(c);
        }
    }

    /**
     * Anade una carta sin comprobar reglas (usado para "Redo").
     */
    public void agregarCartaForzada(CartaInglesa c) {
        if (c != null) {
            cartas.add(c);
        }
    }

    public CartaInglesa getUltimaCarta() {
        return cartas.isEmpty() ? null : cartas.get(cartas.size() - 1);
    }

    public CartaInglesa eliminarUltimaCarta() {
        return cartas.isEmpty() ? null : cartas.remove(cartas.size() - 1);
    }
}