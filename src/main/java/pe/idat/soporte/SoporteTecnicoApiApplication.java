package pe.idat.soporte;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
// Registra los records con @ConfigurationProperties (AppProperties) que haya en el proyecto
@ConfigurationPropertiesScan
public class SoporteTecnicoApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(SoporteTecnicoApiApplication.class, args);
	}

}
