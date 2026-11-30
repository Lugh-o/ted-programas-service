package com.ucsal.ted.programas.api;

import com.ucsal.ted.programas.infraestrutura.integracao.ServicoIndisponivelException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validacao(MethodArgumentNotValidException error) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Revise os campos informados");
        problem.setProperty("campos", error.getBindingResult().getFieldErrors().stream()
                .map(field -> field.getField() + ": " + field.getDefaultMessage()).toList());
        return problem;
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail concorrencia() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Cadastro alterado por outra operação; consulte os dados novamente");
    }

    @ExceptionHandler(ServicoIndisponivelException.class)
    ProblemDetail indisponivel() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Serviço dependente indisponível; tente novamente");
    }
}
