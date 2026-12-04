package models;

import javax.persistence.Entity;

import play.data.validation.Match;
import play.data.validation.Required;

@Entity
public class Cliente extends Usuario {

    @Required(message = "O cpf é obrigatório")
    @Match(value = "^\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2}$", message = "Use o formato 000.000.000-00")
    public String cpf;

    @Required(message = "O telefone é obrigatório")
    public String telefone;
}