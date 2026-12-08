package notifiers;

import models.Chamado;
import models.Usuario;
import play.mvc.Mailer;

public class Mails extends Mailer {

    public static void chamadoAberto(Usuario usuario, Chamado chamado) {
        setSubject("Chamado %s aberto: %s", chamado.id, chamado.titulo);
        addRecipient(usuario.email);
        setFrom("Central de Chamados TI <no-reply@ti.com>");
        send(usuario, chamado);
    }

    public static void chamadoAtualizado(Chamado chamado) {
        setSubject("Chamado %s atualizado", chamado.id);
        addRecipient(chamado.usuario.email);
        setFrom("Central de Chamados TI <no-reply@ti.com>");
        send(chamado);
    }
}