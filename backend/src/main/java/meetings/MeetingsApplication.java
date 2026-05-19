package meetings;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Entry point class for the Meetings application.
 * 
 * <p>
 * This class is responsible for starting the Spring Boot application.
 * The {@code @SpringBootApplication} annotation indicates that this class is
 * the main application class,
 * providing features such as auto-configuration, component scanning, and
 * configuration class activation.
 * 
 * <p>
 * The application runs in different modes based on the {@code APP_MODE}
 * environment variable:
 * <ul>
 * <li>{@code api}: REST API server mode</li>
 * <li>{@code worker}: Asynchronous task processing mode</li>
 * <li>{@code scheduler}: Periodic task scheduler mode</li>
 * <li>{@code migrate}: Database migration-only mode</li>
 * </ul>
 */
@SpringBootApplication
@EnableAsync
public class MeetingsApplication {

	/**
	 * Main method that starts the application.
	 * 
	 * <p>
	 * This method initializes the Spring Boot framework and creates the application
	 * context.
	 * The application context creates and manages all bean objects,
	 * and connects components through dependency injection.
	 * 
	 * @param args Command line arguments (currently not used)
	 */
	public static void main(String[] args) {
		SpringApplication.run(MeetingsApplication.class, args);
	}

}
