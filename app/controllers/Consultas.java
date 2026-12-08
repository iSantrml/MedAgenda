package controllers;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import models.*;
import play.data.validation.Valid;
import play.libs.Crypto;
import play.mvc.Controller;
import play.mvc.With;
import security.RestritoA;
import security.Seguranca;

@With(Seguranca.class)
public class Consultas extends Controller {

    @RestritoA({Perfil.ADMIN, Perfil.ATENDENTE})
    public static void cadastro() {
        List<Medico> medicos = Medico.findAll();
        render(medicos);
    }

    public static void listar(String busca) {
        String perfil = session.get("perfilUsuario");
        Long usuarioId = Long.parseLong(session.get("usuarioLogado"));
        boolean mostrarTodas = params.get("mostrarTodas") != null;
        List<Consulta> consultas = null;

        if (perfil.equals(Perfil.CLIENTE.name())) {
            consultas = Consulta.find("status != ?1 and cliente.id = ?2", Status.CANCELADA, usuarioId).fetch();
        } else if (perfil.equals(Perfil.MEDICO.name())) {
            if (mostrarTodas) {
                consultas = Consulta.find("medico.id = ?1", usuarioId).fetch();
            } else {
                consultas = Consulta.find("status = ?1 and medico.id = ?2", Status.AGENDADA, usuarioId).fetch();
            }
        } else {
            String termo = busca == null ? "" : busca.toLowerCase();
            if (mostrarTodas) {
                consultas = Consulta.find("lower(cliente.nome) like ?1", "%" + termo + "%").fetch();
            } else {
                consultas = Consulta.find("status = ?1 and lower(cliente.nome) like ?2", Status.AGENDADA, "%" + termo + "%").fetch();
            }
        }
        render(consultas, busca, mostrarTodas);
    }

    @RestritoA({Perfil.ADMIN, Perfil.ATENDENTE})
    public static void salvar(@Valid Consulta c) {
        if (c.id != null && c.status != Status.AGENDADA) {
            flash.error("Apenas consultas agendadas podem ser editadas.");
            listar(null);
        }

        if (c.data != null) {
            Calendar hoje = Calendar.getInstance();
            hoje.set(Calendar.HOUR_OF_DAY, 0);
            hoje.set(Calendar.MINUTE, 0);
            hoje.set(Calendar.SECOND, 0);
            hoje.set(Calendar.MILLISECOND, 0);

            if (c.data.before(hoje.getTime())) {
                validation.addError("c.data", "Não é possível agendar consultas em datas passadas.");
            }
        }

        if (validation.hasErrors()) {
            List<Cliente> clientes = Cliente.findAll();
            List<Medico> medicos = Medico.findAll();
            renderTemplate("Consultas/form.html", c, clientes, medicos);
        }

        long conflitos;
        if (c.id == null) {
            conflitos = Consulta.count(
                "medico = ?1 and data = ?2 and hora = ?3 and status != ?4",
                c.medico, c.data, c.hora, Status.CANCELADA
            );
        } else {
            conflitos = Consulta.count(
                "medico = ?1 and data = ?2 and hora = ?3 and status != ?4 and id != ?5",
                c.medico, c.data, c.hora, Status.CANCELADA, c.id
            );
        }

        if (conflitos > 0) {
            List<Cliente> clientes = Cliente.findAll();
            List<Medico> medicos = Medico.findAll();
            String erro = "Este médico já possui uma consulta marcada nesta data e horário.";
            renderTemplate("Consultas/form.html", c, clientes, medicos, erro);
        }

        boolean nova = (c.id == null);
        if (nova) {
            c.atendenteAgendador = Atendente.findById(Long.parseLong(session.get("usuarioLogado")));
        }

        c.save();
        flash.success(nova ? "Consulta agendada com sucesso!" : "Consulta atualizada com sucesso!");
        listar(null);
    }

    @RestritoA({Perfil.ADMIN, Perfil.ATENDENTE})
    public static void form() {
        Consulta c = new Consulta();
        List<Cliente> clientes = Cliente.findAll();
        List<Medico> medicos = Medico.findAll();
        render(c, clientes, medicos);
    }

    @RestritoA({Perfil.ADMIN, Perfil.ATENDENTE})
    public static void formCliente() {
        Cliente c = new Cliente();
        render(c);
    }

    @RestritoA({Perfil.ADMIN, Perfil.ATENDENTE})
    public static void salvarCliente(@Valid Cliente c) {
        if (c.cpf != null) {
            c.cpf = c.cpf.trim();
            if (Cliente.count("cpf = ?1", c.cpf) > 0) {
                validation.addError("c.cpf", "Já existe um paciente cadastrado com este CPF.");
            }
        }

        if (validation.hasErrors()) {
            renderTemplate("Consultas/formCliente.html", c);
        }

        c.perfil = Perfil.CLIENTE;
        c.senha = Crypto.passwordHash(c.senha);
        c.save();
        flash.success("Paciente cadastrado com sucesso!");
        cadastro();
    }

