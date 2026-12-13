package ovh.devolaie.lms.util.shell;

import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;

public class ShellConfirmations {
    public static boolean yesNoConfirm(String question) {
        LineReader reader = LineReaderBuilder.builder().build();

        String input = reader.readLine(question).trim().toLowerCase();

        if ("y".equals(input) || "yes".equals(input)) {
            return true;
        } else {
            return false;
        }
    }
}
