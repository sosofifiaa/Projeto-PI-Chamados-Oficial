package controllers;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import models.Chamado;
import models.Equipamento;
import models.Perfil;
import models.Usuario;
import notifiers.Mails;
import play.data.validation.Valid;
import play.db.jpa.Blob;
import play.libs.MimeTypes;
import play.mvc.Controller;
import play.mvc.With;
import security.Administrador;
import security.ApenasUsuario;
import security.Seguranca;

@With(Seguranca.class)
public class Usuarios extends Controller {

	public static void listar() {
        render();   // 
    }

    @ApenasUsuario
    public static void form() {
        render();
    }

    @ApenasUsuario
    public static void salvar(@Valid Equipamento e, @Valid Chamado c, File anexo) {
        boolean temAnexo = anexo != null && anexo.length() > 0;

        // validação do arquivo: só imagens/PDF e até 5 MB
        if (temAnexo) {
            String tipo = MimeTypes.getContentType(anexo.getName());
            boolean permitido = tipo.equals("image/png") || tipo.equals("image/jpeg")
                    || tipo.equals("image/gif") || tipo.equals("application/pdf");
            if (!permitido) {
                validation.addError("anexo", "Envie apenas PNG, JPG, GIF ou PDF.");
            } else if (anexo.length() > 5 * 1024 * 1024) {
                validation.addError("anexo", "O arquivo deve ter no máximo 5 MB.");
            }
        }

        if (validation.hasErrors()) {
            flash.error("Corrija os campos destacados antes de continuar!");
            params.flash();
            validation.keep();
            form();
        }

        Usuario logado = Usuario.findById(Long.valueOf(session.get("idUsuario")));

        if (temAnexo) {
            try {
                c.anexoNome = anexo.getName();
                c.anexo = new Blob();
                c.anexo.set(new FileInputStream(anexo), MimeTypes.getContentType(anexo.getName()));
            } catch (FileNotFoundException ex) {
                flash.error("Não foi possível processar o anexo.");
                form();
            }
        }

        e.save();
        c.usuario = logado;
        c.equipamento = e;
        c.save();

        Mails.chamadoAberto(logado, c);

        flash.success("Chamado aberto com sucesso!");
        listar();
    }

    public static void anexo(Long id) {
        Chamado c = Chamado.findById(id);
        notFoundIfNull(c);
        if (!c.ativo || c.anexoNome == null) {
            notFound();
        }
        response.setContentTypeIfNotSet(c.anexo.type());
        renderBinary(c.anexo.get());
    }

    public static void cadastro() {
        render();
    }

    public static void salvarCadastro(@Valid Usuario u) {
        if (Usuario.existeUsuario(u.email)) {
            validation.addError("u.email", "Este email já está cadastrado");
        }
        if (validation.hasErrors()) {
            flash.error("Corrija os campos destacados antes de continuar.");
            params.flash();
            validation.keep();
            cadastro();
        }
        u.perfil = Perfil.USUARIO;
        u.save();

        flash.success("Cadastro realizado com sucesso! Faça login para continuar.");
        Logins.form();
    }

    @Administrador
    public static void editarUsuario(Long id) {
        Usuario u = Usuario.findById(id);
        render(u);
    }

    @Administrador
    public static void atualizarUsuario(Long id, Usuario u) {
        Usuario usuario = Usuario.findById(id);
        usuario.nome = u.nome;
        usuario.email = u.email;
        if (u.senha != null && !u.senha.isEmpty()) {
            usuario.senha = u.senha;
        }
        usuario.perfil = u.perfil;
        usuario.save();
        listar();
    }

    @Administrador
    public static void removerUsuario(Long id) {
        Usuario u = Usuario.findById(id);
        u.ativo = false;
        u.save();
        listar();
    }

    @Administrador
    public static void editarEquipamento(Long id) {
        Equipamento e = Equipamento.findById(id);
        render(e);
    }

    @Administrador
    public static void atualizarEquipamento(Long id, Equipamento e) {
        Equipamento equipamento = Equipamento.findById(id);
        equipamento.nome = e.nome;
        equipamento.patrimonio = e.patrimonio;
        equipamento.tipo = e.tipo;
        equipamento.laboratorio = e.laboratorio;
        equipamento.save();
        listar();
    }

