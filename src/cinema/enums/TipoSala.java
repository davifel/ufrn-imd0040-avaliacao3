package cinema.enums;

public enum TipoSala {
    NORMAL("Normal") {
        @Override
        public double calcularPreco(double base, boolean matine, boolean atendimento) {
            return matine ? base * 0.80 : base;
        }
    },
    VIP("VIP") {
        @Override
        public double calcularPreco(double base, boolean matine, boolean atendimento) {
            return base + 15.0 + (atendimento ? 8.0 : 0);
        }
    },
    DBOX("D-BOX") {
        @Override
        public double calcularPreco(double base, boolean matine, boolean atendimento) {
            return base + 10.0;
        }
    };

    public abstract double calcularPreco(double base, boolean matine, boolean atendimento);

    private final String nome;

    TipoSala(String nome) {
        this.nome = nome;
    }

    @Override
    public String toString() {
        return nome;
    }
}
