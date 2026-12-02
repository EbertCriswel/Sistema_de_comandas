package com.comandas.service;

import com.comandas.domain.enums.PerfilUsuario;
import com.comandas.domain.exception.AcessoNegadoException;
import com.comandas.domain.model.Usuario;

import java.util.List;
import java.util.Objects;

/**
 * Sessão demonstrativa sem autenticação por senha (fora do escopo da v1.2).
 */
public class SessaoService {
    private final List<Usuario> usuarios;
    private volatile Usuario usuarioAtual;

    public SessaoService(List<Usuario> usuarios, Usuario inicial) {
        this.usuarios = List.copyOf(usuarios);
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

    public Usuario usuarioAtual() {
        return usuarioAtual;
    }

    public List<Usuario> usuarios() {
        return usuarios;
    }

    public void exigir(PerfilUsuario... permitidos) {
        for (PerfilUsuario p : permitidos) if (usuarioAtual.getPerfil() == p) return;
        throw new AcessoNegadoException("Perfil " + usuarioAtual.getPerfil() + " não autorizado para esta ação.");
    }
}
