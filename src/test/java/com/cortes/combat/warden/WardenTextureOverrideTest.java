package com.cortes.combat.warden;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El look nuevo del Warden reemplaza el de vanilla <b>sin una linea de codigo</b>. (o_o)
 *
 * <p><b>El mecanismo es el del recurso, no el de la entidad.</b> NeoForge monta cada mod como un
 * pack de recursos por encima de vanilla, asi que un archivo en
 * {@code assets/minecraft/textures/entity/warden/} con el nombre EXACTO que pide
 * {@code WardenRenderer} gana sin mixin de render ni textura propia. Es la misma jugada que este
 * repo ya usa para los modelos de ballesta y el lingote de cobre.</p>
 *
 * <p><b>Y falla en silencio de tres formas.</b> Un archivo con el nombre mal escrito simplemente no
 * se usa (el juego cae en la de vanilla); un PNG de otro tamano rompe las UV del modelo y se ve
 * estirado; y un PNG vacio se ve igual que no tener textura. Ninguna de las tres tira un error, asi
 * que las tres se miran aca. (o_o)</p>
 */
class WardenTextureOverrideTest {

    /** La carpeta de vanilla que el mod pisa: `assets/minecraft`, no `assets/cortescombat`. (o_o) */
    private static final Path ROOT = Path.of("src", "main", "resources", "assets", "minecraft",
            "textures", "entity", "warden");

    @ParameterizedTest(name = "{0}")
    @CsvSource({
            // Los cinco nombres que WardenRenderer pide, uno por capa. (o_o)
            "warden.png",
            "warden_bioluminescent_layer.png",
            "warden_heart.png",
            "warden_pulsating_spots_1.png",
            "warden_pulsating_spots_2.png",
    })
    @DisplayName("**las cinco capas del Warden reemplazan a vanilla** con el nombre y el tamano exactos")
    void everyWardenLayerOverridesVanilla(String file) throws Exception {
        Path png = ROOT.resolve(file);
        assertTrue(Files.exists(png),
                file + ": falta, y sin el archivo el juego usa la de vanilla sin avisar");
        BufferedImage art = ImageIO.read(png.toFile());
        assertNotNull(art, file + ": no es un PNG legible");
        assertEquals(128, art.getWidth(), file + ": la textura del modelo es de 128 de ancho");
        assertEquals(128, art.getHeight(), file + ": la textura del modelo es de 128 de alto");
        assertTrue(painted(art) > 16, file + ": esta vacia (o casi), se veria igual que no tenerla");
    }

    @Test
    @DisplayName("**la capa de bioluminiscencia y la del corazon no son la del cuerpo**")
    void theLayersAreNotCopiesOfTheBody() throws Exception {
        // Las capas comparten tamano, asi que el unico error detectable desde aca es haber pegado
        // el cuerpo en una de ellas: se veria el Warden ENTERO brillando, o dos veces.
        BufferedImage body = ImageIO.read(ROOT.resolve("warden.png").toFile());
        BufferedImage glow = ImageIO.read(ROOT.resolve("warden_bioluminescent_layer.png").toFile());
        BufferedImage heart = ImageIO.read(ROOT.resolve("warden_heart.png").toFile());
        assertTrue(painted(glow) < painted(body),
                "la capa brillante tiene mas pixeles que el cuerpo: es el cuerpo pegado otra vez");
        assertTrue(painted(heart) < painted(glow),
                "el corazon no es una capa chica: parece el cuerpo o la capa brillante");
    }

    /** Pixeles con algo dibujado (alfa mayor que cero). (o_o) */
    private static int painted(BufferedImage art) {
        int count = 0;
        for (int x = 0; x < art.getWidth(); x++) {
            for (int y = 0; y < art.getHeight(); y++) {
                if ((art.getRGB(x, y) >>> 24) != 0) {
                    count++;
                }
            }
        }
        return count;
    }
}
