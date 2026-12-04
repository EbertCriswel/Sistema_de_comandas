package com.comandas.service;

import com.comandas.domain.enums.PerfilUsuario;
import com.comandas.domain.exception.AcessoNegadoException;
import com.comandas.domain.model.Usuario;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

public class SessaoService {
    private final CopyOnWriteArrayList<Usuario> usuarios;
    private volatile Usuario usuarioAtual;

    public SessaoService(List<Usuario> usuarios, Usuario inicial) {
        this.usuarios = new CopyOnWriteArrayList<>(usuarios);
        long logins = this.usuarios.stream().map(u -> u.getLogin().toLowerCase(java.util.Locale.ROOT)).distinct().count();
        if (logins != this.usuarios.size()) throw new IllegalArgumentException("Login de usuário deve ser único.");
        definirUsuario(inicial);
    }

    public synchronized void definirUsuario(Usuario usuario) {
        Objects.requireNonNull(usuario);
        if (!usuario.isAtivo() || usuarios.stream().noneMatch(u -> u.getId().equals(usuario.getId())))
            throw new AcessoNegadoException("Usuário inexistente ou inativo.");
        usuarioAtual = usuario;
    }

    public synchronized Usuario autenticar(String login, char[] senha) {
        if (login == null || senha == null) throw new AcessoNegadoException("Login ou senha inválidos.");
        Usuario usuario = usuarios.stream()
                .filter(u -> u.getLogin().equalsIgnoreCase(login.trim()))
                .findFirst().orElseThrow(() -> new AcessoNegadoException("Login ou senha inválidos."));
        if (!usuario.isAtivo() || !usuario.verificarSenha(senha))
            throw new AcessoNegadoException("Login ou senha inválidos.");
        usuarioAtual = usuario;
        return usuario;
    }

    public synchronized void adicionarUsuario(Usuario usuario) {
        Objects.requireNonNull(usuario);
        if (usuarios.stream().anyMatch(u -> u.getLogin().equalsIgnoreCase(usuario.getLogin())))
            throw new IllegalArgumentException("Login de usuário já cadastrado.");
        usuarios.add(usuario);
    }

    synchronized void removerUsuario(UUID usuarioId) {
    if (usuarioAtual != null && usuarioAtual.getId().equals(usuarioId)) {
        throw new IllegalStateException(
            "Não é possível remover o usuário da sessão atual."
        );
    }

    usuarios.removeIf(usuario -> usuario.getId().equals(usuarioId));
}

    public synchronized void configurarSenha(UUID usuarioId, char[] senha) {
        Usuario usuario = usuarios.stream().filter(u -> u.getId().equals(usuarioId)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado."));
        usuario.configurarSenha(senha);
    }

    public boolean existeSenhaConfigurada() {
        return usuarios.stream().anyMatch(Usuario::possuiSenhaConfigurada);
    }

    public Usuario usuarioAtual() {
        return usuarioAtual;
    }

    public List<Usuario> usuarios() {
        return List.copyOf(usuarios);
    }

   public void exigir(PerfilUsuario... permitidos) {
    Usuario atual = usuarioAtual;

    if (atual == null) {
        throw new AcessoNegadoException("Nenhum usuário autenticado.");
    }

    for (PerfilUsuario p : permitidos) {
        if (atual.getPerfil() == p) {
            return;
        }
    }

    throw new AcessoNegadoException(
        "Perfil " + atual.getPerfil() + " não autorizado para esta ação."
    );
}

    public synchronized void encerrarSessao() {
    usuarioAtual = null;
    }
}