    @Administrador
    public static void removerEquipamento(Long id) {
        Equipamento e = Equipamento.findById(id);
        e.ativo = false;
        e.save();
        listar();
    }

    @Administrador
    public static void editarChamado(Long id) {
        Chamado c = Chamado.findById(id);
        render(c);
    }

    @Administrador
    public static void atualizarChamado(Long id, Chamado c) {
        Chamado chamado = Chamado.findById(id);
        chamado.titulo = c.titulo;
        chamado.descricao = c.descricao;
        chamado.prioridade = c.prioridade;
        chamado.status = c.status;
        chamado.save();
        if (chamado.usuario != null) {
            Mails.chamadoAtualizado(chamado);
        }

        if (chamado.usuario != null) {
            Mails.chamadoAtualizado(chamado);
        }
        listar();
    }

    @Administrador
    public static void removerChamado(Long id) {
        Chamado c = Chamado.findById(id);
        c.ativo = false;
        c.save();
        listar();
    }

    //  AJAX 

    // Classes simples só para o JSON (nunca serialize a entidade: Usuario tem "senha")
    static class UsuarioJson {
        Long id; String nome; String email; String perfil;
        UsuarioJson(Usuario u) { id = u.id; nome = u.nome; email = u.email; perfil = u.perfil.name(); }
    }

    static class EquipamentoJson {
        Long id; String nome; String patrimonio; String tipo; String laboratorio;
        EquipamentoJson(Equipamento e) {
            id = e.id; nome = e.nome; patrimonio = e.patrimonio; tipo = e.tipo; laboratorio = e.laboratorio;
        }
    }

    static class ChamadoJson {
        Long id; String titulo; String descricao; String prioridade; String status; String anexoNome;
        ChamadoJson(Chamado c) {
            id = c.id; titulo = c.titulo; descricao = c.descricao;
            prioridade = c.prioridade.name(); status = c.status.name(); anexoNome = c.anexoNome;
        }
    }

    private static boolean podeGerenciar() {
        String perfil = session.get("perfilUsuario");
        return Perfil.ADMINISTRADOR.name().equals(perfil) || Perfil.TECNICO.name().equals(perfil);
    }

    public static void listarAjax(String termo) {
        boolean semFiltro = (termo == null || termo.trim().isEmpty());
        String busca = semFiltro ? null : "%" + termo.trim().toLowerCase() + "%";

        List<Usuario> usuarios = new ArrayList<Usuario>();
        List<Equipamento> equipamentos;
        List<Chamado> chamados;

        if (semFiltro) {
            if (podeGerenciar()) {
                usuarios = Usuario.find("ativo = true").fetch();
            }
            equipamentos = Equipamento.find("ativo = true").fetch();
            chamados = Chamado.find("ativo = true").fetch();
        } else {
            if (podeGerenciar()) {
                usuarios = Usuario.find(
                    "ativo = true and (lower(nome) like ?1 or lower(email) like ?1)", busca).fetch();
            }
            equipamentos = Equipamento.find(
                "ativo = true and (lower(nome) like ?1 or lower(patrimonio) like ?1 or lower(tipo) like ?1 or lower(laboratorio) like ?1)", busca).fetch();
            chamados = Chamado.find(
                "ativo = true and (lower(titulo) like ?1 or lower(descricao) like ?1 or lower(prioridade) like ?1 or lower(status) like ?1)", busca).fetch();
        }

        List<UsuarioJson> usuariosJson = new ArrayList<UsuarioJson>();
        for (Usuario u : usuarios) { usuariosJson.add(new UsuarioJson(u)); }
        List<EquipamentoJson> equipamentosJson = new ArrayList<EquipamentoJson>();
        for (Equipamento e : equipamentos) { equipamentosJson.add(new EquipamentoJson(e)); }
        List<ChamadoJson> chamadosJson = new ArrayList<ChamadoJson>();
        for (Chamado c : chamados) { chamadosJson.add(new ChamadoJson(c)); }

        Map<String, Object> resposta = new HashMap<String, Object>();
        resposta.put("usuarios", usuariosJson);
        resposta.put("equipamentos", equipamentosJson);
        resposta.put("chamados", chamadosJson);
        renderJSON(resposta);
    }
    
}