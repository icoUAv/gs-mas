package parque;

/** Cancela que conta quantas vezes foi acionada (chamadas a {@link #abrir()}). */
class CancelaEspia extends Cancela {

    private int acionamentos;

    @Override
    public void abrir() {
        acionamentos++;
        super.abrir();
    }

    int getAcionamentos() { return acionamentos; }
}
