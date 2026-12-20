package com.bruna.gamelib.security;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class UsuarioAtual {
    public long id() {
        return Long.parseLong(SecurityContextHolder.getContext().getAuthentication().getName());
    }
}
