package net.clementlevallois.stopwords;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StopwordsRuntimeTest {

    private static final String STATIC_FILES_PROPERTY = "umigon.static.files.dir";
    private String originalStaticFilesRoot;

    @TempDir
    Path tempDir;

    @BeforeEach
    void rememberOriginalRoot() {
        originalStaticFilesRoot = System.getProperty(STATIC_FILES_PROPERTY);
        Stopwords.clearCaches();
    }

    @AfterEach
    void restoreOriginalRoot() {
        if (originalStaticFilesRoot == null) {
            System.clearProperty(STATIC_FILES_PROPERTY);
        } else {
            System.setProperty(STATIC_FILES_PROPERTY, originalStaticFilesRoot);
        }
        Stopwords.clearCaches();
    }

    @Test
    void completeLanguageListsReachTheRemover() {
        System.setProperty(STATIC_FILES_PROPERTY, siblingStaticFilesRoot().toString());
        for (String language : Set.of("en", "es", "fr")) {
            StopWordsRemover remover = new StopWordsRemover(1, language);
            for (String word : Stopwords.getStopWords(language).get("long")) {
                if (word.matches("[a-z]+")) {
                    assertTrue(remover.shouldItBeRemoved(word), language + ": " + word);
                }
            }
        }
    }

    @Test
    void shouldRemoveFrenchStopwordsWhenUsingSourceLayout() {
        System.setProperty(STATIC_FILES_PROPERTY, siblingStaticFilesRoot().toString());

        StopWordsRemover remover = new StopWordsRemover(3, "fr");

        assertTrue(remover.shouldItBeRemoved("dans"));
        assertTrue(remover.shouldItBeRemoved("cette"));
        assertTrue(remover.shouldItBeRemoved("dans cette"));
    }

    @Test
    void shouldLoadStopwordsFromTargetClassesLayout() throws IOException {
        Path targetStopwordsDir = tempDir.resolve("target/classes/net/clementlevallois/umigon/stopwords");
        Files.createDirectories(targetStopwordsDir);
        copyStopwordFile("fr.txt", targetStopwordsDir);
        copyStopwordFile("fr_short.txt", targetStopwordsDir);

        System.setProperty(STATIC_FILES_PROPERTY, tempDir.toString());

        StopWordsRemover remover = new StopWordsRemover(3, "fr");

        assertTrue(remover.shouldItBeRemoved("dans"));
        assertTrue(remover.shouldItBeRemoved("cette"));
        assertTrue(remover.shouldItBeRemoved("dans cette"));
    }

    @Test
    void shouldIgnoreMissingOptionalShortListWhenMainListExists() throws IOException {
        Path targetStopwordsDir = tempDir.resolve("target/classes/net/clementlevallois/umigon/stopwords");
        Files.createDirectories(targetStopwordsDir);
        Files.writeString(targetStopwordsDir.resolve("xx.txt"), "dans\ncette\n");

        System.setProperty(STATIC_FILES_PROPERTY, tempDir.toString());

        Map<String, Set<String>> stopWords = assertDoesNotThrow(() -> Stopwords.getStopWords("xx"));

        assertTrue(stopWords.get("long").contains("dans"));
        assertTrue(stopWords.get("long").contains("cette"));
    }

    @Test
    void shouldFailClearlyWhenStaticFilesRootInvalid() {
        Path invalidRoot = tempDir.resolve("missing-stopwords-root");
        System.setProperty(STATIC_FILES_PROPERTY, invalidRoot.toString());

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> Stopwords.getStopWords("fr"));

        assertTrue(exception.getMessage().contains("umigon.static.files.dir"));
        assertTrue(exception.getMessage().contains("fr.txt"));
        assertTrue(exception.getMessage().contains(invalidRoot.toString()));
    }

    private Path siblingStaticFilesRoot() {
        return Path.of(System.getProperty("user.dir")).getParent().resolve("umigon-static-files");
    }

    private void copyStopwordFile(String fileName, Path targetDirectory) throws IOException {
        Path source = siblingStaticFilesRoot()
                .resolve("src/main/resources/net/clementlevallois/umigon/stopwords")
                .resolve(fileName);
        Files.copy(source, targetDirectory.resolve(fileName));
    }
}
