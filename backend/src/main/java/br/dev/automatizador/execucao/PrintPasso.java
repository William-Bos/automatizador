package br.dev.automatizador.execucao;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "print_passo")
public class PrintPasso {

    @Id
    private Long passoId;

    private byte[] imagem;

    protected PrintPasso() {
    }

    public PrintPasso(Long passoId, byte[] imagem) {
        this.passoId = passoId;
        this.imagem = imagem;
    }

    public Long getPassoId() { return passoId; }
    public byte[] getImagem() { return imagem; }
}
