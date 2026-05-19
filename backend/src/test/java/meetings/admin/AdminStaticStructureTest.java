package meetings.admin;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AdminStaticStructureTest {

    private static final Path MAIN_SOURCE = Path.of("src/main/java");

    @Test
    void adminDashboardPackageMustNotExist() {
        Path dashboardPackage = MAIN_SOURCE.resolve("meetings/admin/dashboard");

        assertThat(Files.exists(dashboardPackage)).isFalse();
    }

    @Test
    void adminControllerModelClassesMustUseRequestOrResponseSuffix() throws IOException {
        List<Path> modelFiles = javaFilesUnder("meetings/admin", "controller/model");

        assertThat(modelFiles)
                .allSatisfy(file -> assertThat(file.getFileName().toString())
                        .matches(".*(Request|Response)\\.java$"));
    }

    @Test
    void adminServiceModelClassesMustUseDtoSuffix() throws IOException {
        List<Path> modelFiles = javaFilesUnder("meetings/admin", "service/model");

        assertThat(modelFiles)
                .allSatisfy(file -> assertThat(file.getFileName().toString())
                        .endsWith("Dto.java"));
    }

    @Test
    void adminControllersMustNotImportDashboardPackage() throws IOException {
        List<Path> controllerFiles = javaFilesUnder("meetings/admin", "controller");

        String forbiddenDashboardPackage = "meetings.admin." + "dashboard";

        assertThat(controllerFiles)
                .allSatisfy(file -> assertThat(Files.readString(file))
                        .doesNotContain(forbiddenDashboardPackage));
    }

    private List<Path> javaFilesUnder(String packagePath, String requiredSegment) throws IOException {
        Path root = MAIN_SOURCE.resolve(packagePath);
        if (Files.notExists(root)) {
            return List.of();
        }

        try (var stream = Files.walk(root)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> path.toString().contains(requiredSegment))
                    .toList();
        }
    }
}
