package com.bruna.gamelib.exception;

public class RawgIndisponivelException extends RuntimeException {
    public RawgIndisponivelException() {
        super("Configure RAWG_API_KEY e reinicie a aplicação para usar a RAWG.");
    }
}
