package luis122448.platformtraining.application.domain.constant;

public class ErrorMessages {

    // Technical details (go to logMessage)
    public static final String CLASS_NOT_FOUND = "THE CLASS [%s] NOT EXISTS!";
    public static final String USER_CLASS_NOT_FOUND = "THE USER [%s] IS NOT REGISTERED IN THE CLASS [%s]";
    public static final String TEACHER_CLASS_NOT_FOUND = "THE TEACHER REGISTERED IN CLASS [%s] DOES NOT EXISTS!";
    public static final String USER_COURSE_NOT_FOUND = "THE USER [%s] IS NOT REGISTERED IN THE COURSE [%s]";

    // User facing messages
    public static final String MODULE_NOT_FOUND_MESSAGE = "El módulo solicitado no existe";
    public static final String COURSE_NOT_FOUND_MESSAGE = "El curso solicitado no existe";
    public static final String CLASS_NOT_FOUND_MESSAGE = "La clase solicitada no existe";
    public static final String TEACHER_NOT_FOUND_MESSAGE = "No se encontró el docente asignado";
    public static final String EXAM_NOT_FOUND_MESSAGE = "El examen solicitado no existe";
}
