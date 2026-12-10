package controllers;

import models.Chamado;
import play.mvc.Controller;
import play.mvc.With;
import security.ApenasUsuario;
import security.Seguranca;

@With(Seguranca.class)
public class Chamados extends Controller {
	
	@ApenasUsuario
	public static void form() {
		render();
	}

	@ApenasUsuario
	public static void salvar(Chamado c) {
        c.save();
        Usuarios.listar();
    }
}
