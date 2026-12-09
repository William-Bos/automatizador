package br.dev.automatizador.motor;

/** Erro com mensagem que um dono de negócio entende (vai para a tela de execuções). */
public class FalhaPasso extends RuntimeException {

    private final boolean tentarDeNovo;

    public FalhaPasso(String mensagem) {
        this(mensagem, true);
    }

    public FalhaPasso(String mensagem, boolean tentarDeNovo) {
        super(mensagem);
        this.tentarDeNovo = tentarDeNovo;
    }

    /** Falhas de dado (ex.: CPF inválido) não melhoram tentando de novo. */
    public boolean tentarDeNovo() {
        return tentarDeNovo;
    }
}
