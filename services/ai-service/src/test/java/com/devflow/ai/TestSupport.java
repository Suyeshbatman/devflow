package com.devflow.ai;

import java.time.Duration;

public final class TestSupport {

    private TestSupport() {
    }

    // [INTERFACE] A functional interface whose method may throw checked exceptions.
    @FunctionalInterface
    public interface Check {
        void run() throws Exception;
    }

    // [STATIC METHOD] Retry the check until it passes, or rethrow the last AssertionError at the timeout.
    public static void eventually(Duration timeout, Check check) throws Exception {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (true) {
            try {
                check.run();
                return;
            } catch (AssertionError notYet) {
                if (System.nanoTime() > deadline) {
                    throw notYet;
                }
                Thread.sleep(200);
            }
        }
    }

    // [CONSTANT] A diff with 5 files, one of each status:
    //   App.java     MODIFIED +3/-1   (including "+++x;": an ADDED line of code that starts with "++")
    //   New.java     ADDED    +2/-0
    //   old.txt      DELETED  +0/-1
    //   Renamed.java RENAMED  +0/-0
    //   logo.png     BINARY   +0/-0
    public static final String SAMPLE_DIFF = String.join("\n",
            "diff --git a/src/App.java b/src/App.java",
            "index 1111111..2222222 100644",
            "--- a/src/App.java",
            "+++ b/src/App.java",
            "@@ -1,3 +1,5 @@",
            " public class App {",
            "-    int a = 1;",
            "+    int a = 2;",
            "+    int b = 3;",
            "+++x;",
            " }",
            "diff --git a/src/New.java b/src/New.java",
            "new file mode 100644",
            "index 0000000..3333333",
            "--- /dev/null",
            "+++ b/src/New.java",
            "@@ -0,0 +1,2 @@",
            "+class New {",
            "+}",
            "diff --git a/old.txt b/old.txt",
            "deleted file mode 100644",
            "index 4444444..0000000",
            "--- a/old.txt",
            "+++ /dev/null",
            "@@ -1 +0,0 @@",
            "-bye",
            "diff --git a/Old.java b/Renamed.java",
            "similarity index 100%",
            "rename from Old.java",
            "rename to Renamed.java",
            "diff --git a/logo.png b/logo.png",
            "Binary files a/logo.png and b/logo.png differ");
}