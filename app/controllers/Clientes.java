package controllers;
 
import java.util.ArrayList;
import java.util.List;
import dto.ClienteDto;
import models.*;
import play.libs.Crypto;
import play.mvc.Controller;
import play.mvc.With;
import security.RestritoA;
import security.Seguranca;
 
@With(Seguranca.class)
public class Clientes extends Controller {
 
    @RestritoA({Perfil.ADMIN, Perfil.ATENDENTE})
    public static void listar(String busca) {
        render(busca);
    }
 
    @RestritoA({Perfil.ADMIN, Perfil.ATENDENTE})
    public static void listarAjax(String busca) {
        List<Cliente> clientes = null;
        if (busca == null) {
            clientes = Cliente.find("order by nome").fetch();
        } else {
            clientes = Cliente.find("lower(nome) like ?1 or cpf like ?1 order by nome",
                    "%" + busca.trim().toLowerCase() + "%").fetch();
        }
 
        List<ClienteDto> clientesDto = new ArrayList<ClienteDto>();
        for (Cliente c : clientes) {
            clientesDto.add(new ClienteDto(c));
        }
 
        renderJSON(clientesDto);
    }
    @RestritoA({Perfil.ADMIN, Perfil.ATENDENTE, Perfil.CLIENTE})
    public static void registros(Long id) {
        Cliente cliente = buscarCliente(id);
 
        List<Consulta> proximas = Consulta.find(
            "cliente = ?1 and status = ?2 order by data, hora",
            cliente, Status.AGENDADA).fetch();
 
        List<Consulta> historico = Consulta.find(
            "cliente = ?1 and status != ?2 order by data desc, hora desc",
            cliente, Status.AGENDADA).fetch();
 
        render(cliente, proximas, historico);
    }
 
    private static Cliente buscarCliente(Long id) {
  
        if (Perfil.CLIENTE.name().equals(session.get("perfilUsuario"))) {
            id = Long.parseLong(session.get("usuarioLogado"));
        }
 
        Cliente cliente = null;
        if (id != null) {
            cliente = Cliente.findById(id);
        }
        if (cliente == null) {
            flash.error("Paciente não encontrado.");
            if (Perfil.CLIENTE.name().equals(session.get("perfilUsuario"))) {
                Consultas.listar(null);
            }
            listar(null);
        }
        return cliente;
    }
    @RestritoA({Perfil.ADMIN, Perfil.ATENDENTE, Perfil.CLIENTE})
    public static void editar(Long id) {
        Cliente cliente = buscarCliente(id);
        render(cliente);
    }
 
    @RestritoA({Perfil.ADMIN, Perfil.ATENDENTE, Perfil.CLIENTE})
    public static void salvarEdicao(Long id, String nome, String telefone, String senha) {
        Cliente cliente = buscarCliente(id);
 
        if (nome == null || nome.trim().isEmpty() || telefone == null || telefone.trim().isEmpty()) {
            String erro = "Nome e telefone são obrigatórios.";
            renderTemplate("Clientes/editar.html", cliente, erro);
        }
 
        cliente.nome = nome.trim();
        cliente.telefone = telefone.trim();
        if (senha != null && !senha.isEmpty()) {
            cliente.senha = Crypto.passwordHash(senha);
        }
        cliente.save();
 
        if (cliente.id.toString().equals(session.get("usuarioLogado"))) {
            session.put("usuarioNome", cliente.nome);
        }
 
        flash.success("Dados atualizados com sucesso!");
        registros(cliente.id);
    }
}
