package ru.qa.qa_tools.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.qa.qa_tools.build.HashUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class MainSubprocessTest {

    private static int runMain(String... args) throws Exception {
        String cp = System.getProperty("java.class.path");
        String javaExe = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        var cmd = new ArrayList<String>();
        cmd.add(javaExe);
        cmd.add("-cp");
        cmd.add(cp);
        cmd.add("ru.qa.qa_tools.cli.Main");
        cmd.addAll(List.of(args));

        Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
        boolean finished = p.waitFor(30, TimeUnit.SECONDS);
        assertTrue(finished, "Процесс не завершился за 30 секунд");
        return p.exitValue();
    }

    @Test
    void buildOkReturns0(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("b.bin");
        byte[] content = "abc".getBytes();
        Files.write(f, content);
        String sha = HashUtils.sha256(f);
        int code = runMain("build", f.toString(),
                "--size", String.valueOf(content.length), "--sha256", sha);
        assertEquals(0, code);
    }

    @Test
    void buildFailReturns2(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("b.bin");
        Files.write(f, "abc".getBytes());
        int code = runMain("build", f.toString(), "--size", "3", "--sha256", "0".repeat(64));
        assertEquals(2, code);
    }

    @Test
    void missingLogReturns1(@TempDir Path dir) throws Exception {
        int code = runMain("logs", dir.resolve("no.log").toString());
        assertEquals(1, code);
    }

    @Test
    void dataGeneratesFileReturns0(@TempDir Path dir) throws Exception {
        Path out = dir.resolve("out.json");
        int code = runMain("data", "--count", "2", "--seed", "1", "--output", out.toString());
        assertEquals(0, code);
        assertTrue(Files.exists(out));
    }

    @Test
    void unknownCommandReturns1() throws Exception {
        assertEquals(1, runMain("unknown-cmd"));
    }
}
