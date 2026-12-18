package cims.util;

import java.util.Locale;

/** Creates ids with a prefix and a rising number, for example INC-001, INC-002. */
public class IdGenerator {
    private final String prefix;
    private int lastNumber = 0;

    public IdGenerator(String prefix) {
        this.prefix = InputValidator.requireText(prefix, "Prefix");
    }

    /** Returns the next free id. It stays the same until markUsed() is called. */
    public String nextId() {
        return String.format(Locale.ROOT, "%s-%03d", prefix, lastNumber + 1);
    }

    /** Confirms that the next free id has been used. Not called after an error, so no number is lost. */
    public void markUsed() {
        lastNumber++;
    }

    /** Returns the number of the last used id, or 0 if none was used. */
    public int getLastNumber() {
        return lastNumber;
    }

    /** Continues after this number, for example after loading saved data. */
    public void continueAfter(int number) {
        lastNumber = number;
    }
}
