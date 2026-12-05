package in.carbon.ui;

import javafx.stage.Stage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Release entry point for the inherited record form and final-increment review. */
public final class D6Application extends D5Application {
    private Path demonstrationStore;

    public D6Application() {
        super(true);
    }

    @Override
    public void init() throws IOException {
        if (!getParameters().getRaw().contains("--demo")) {
            return;
        }
        Path copy = Files.createTempDirectory("footprint-lens-demo-").resolve("demo.csv");
        try (var fixture = getClass().getResourceAsStream("/in/carbon/ui/d6-demo.csv")) {
            if (fixture == null) {
                throw new IOException("The demonstration fixture is missing");
            }
            Files.copy(fixture, copy);
        } catch (IOException failure) {
            Files.deleteIfExists(copy);
            Files.deleteIfExists(copy.getParent());
            throw failure;
        }
        demonstrationStore = copy;
        System.setProperty("footprint.lens.store", copy.toString());
    }

    @Override
    public void start(Stage window) {
        super.start(window);
        if (demonstrationStore != null) {
            window.setTitle(window.getTitle() + " (synthetic demo)");
        }
    }

    @Override
    public void stop() throws IOException {
        if (demonstrationStore != null) {
            Files.deleteIfExists(demonstrationStore);
            Files.deleteIfExists(demonstrationStore.getParent());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
