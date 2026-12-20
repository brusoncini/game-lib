package com.bruna.gamelib.exception;

public class PaginacaoInvalidaException extends RuntimeException {
    public PaginacaoInvalidaException() {
        super("Use page >= 0, size entre 1 e 100 e page × size até 2147483647.");
    }
}