    @RestritoA({Perfil.ADMIN, Perfil.ATENDENTE})
    public static void remover(Long id) {
        Consulta c = (id != null) ? Consulta.findById(id) : null;
        if (c == null) {
            flash.error("Consulta não encontrada.");
            listar(null);
        }
        if (c.status != Status.AGENDADA) {
            flash.error("Apenas consultas agendadas podem ser canceladas.");
            listar(null);
        }

        c.status = Status.CANCELADA;
        c.save();
        flash.success("Consulta cancelada com sucesso!");
        listar(null);
    }

    @RestritoA({Perfil.ADMIN, Perfil.ATENDENTE})
    public static void editar(Long id) {
        Consulta c = (id != null) ? Consulta.findById(id) : null;
        if (c == null) {
            flash.error("Consulta não encontrada.");
            listar(null);
        }
        if (c.status != Status.AGENDADA) {
            flash.error("Apenas consultas agendadas podem ser editadas.");
            listar(null);
        }

        List<Cliente> clientes = Cliente.findAll();
        List<Medico> medicos = Medico.findAll();
        renderTemplate("Consultas/form.html", c, clientes, medicos);
    }

    @RestritoA({Perfil.ADMIN, Perfil.ATENDENTE})
    public static void agendaMedica(Long idMedico) {
        if (idMedico == null) {
            cadastro();
        }
        Medico medico = Medico.findById(idMedico);
        if (medico == null) {
            flash.error("Médico não encontrado.");
            cadastro();
        }

        List<Consulta> cdm = Consulta.find(
            "medico = ?1 and status = ?2 order by data, hora",
            medico, Status.AGENDADA
        ).fetch();
        render(medico, cdm);
    }

    @RestritoA({Perfil.ADMIN, Perfil.ATENDENTE})
    public static void removerDaAgenda(Long idMedico, Long idConsulta) {
        Consulta c = (idConsulta != null) ? Consulta.findById(idConsulta) : null;
        if (c == null) {
            flash.error("Consulta não encontrada.");
            agendaMedica(idMedico);
        }
        if (c.status != Status.AGENDADA) {
            flash.error("Apenas consultas agendadas podem ser canceladas.");
            agendaMedica(idMedico);
        }

        c.status = Status.CANCELADA;
        c.save();
        flash.success("Consulta cancelada com sucesso!");
        agendaMedica(idMedico);
    }

    @RestritoA({Perfil.ADMIN, Perfil.ATENDENTE})
    public static void realizar(Long id) {
        Consulta c = (id != null) ? Consulta.findById(id) : null;
        if (c == null) {
            flash.error("Consulta não encontrada.");
            listar(null);
        }
        if (c.status != Status.AGENDADA) {
            flash.error("Apenas consultas agendadas podem ser marcadas como realizadas.");
            listar(null);
        }

        c.status = Status.REALIZADA;
        c.save();
        flash.success("Consulta marcada como realizada!");
        listar(null);
    }
    @RestritoA({Perfil.CLIENTE})
    public static void agendar() {
        List<Medico> medicos = Medico.findAll();
        render(medicos);
    }

    @RestritoA({Perfil.CLIENTE})
    public static void horariosAjax(Long idMedico, Date data) {
        List<String> horarios = new ArrayList<String>();
        if (idMedico != null && data != null) {
            horarios = Consulta.horariosLivres(idMedico, data);
        }
        renderJSON(horarios);
    }

    @RestritoA({Perfil.CLIENTE})
    public static void confirmarAgendamento(Long idMedico, Date data, String hora, String obs) {
        String erro = null;

        Calendar hoje = Calendar.getInstance();
        hoje.set(Calendar.HOUR_OF_DAY, 0);
        hoje.set(Calendar.MINUTE, 0);
        hoje.set(Calendar.SECOND, 0);
        hoje.set(Calendar.MILLISECOND, 0);

        if (idMedico == null || data == null || hora == null || hora.isEmpty()) {
            erro = "Escolha o médico, a data e o horário.";
        } else if (data.before(hoje.getTime())) {
            erro = "Não é possível agendar consultas em datas passadas.";
        } else if (!Consulta.horariosLivres(idMedico, data).contains(hora)) {
            erro = "Este horário não está mais disponível. Escolha outro.";
        }

        if (erro != null) {
            List<Medico> medicos = Medico.findAll();
            renderTemplate("Consultas/agendar.html", medicos, erro);
        }

        Consulta c = new Consulta();
        c.cliente = Cliente.findById(Long.parseLong(session.get("usuarioLogado")));
        c.medico = Medico.findById(idMedico);
        c.data = data;
        c.hora = hora;
        c.obs = obs;
        c.save();

        flash.success("Consulta agendada com sucesso!");
        listar(null);
    }
}