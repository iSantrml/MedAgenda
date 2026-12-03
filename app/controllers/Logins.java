package controllers;

import models.Cliente;
import models.Medico;
import models.Perfil;
import models.Usuario;
import play.mvc.Controller;

public class Logins extends Controller {

    public static void form() {
        if (session.contains("usuarioLogado")) {
            redirecionarPorPerfil(session.get("perfilUsuario"));
        }
        render();
    }

    public static void logar(String login, String senha) {
        String credencial = (login != null) ? login.trim() : "";

        Usuario usuario = Usuario.find("login = ?1 and senha = ?2", credencial, senha).first();
        if (usuario == null) {
            usuario = Medico.find("crm = ?1 and senha = ?2", credencial, senha).first();
        }
        if (usuario == null) {
            usuario = Cliente.find("cpf = ?1 and senha = ?2", credencial, senha).first();
        }

        if (usuario != null) {
            session.put("usuarioLogado", usuario.id);
            session.put("usuarioNome", usuario.nome);
            session.put("perfilUsuario", usuario.perfil.name());
            redirecionarPorPerfil(usuario.perfil.name());
        } else {
            flash.put("login", credencial);
            flash.error("Login ou senha inválidos.");
            form();
        }
    }

    public static void sair() {
        session.clear();
        flash.success("Sessão encerrada.");
        form();
    }

    private static void redirecionarPorPerfil(String perfil) {
        if (Perfil.ADMIN.name().equals(perfil) || Perfil.ATENDENTE.name().equals(perfil)) {
            Consultas.cadastro();
        } else {
            Consultas.listar(null);
        }
    }
}