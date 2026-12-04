package dto;

import models.Cliente;

public class ClienteDto {

    public Long id;
    public String nome;
    public String cpf;
    public String telefone;

    public ClienteDto() {

    }

    public ClienteDto(Cliente cliente) {
        this.id = cliente.id;
        this.nome = cliente.nome;
        this.cpf = cliente.cpf;
        this.telefone = cliente.telefone;
    }
}