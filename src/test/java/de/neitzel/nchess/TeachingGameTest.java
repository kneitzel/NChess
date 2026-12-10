package de.neitzel.nchess;

import java.io.IOException;

import org.junit.jupiter.api.Test;

/** Checks the actual packaged teaching data using the headless study and persistence APIs. */
final class TeachingGameTest {

    /** Creates the test suite. */
    TeachingGameTest() {
    }

    /**
     * Verifies the opening, defensive tactic, exact rook ending and complete document export.
     *
     * @throws IOException if packaged data or a temporary document cannot be accessed
     */
    @Test
    void validatesBundledStudyWithoutTheJavaFxToolkit() throws IOException {
        var study = new StudyViewModel();
        study.open(TeachingGame.load());
        DesktopChecks.verifyLesson(study);
    }
}
