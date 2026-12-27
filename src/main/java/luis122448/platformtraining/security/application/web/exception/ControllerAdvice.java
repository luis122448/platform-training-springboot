package luis122448.platformtraining.security.application.web.exception;

import lombok.extern.slf4j.Slf4j;
import luis122448.platformtraining.util.exception.GenericAuthServiceException;
import luis122448.platformtraining.util.exception.GenericListServiceException;
import luis122448.platformtraining.util.exception.GenericObjectServiceException;
import luis122448.platformtraining.util.object.api.ApiResponseList;
import luis122448.platformtraining.util.object.api.ApiResponseObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.NoSuchElementException;
import java.util.Optional;

import static luis122448.platformtraining.security.authentication.constant.AUTHConstant.INVALID_CREDENTIALS;

// Business errors keep the historical contract: HTTP 200 + negative "status" in the body
@Slf4j
@RestControllerAdvice
public class ControllerAdvice {

    @ExceptionHandler(value = RuntimeException.class)
    public ResponseEntity<?> runtimeExceptionHandler(Exception e){
        log.error("Unhandled error", e);
        ApiResponseObject<?> apiResponseObject = new ApiResponseObject<>(-2,"Ocurrió un error inesperado, inténtalo nuevamente", e.getMessage(), Optional.empty());
        return new ResponseEntity<>(apiResponseObject, HttpStatus.OK);
    }

    @ExceptionHandler(value = SecurityException.class)
    public ResponseEntity<?> securityExceptionHandler(SecurityException e){
        ApiResponseObject<?> apiResponseObject = new ApiResponseObject<>(-2,e.getMessage(), e.getMessage(), Optional.empty());
        return new ResponseEntity<>(apiResponseObject, HttpStatus.OK);
    }

    @ExceptionHandler(value = NoSuchElementException.class)
    public ResponseEntity<?> noSuchElementException(NoSuchElementException e){
        ApiResponseObject<?> apiResponseObject = new ApiResponseObject<>(-2,e.getMessage(), e.getMessage(), Optional.empty());
        return new ResponseEntity<>(apiResponseObject, HttpStatus.OK);
    }

    @ExceptionHandler(value = GenericAuthServiceException.class)
    public ResponseEntity<?> genericAuthServiceException(GenericAuthServiceException e){
        ApiResponseObject<?> apiResponseObject = new ApiResponseObject<>(-1, e.getMessage(), e.getLogMessage(), Optional.empty());
        return new ResponseEntity<>(apiResponseObject, HttpStatus.OK);
    }

    @ExceptionHandler(value = UsernameNotFoundException.class)
    public ResponseEntity<?> usernameNotFoundExceptionHandler(UsernameNotFoundException e){
        String logMessage = e.getCause() != null ? e.getCause().getMessage() : e.getMessage();
        if (e.getCause() instanceof GenericAuthServiceException authException && authException.getLogMessage() != null) {
            logMessage = authException.getLogMessage();
        }
        ApiResponseObject<?> apiResponseObject = new ApiResponseObject<>(-1, INVALID_CREDENTIALS, logMessage, Optional.empty());
        return new ResponseEntity<>(apiResponseObject, HttpStatus.OK);
    }

    @ExceptionHandler(value = {MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<?> badRequestException(Exception e){
        ApiResponseObject<?> apiResponseObject = new ApiResponseObject<>(-1, "La solicitud no es válida", e.getMessage(), Optional.empty());
        return new ResponseEntity<>(apiResponseObject, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(value = GenericObjectServiceException.class)
    public ResponseEntity<?> genericObjectServiceException(GenericObjectServiceException e){
        ApiResponseObject<?> apiResponseObject = new ApiResponseObject<>(-2,e.getMessage(),e.getLogMessage(),Optional.empty());
        return new ResponseEntity<>(apiResponseObject, HttpStatus.OK);
    }

    @ExceptionHandler(value = GenericListServiceException.class)
    public ResponseEntity<?> genericListServiceException(GenericListServiceException e){
        ApiResponseList<?> apiResponseList = new ApiResponseList<>(-2,e.getMessage(),e.getLogMessage(),Optional.empty());
        return new ResponseEntity<>(apiResponseList, HttpStatus.OK);
    }

}
