package tg.DocVers.Controller.Advice;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tg.DocVers.DTO.External.ErrorResponse;
import tg.DocVers.Exception.*;

import java.time.LocalDateTime;
import java.util.logging.Level;
import java.util.logging.Logger;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger LOGGER = Logger.getLogger(GlobalExceptionHandler.class.getName());
    // Erro 400 - Bad Request
    @ExceptionHandler(DadosInvalidosException.class)
    public ResponseEntity<Object> handleRequisicaoIncompletaException(DadosInvalidosException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), ex.getMessage(), LocalDateTime.now()));
    }

    @ExceptionHandler({SolicitacaoInvalidaException.class, IllegalArgumentException.class})
    public ResponseEntity<Object> handleSolicitacaoInvalida(Exception ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), ex.getMessage(), LocalDateTime.now()));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Object> handleArquivoGrande(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(new ErrorResponse(HttpStatus.PAYLOAD_TOO_LARGE.value(), "Arquivo excede o tamanho permitido.", LocalDateTime.now()));
    }

    // Erro 403 - Forbidden
    @ExceptionHandler(SolicitacaoNegadaException.class)
    public ResponseEntity<Object> handleSolicitacaoNegadaException(SolicitacaoNegadaException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ErrorResponse(HttpStatus.FORBIDDEN.value(), ex.getMessage(), LocalDateTime.now()));
    }

    // Erro 404 - Not Found
    @ExceptionHandler(RegistroInexistenteException.class)
    public ResponseEntity<Object> handleRegistroInexistenteException(RegistroInexistenteException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(HttpStatus.NOT_FOUND.value(), ex.getMessage(), LocalDateTime.now()));
    }

    // Erro 500 - Internal Server Error
    @ExceptionHandler(FileException.class)
    public ResponseEntity<Object> handleFileException(FileException ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR.value(), ex.getMessage(), LocalDateTime.now()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleGeneric(Exception ex) {
        LOGGER.log(Level.SEVERE, "Erro não tratado", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR.value(), "Ocorreu um erro interno.", LocalDateTime.now()));
    }

    // Erro 501 - Not Implemented
    @ExceptionHandler(DevelopingException.class)
    public ResponseEntity<Object> handleDevelopingException(DevelopingException ex) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED)
                .body(new ErrorResponse(HttpStatus.NOT_IMPLEMENTED.value(), ex.getMessage(), LocalDateTime.now()));
    }
}
