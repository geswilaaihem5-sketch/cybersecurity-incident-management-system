package cims;

/** Small helper shared by the test classes: compares values and counts the results. */
public final class Checks {
    private static int passed = 0;
    private static int failed = 0;

    private Checks() {
    }

    public static void check(String name, Object expected, Object actual) {
        if (expected.equals(actual)) {
            passed++;
            System.out.println("PASS  " + name);
        } else {
            failed++;
            System.out.println("FAIL  " + name + ": expected <" + expected + "> but was <" + actual + ">");
        }
    }

    /** Runs code that must be rejected as bad input and compares the error message. */
    public static void checkRejected(String name, String expectedMessage, Runnable action) {
        checkRejected(name, IllegalArgumentException.class, expectedMessage, action);
    }

    /** Runs code that must fail with exactly this type of exception and this message. */
    public static void checkRejected(String name, Class<? extends RuntimeException> expectedType,
                                     String expectedMessage, Runnable action) {
        String expected = expectedType.getSimpleName() + ": " + expectedMessage;
        try {
            action.run();
            check(name, expected, "no exception");
        } catch (RuntimeException e) {
            check(name, expected, e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    /** Prints the totals and ends with an error code if anything failed. */
    public static void finish() {
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
