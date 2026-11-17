package com.cortes.combat.support;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The source of a file with the comments taken out, for the guards that read code.
 *
 * <p><b>Why the comments have to go.</b> This project's comments name the things they
 * explain: the one that says "this goes here and not in ReactorShake" is found by a guard
 * that searches for the name at face value, and the guard falls over with the code intact.
 * Three rounds have paid that, so the guards ask for the code and not for the prose.</p>
 *
 * <p><b>And why this is one class and not nine copies.</b> The copies were the problem: the
 * naive version looked for the comment markers inside the strings, and a file with a glob in
 * a message -- {@code "config/cortescombat/weapons/*.yaml"} -- turned the rest of the file
 * into a block comment. The guard was reading a truncated file and did not know it. One
 * implementation that understands the strings is the only version that can be trusted.</p>
 */
public final class SourceCode {

    private SourceCode() {
    }

    /** The file without its comments, and with its strings untouched. */
    public static String strip(Path file) {
        try {
            return strip(Files.readString(file, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new AssertionError("source unreadable: " + file, e);
        }
    }

    /**
     * The source without its comments.
     *
     * <p><b>The strings are kept as they are</b>, and that is what makes the difference: a
     * {@code /*} inside a string is not the start of a comment, and a {@code //} inside a
     * string is not the start of a line comment. The old copies read both as comment
     * markers and swallowed the rest of the file.</p>
     */
    public static String strip(String source) {
        StringBuilder out = new StringBuilder(source.length());
        boolean block = false;
        char quote = 0;
        int i = 0;
        while (i < source.length()) {
            char c = source.charAt(i);
            char next = i + 1 < source.length() ? source.charAt(i + 1) : '\0';
            if (block) {
                if (c == '*' && next == '/') {
                    block = false;
                    i += 2;
                } else {
                    i++;
                }
                continue;
            }
            if (quote != 0) {
                out.append(c);
                if (c == '\\' && next != '\0') {
                    out.append(next);
                    i += 2;
                    continue;
                }
                if (c == quote) {
                    quote = 0;
                }
                i++;
                continue;
            }
            if (c == '"' || c == '\'') {
                quote = c;
                out.append(c);
                i++;
                continue;
            }
            if (c == '/' && next == '/') {
                while (i < source.length() && source.charAt(i) != '\n') {
                    i++;
                }
                continue;
            }
            if (c == '/' && next == '*') {
                block = true;
                i += 2;
                continue;
            }
            out.append(c);
            i++;
        }
        return out.toString();
    }
}
