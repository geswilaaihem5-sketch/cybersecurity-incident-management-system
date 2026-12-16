package cims.util;

import static cims.Checks.check;
import static cims.Checks.checkRejected;

import cims.Checks;

import java.util.Locale;

/** Checks the automatic ids. Run main() to execute every check. */
public class IdGeneratorTest {

    public static void main(String[] args) {
        IdGenerator incidents = new IdGenerator("INC");
        IdGenerator assets = new IdGenerator("AS");
        check("first id", "INC-001", incidents.nextId());
        check("id stays free until it is used", "INC-001", incidents.nextId());
        incidents.markUsed();
        check("second id", "INC-002", incidents.nextId());
        check("each generator counts on its own", "AS-001", assets.nextId());
        for (int i = 2; i < 1000; i++) {
            incidents.markUsed();
        }
        check("numbers above 999 still work", "INC-1000", incidents.nextId());
        checkRejected("blank prefix", "Prefix must not be empty", () -> new IdGenerator(" "));
        Locale.setDefault(Locale.forLanguageTag("ar-EG"));
        check("same digits on an Arabic computer", "AS-001", assets.nextId());
        Checks.finish();
    }
}
