package de.neitzel.nchess;

import java.io.File;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassTransform;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.MethodTypeDesc;
import java.nio.file.Files;
import java.nio.file.Path;
import javafx.stage.DirectoryChooser;
import javafx.stage.Window;
import javafx.stage.FileChooser;

/** Supplies a chosen directory to the real dialog in the isolated test class path. */
public final class ChooserFixture {
    /** Directory explicitly selected by the test. */
    static File selected;
    /** Number of native chooser calls replaced during this scenario. */
    static int calls;

    /** Utility class. */
    private ChooserFixture() { }

    /**
     * Returns the path selected by the fixture.
     * @param chooser configured native dialog
     * @param owner live parent
     * @return test directory
     */
    public static File showDialog(DirectoryChooser chooser, Window owner) {
        DesktopProbe.check(owner.isShowing() && !chooser.getTitle().isBlank(), "Missing chooser owner or title");
        calls++;
        return selected;
    }

    /**
     * Supplies an open selection or cancellation.
     * @param chooser configured native dialog
     * @param owner live parent
     * @return test file or null
     */
    public static File showOpenDialog(FileChooser chooser, Window owner) {
        DesktopProbe.check(owner.isShowing() && "Spielstand öffnen".equals(chooser.getTitle()), "Open chooser");
        calls++;
        return selected;
    }

    /**
     * Supplies a save selection or cancellation.
     * @param chooser configured native dialog
     * @param owner live parent
     * @return test destination or null
     */
    public static File showSaveDialog(FileChooser chooser, Window owner) {
        DesktopProbe.check(owner.isShowing() && "Spielstand speichern".equals(chooser.getTitle()), "Save chooser");
        calls++;
        return selected;
    }

    /**
     * Redirects only the native chooser invocation in a temporary copy of the packaged class.
     * @param args temporary class directory and target class
     * @throws Exception on unreadable or incompatible input
     */
    public static void main(String[] args) throws Exception {
        String resource = "de/neitzel/nchess/" + args[1] + ".class";
        var api = ClassFile.of();
        try (var input = ChooserFixture.class.getClassLoader().getResourceAsStream(resource)) {
            var model = api.parse(input.readAllBytes());
            var fixture = ClassDesc.of(ChooserFixture.class.getName());
            var bytes = api.transformClass(model, ClassTransform.transformingMethodBodies((code, element) -> {
                if (element instanceof InvokeInstruction call
                        && ((call.owner().asInternalName().equals("javafx/stage/DirectoryChooser")
                        && call.name().equalsString("showDialog"))
                        || (call.owner().asInternalName().equals("javafx/stage/FileChooser")
                        && (call.name().equalsString("showOpenDialog") || call.name().equalsString("showSaveDialog"))))) {
                    code.invokestatic(fixture, call.name().stringValue(), MethodTypeDesc.ofDescriptor(
                            call.type().stringValue()).insertParameterTypes(0, call.owner().asSymbol()));
                } else {
                    code.with(element);
                }
            }));
            Files.write(Path.of(args[0]).resolve(resource), bytes);
        }
    }
}
