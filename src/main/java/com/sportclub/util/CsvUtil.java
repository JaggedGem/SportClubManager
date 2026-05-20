package com.sportclub.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class CsvUtil {

    private CsvUtil() {
    }

    public static void writeCsv(Path path, List<String> headers, List<String> rows) throws IOException {
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }
        List<String> lines = new ArrayList<>();
        lines.add(String.join(",", headers));
        lines.addAll(rows);
        Files.write(path, lines, StandardCharsets.UTF_8);
    }
}
