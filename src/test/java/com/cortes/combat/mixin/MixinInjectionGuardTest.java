package com.cortes.combat.mixin;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guard textual: toda anotacion de inyeccion de Mixin declara {@code require = N} de forma
 * explicita. Sin el atributo, Mixin usa {@code require = 1} por defecto y un conflicto con
 * otro mod (Punchy, Opposing Force, Clockwork) que gane el mismo target deja el redirect sin
 * invocaciones -> InjectionError y el mod no arranca. Declararlo obliga a decidir si es
 * esencial (N >= 1, crashea si no aplica) u opcional (N = 0, se salta sin romper).
 */
class MixinInjectionGuardTest {

    private static final String[] ROOTS = {"src/main/java", "src/v120/java"};

    private static final String[] ANNOTATIONS = {
            "@Redirect", "@Inject", "@ModifyArg", "@ModifyVariable", "@ModifyConstant"
    };

    private static String stripComments(String source) {
        return source.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
    }

    @Test
    @DisplayName("every mixin injection declares require = explicitly")
    void everyInjectionDeclaresRequire() {
        List<String> offenders = new ArrayList<>();
        for (String root : ROOTS) {
            Path base = Path.of(root);
            if (!Files.exists(base)) continue;
            List<Path> files = new ArrayList<>();
            try (Stream<Path> walk = Files.walk(base)) {
                walk.filter(p -> p.toString().endsWith(".java")).forEach(files::add);
            } catch (IOException e) {
                throw new AssertionError("could not walk " + base, e);
            }
            for (Path path : files) {
                String code;
                try {
                    code = stripComments(Files.readString(path, StandardCharsets.UTF_8));
                } catch (IOException e) {
                    throw new AssertionError("could not read " + path, e);
                }
                int i = 0;
                while (true) {
                    int idx = -1;
                    String foundAnn = null;
                    for (String ann : ANNOTATIONS) {
                        int pos = code.indexOf(ann, i);
                        if (pos >= 0 && (idx < 0 || pos < idx)) {
                            idx = pos;
                            foundAnn = ann;
                        }
                    }
                    if (idx < 0) break;
                    // find '(' after annotation
                    int p = code.indexOf('(', idx + foundAnn.length());
                    if (p < 0) { i = idx + foundAnn.length(); continue; }
                    // find matching close paren
                    int depth = 1;
                    int j = p + 1;
                    boolean inStr = false;
                    boolean esc = false;
                    while (j < code.length() && depth > 0) {
                        char ch = code.charAt(j);
                        if (inStr) {
                            if (esc) esc = false;
                            else if (ch == '\\') esc = true;
                            else if (ch == '"') inStr = false;
                        } else {
                            if (ch == '"') inStr = true;
                            else if (ch == '(') depth++;
                            else if (ch == ')') depth--;
                        }
                        j++;
                    }
                    String body = code.substring(p + 1, j - 1);
                    if (!body.matches("(?s).*require\\s*=.*")) {
                        offenders.add(base.relativize(path).toString().replace('\\', '/') + " (" + foundAnn + ")");
                    }
                    i = j;
                }
            }
        }
        assertTrue(offenders.isEmpty(),
                "estos mixins tienen una inyeccion sin `require =`: " + offenders
                        + " -- declara require = 0 (opcional/compat) o require = N (esencial)");
    }
}