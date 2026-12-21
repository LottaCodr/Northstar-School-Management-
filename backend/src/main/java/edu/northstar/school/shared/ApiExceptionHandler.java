package edu.northstar.school.shared;

import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import java.time.Instant;
import java.util.*;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
    public record ApiError(Instant timestamp,int status,String error,String message,Map<String,String> fields){}
    @ExceptionHandler(NotFoundException.class) public ResponseEntity<ApiError> notFound(NotFoundException e){return response(HttpStatus.NOT_FOUND,e.getMessage(),Map.of());}
    @ExceptionHandler(ConflictException.class) public ResponseEntity<ApiError> conflict(ConflictException e){return response(HttpStatus.CONFLICT,e.getMessage(),Map.of());}
    @ExceptionHandler(Exception.class) public ResponseEntity<ApiError> unexpected(Exception e){return response(HttpStatus.INTERNAL_SERVER_ERROR,"An unexpected error occurred",Map.of());}
    @Override protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,HttpHeaders headers,HttpStatusCode status,WebRequest request){Map<String,String> fields=new LinkedHashMap<>();ex.getBindingResult().getFieldErrors().forEach(error->fields.putIfAbsent(error.getField(),error.getDefaultMessage()));return new ResponseEntity<>(new ApiError(Instant.now(),400,"Bad Request","Request validation failed",fields),headers,HttpStatus.BAD_REQUEST);}
    private ResponseEntity<ApiError> response(HttpStatus status,String message,Map<String,String> fields){return ResponseEntity.status(status).body(new ApiError(Instant.now(),status.value(),status.getReasonPhrase(),message,fields));}
}
