package models;

import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;

import play.data.validation.Required;
import play.db.jpa.Model;

@Entity
public class Usuario extends Model {

    @Required(message = "O nome é obrigatório")
    public String nome;

    public String login;

    @Required(message = "A senha é obrigatória")
    public String senha;

    @Enumerated(EnumType.STRING)
    public Perfil perfil;
}