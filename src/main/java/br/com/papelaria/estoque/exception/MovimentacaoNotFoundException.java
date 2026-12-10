package br.com.papelaria.estoque.exception;

public class MovimentacaoNotFoundException extends RuntimeException {
    public MovimentacaoNotFoundException(String message) {
        super(message);
    }
}
