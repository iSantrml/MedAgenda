package models;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.ManyToOne;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;
import play.db.jpa.Model;
import play.data.validation.Required;
import play.data.validation.Match;

@Entity
public class Consulta extends Model {
	
    public static List<String> horariosLivres(Long idMedico, Date data) {
        String[] grade = {"08:00", "08:30", "09:00", "09:30", "10:00", "10:30", "11:00", "11:30",
                          "14:00", "14:30", "15:00", "15:30", "16:00", "16:30", "17:00", "17:30"};

        List<Consulta> marcadas = Consulta.find(
            "medico.id = ?1 and data = ?2 and status != ?3",
            idMedico, data, Status.CANCELADA).fetch();

        List<String> ocupados = new ArrayList<String>();
        for (Consulta c : marcadas) {
            ocupados.add(c.hora);
        }

        List<String> livres = new ArrayList<String>();
        for (String h : grade) {
            if (!ocupados.contains(h)) {
                livres.add(h);
            }
        }
        return livres;
    }
    
    @Required(message="A data é obrigatória")
    @Temporal(TemporalType.DATE) 
    public Date data;
    
    @Required(message="A hora é obrigatória")
    @Match(value="^([0-1]?[0-9]|2[0-3]):[0-5][0-9]$", message="Use o formato HH:mm")
    public String hora;
    
    public String obs;
    
    @Enumerated(EnumType.STRING) 
    public Status status; 
    
    @Required(message="O paciente é obrigatório")
    @ManyToOne
    public Cliente cliente; 

    @Required(message="O médico é obrigatório")
    @ManyToOne
    public Medico medico; 

    @ManyToOne
    public Atendente atendenteAgendador;

    public Consulta() { 
        this.status = Status.AGENDADA; 
    }
}