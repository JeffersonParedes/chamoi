package pe.edu.chamoi.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Anotación para marcar métodos del negocio cuyos eventos deben ser auditados
 * automáticamente por medio del aspecto de Spring AOP {@link pe.edu.chamoi.aspect.AuditoriaAspect}.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Auditable {

    /**
     * Nombre normalizado de la acción (ej: REGISTRO_USUARIO, CAMBIO_ESTADO_USUARIO, SOLICITUD_ANALISIS).
     */
    String accion();

    /**
     * Entidad del dominio afectada (ej: Usuario, Analisis, PerfilAgricultor, MensajeChat).
     */
    String entidad();

    /**
     * Descripción o detalle legible de la operación.
     */
    String descripcion() default "";
}
