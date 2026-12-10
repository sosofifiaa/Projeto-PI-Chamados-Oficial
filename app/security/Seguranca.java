package security;

import controllers.Logins;
import models.Perfil;
import play.mvc.Before;
import play.mvc.Controller;

public class Seguranca extends Controller {

    @Before
    static void auth() {
        String acao = request.action;

        boolean rotaPublica = "Usuarios.cadastro".equals(acao)
                || "Usuarios.salvarCadastro".equals(acao);

        if (!rotaPublica && !session.contains("usuarioLogado")) {
            flash.error("Restrito para usuários autenticados!");
            Logins.form();
        }
    }

    @Before
    static void verificarAdministrador() {
        String perfil = session.get("perfilUsuario");

        Administrador possuiAnotacaoAdministrador = getActionAnnotation(Administrador.class);

        boolean autorizado = Perfil.ADMINISTRADOR.name().equals(perfil)
                || Perfil.TECNICO.name().equals(perfil);

        if (possuiAnotacaoAdministrador != null && !autorizado) {
            forbidden("Acesso restrito aos administradores e técnicos do sistema");
        }
    }

    @Before
    static void verificarUsuario() {
        String perfil = session.get("perfilUsuario");

        ApenasUsuario possuiAnotacaoUsuario = getActionAnnotation(ApenasUsuario.class);

        boolean autorizado = Perfil.USUARIO.name().equals(perfil);

        if (possuiAnotacaoUsuario != null && !autorizado) {
            forbidden("Acesso restrito aos usuários. Administradores e técnicos não podem abrir chamados.");
        }
    }
}