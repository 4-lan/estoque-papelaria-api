package br.com.papelaria.estoque.exception;

public class UsuarioNotFoundException extends RuntimeException{
    public UsuarioNotFoundException(String mensage){
        super(mensage);
    }
}
