package com.cortes.combat.special;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * El libro que sale de un libro con pluma al caer en el Residuo Astral: dos codigos del Manyfold
 * repetidos a lo largo de muchas paginas. (o_o)
 *
 * <p><b>El primero se repite en todo el libro; el segundo solo esta en la pagina final.</b> Son
 * texto plano y viven aca (sin Minecraft) para que un test pueda compararlos contra la fuente y
 * verificar que un libro generado tiene las paginas que se esperan. (^_^)</p>
 */
public final class ManyfoldBook {

    /** Titulo del libro escrito. (o_o) */
    public static final String TITLE = "Manyfold";

    /** Autor del libro escrito. (o_o) */
    public static final String AUTHOR = "Manyfold";

    /** Cuantas paginas tiene el libro: "repetidos durante muchas paginas". (o_o) */
    public static final int PAGE_COUNT = 16;

    /** El primer codigo: el que se repite en todas las paginas. (o_o) */
    public static final String CODE_ONE = String.join("\n",
            "package net.manyfold.core;",
            "",
            "public final class Manyfold {",
            "",
            "    private static final double X = 0.0 / 0.0;",
            "    private static final double Y = 0.0 / 0.0;",
            "",
            "    private static final byte[] CLAVE = \"Manyfold\".getBytes();",
            "",
            "    private static final byte[] PLIEGUE = {",
            "        (byte)0x19, (byte)0x24, (byte)0x4E, (byte)0x3C,",
            "        (byte)0x35, (byte)0x3B, (byte)0x23, (byte)0x3D,",
            "        (byte)0x6D, (byte)0x2D, (byte)0x2B, (byte)0x20,",
            "        (byte)0x23, (byte)0x21, (byte)0x28, (byte)0x2B",
            "    };",
            "",
            "    static byte[] cifrar(byte[] claro, byte[] clave) {",
            "        byte[] out = new byte[claro.length];",
            "        for (int i = 0; i < claro.length; i++)",
            "            out[i] = (byte)(claro[i] ^ clave[i % clave.length]);",
            "        return out;",
            "    }",
            "",
            "    public static void main(String[] args) {",
            "        System.out.println(\"[Manyfold] pliegue ausente en (\" + X + \", \" + Y + \")\");",
            "        StringBuilder sb = new StringBuilder();",
            "        for (byte b : PLIEGUE) sb.append(String.format(\"%02X\", b));",
            "        System.out.println(\"[Manyfold] \" + sb);",
            "    }",
            "}");

    /** El segundo codigo: la pagina final. (o_o) */
    public static final String CODE_TWO = String.join("\n",
            "package net.manyfold.core;",
            "",
            "public final class Manyfold {",
            "",
            "    private static final double X = 0.0 / 0.0;",
            "    private static final double Y = 0.0 / 0.0;",
            "",
            "    private static final byte[] CLAVE = \"Manyfold\".getBytes();",
            "",
            "    private static final byte[] PLIEGUE = {",
            "        (byte)0x14, (byte)0x20, (byte)0x4E, (byte)0x2D,",
            "        (byte)0x23, (byte)0x4F, (byte)0x24, (byte)0x21,",
            "        (byte)0x6D, (byte)0x2D, (byte)0x2B, (byte)0x30,",
            "        (byte)0x22, (byte)0x20",
            "    };",
            "",
            "    static byte[] cifrar(byte[] claro, byte[] clave) {",
            "        byte[] out = new byte[claro.length];",
            "        for (int i = 0; i < claro.length; i++)",
            "            out[i] = (byte)(claro[i] ^ clave[i % clave.length]);",
            "        return out;",
            "    }",
            "",
            "    public static void main(String[] args) {",
            "        System.out.println(\"[Manyfold] pliegue ausente en (\" + X + \", \" + Y + \")\");",
            "        StringBuilder sb = new StringBuilder();",
            "        for (byte b : PLIEGUE) sb.append(String.format(\"%02X\", b));",
            "        System.out.println(\"[Manyfold] \" + sb);",
            "    }",
            "}");

    private ManyfoldBook() {
    }

    /**
     * Las paginas del libro: el primer codigo en todas, y en la ultima el segundo detras. (o_o)
     */
    public static List<String> pages() {
        List<String> out = new ArrayList<>(PAGE_COUNT);
        for (int i = 0; i < PAGE_COUNT - 1; i++) {
            out.add(CODE_ONE);
        }
        out.add(CODE_ONE + "\n\n" + CODE_TWO);
        return Collections.unmodifiableList(out);
    }
}
