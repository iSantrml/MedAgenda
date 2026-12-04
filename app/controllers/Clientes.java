package controllers;

import java.util.ArrayList;
import java.util.List;
import dto.ClienteDto;
import models.*;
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
}