package pe.edu.chamoi.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

/**
 * Configuración de Spring AOP para habilitar el tejido de aspectos
 * y proxies basados en clases (CGLIB) para la auditoría automática.
 */
@Configuration
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class AopConfig {
}
