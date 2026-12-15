package com.cortes.combat.special;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El libro del Manyfold: codigo uno en todas las paginas, codigo dos solo en la final. (o_o)
 */
class ManyfoldBookTest {

    @Test
    @DisplayName("el primer codigo se repite en todo el libro y el segundo solo sale al final")
    void theFirstCodeRepeatsAndTheSecondIsLast() {
        List<String> pages = ManyfoldBook.pages();
        assertEquals(ManyfoldBook.PAGE_COUNT, pages.size());
        assertTrue(pages.size() >= 10, "son muchas paginas");
        for (int i = 0; i < pages.size() - 1; i++) {
            assertEquals(ManyfoldBook.CODE_ONE, pages.get(i), "pagina " + (i + 1));
            assertFalse(pages.get(i).contains(ManyfoldBook.CODE_TWO),
                    "el segundo codigo no puede aparecer antes de la pagina final");
        }
        String last = pages.get(pages.size() - 1);
        assertTrue(last.contains(ManyfoldBook.CODE_ONE),
                "el primero se repite en TODO el libro, tambien en la final");
        assertTrue(last.endsWith(ManyfoldBook.CODE_TWO),
                "el segundo solo sale en la pagina final");
    }

    @Test
    @DisplayName("los dos codigos del Manyfold son los escritos, con la clave y los dos pliegues")
    void theTwoCodesAreTheWrittenOnes() {
        assertTrue(ManyfoldBook.CODE_ONE.contains("package net.manyfold.core;"));
        assertTrue(ManyfoldBook.CODE_ONE.contains("private static final double X = 0.0 / 0.0;"));
        assertTrue(ManyfoldBook.CODE_ONE.contains(
                "private static final byte[] CLAVE = \"Manyfold\".getBytes();"));
        assertTrue(ManyfoldBook.CODE_ONE.contains("(byte)0x19, (byte)0x24, (byte)0x4E, (byte)0x3C,"));
        assertTrue(ManyfoldBook.CODE_ONE.contains("[Manyfold] pliegue ausente en (\" + X + \", \" + Y + \")\""));
        assertTrue(ManyfoldBook.CODE_TWO.contains("(byte)0x14, (byte)0x20, (byte)0x4E, (byte)0x2D,"));
        assertTrue(ManyfoldBook.CODE_TWO.contains("(byte)0x22, (byte)0x20"));
        assertFalse(ManyfoldBook.CODE_ONE.contains("(byte)0x14"),
                "los dos pliegues son distintos");
        assertEquals("Manyfold", ManyfoldBook.TITLE);
        assertEquals("Manyfold", ManyfoldBook.AUTHOR);
    }
}
