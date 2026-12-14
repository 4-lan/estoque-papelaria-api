package br.com.papelaria.estoque.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ProdutoNotFoundException.class)
    public ResponseEntity<String> tratarProdutoNotFound(
            ProdutoNotFoundException ex
    ) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ex.getMessage());
    }

    @ExceptionHandler(MovimentacaoNotFoundException.class)
    public ResponseEntity<String> tratarMovimentacaoNotFound(
            MovimentacaoNotFoundException ex
    ) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ex.getMessage());
    }

    @ExceptionHandler(CategoryNotFoundException.class)
    public ResponseEntity<String> tratarCategoryNotFound(
            CategoryNotFoundException ex
    ) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> tratarIllegalArgumentException(
            IllegalArgumentException ex
    ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ex.getMessage());
    }

    @ExceptionHandler(UsuarioNotFoundException.class)
    public ResponseEntity<String> tratarUsuarioNotFound(
            UsuarioNotFoundException ex
    ) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ex.getMessage());
    }

    @ExceptionHandler(VendaNotFoundException.class)
    public ResponseEntity<String> tratarVendaNotFound(
            VendaNotFoundException ex
    ) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ex.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<String> tratarConflictException(
            ConflictException ex
    ){
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ex.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<String> tratarDataIntegrityViolation(
            DataIntegrityViolationException ex
    ) {

        Throwable causa = ex.getMostSpecificCause();

        if (causa instanceof java.sql.SQLException sqlException) {

            String sqlState = sqlException.getSQLState();

            if ("23505".equals(sqlState)) {
                return ResponseEntity
                        .status(HttpStatus.CONFLICT)
                        .body("Já existe um registro com os dados informados.");
            }

            if ("23503".equals(sqlState)) {
                return ResponseEntity
                        .status(HttpStatus.CONFLICT)
                        .body("A operação não pode ser realizada devido a registros vinculados.");
            }
        }

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Não foi possível concluir a operação.");
    }
}
