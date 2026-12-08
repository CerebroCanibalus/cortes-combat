package com.cortes.combat.particle;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El remate de los guanteletes dibuja <b>su</b> arte, y no el punetazo comun.
 *
 * <p><b>El agujero que este guard cierra.</b> El cuarto golpe pega el doble y derriba, y se
 * dibujaba con la misma tira que los otros tres: el jugador podia leer el dano y no ver por que.
 * El arte existe (`gauntlet_combo_hit.png`), pero <b>un PNG que nadie nombra es un archivo en
 * disco</b>: hace falta la fila en {@code SlashSprite}, la entrada en {@code slash.json} y la
 * rama en `CombatEngine` que lo elige en el cuarto golpe. (o_o)</p>
 *
 * <p>Se mira la FORMA y no el nombre: un {@code if (false && finisher)} dejaria el nombre en el
 * archivo y la puerta abierta. Es la leccion que este proyecto ya pago tres veces. (^_^)</p>
 */
class GloveComboSpriteWiringTest {

    private static String code(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }

    @Test
    @DisplayName("the finisher picks its own sprite, gated on the finisher and the profile")
    void theFinisherPicksItsOwnSprite() {
        String engine = code("src/main/java/com/cortes/combat/attack/CombatEngine.java");
        assertTrue(engine.contains("booleanfirstCut,booleanfinisher)"),
                "**`spawnSlash` tiene que recibir el remate**: preguntarlo adentro despues del "
                        + "golpe da falso, porque la cadena ya avanzo");
        assertTrue(engine.contains("finisher&&stats.profile()==WeaponProfile.GUANTES"),
                "la rama del remate no pregunta las dos cosas: el remate Y que sea el par");
        assertTrue(engine.contains("SlashSprite.GLOVE_COMBO"),
                "**el remate no nombra su arte**: cae en el punetazo comun y el cuarto golpe se "
                        + "dibuja como uno mas");
        assertTrue(engine.contains("spawnSlash(player,target,stats,chargeRatio,i==0,finisher)"),
                "la llamada no le pasa el remate a `spawnSlash`");
    }

    @Test
    @DisplayName("every melee slash leaves a line, and the debug of the config turns it on")
    void theSlashSaysWhereItWasDrawn() {
        // **El guard del reporte "no veo la particula".** Un tajo que no se dibujo y uno que se
        // dibujo donde no se lee son identicos desde afuera, y el proyecto ya pago dos launches
        // adivinando entre los dos. La linea del sprite con la distancia al ojo es el dato que los
        // separa, y tiene que salir sin que nadie escriba un comando antes de golpear. (o_o)
        String particles = code("src/main/java/com/cortes/combat/particle/SlashParticles.java");
        assertTrue(particles.contains("trace(attacker,sprite,point,target)"),
                "**el tajo no deja linea**: el proximo reporte vuelve a ser una adivinanza");
        int calls = particles.split("trace\\(attacker,sprite,point,target\\)", -1).length - 1;
        assertTrue(calls >= 2, "el golpe simple y el doble tienen que dejar la misma linea; hay "
                + calls);
        assertTrue(particles.contains("CombatTrace.on()"),
                "la linea no pregunta la traza: o no sale nunca, o sale siempre");
        assertTrue(particles.contains("\"slash\"+sprite"),
                "la linea no nombra el sprite: el dato que importa es CUAL tira se dibujo");
        assertTrue(particles.contains("bloquesdelojo"),
                "la linea no dice la distancia: a que distancia salio es lo que explica el reporte");

        String trace = code("src/main/java/com/cortes/combat/CombatTrace.java");
        assertTrue(trace.contains("ServerConfig.debug()"),
                "**la traza no la enciende el debug de la config**: el playtest tendria que "
                        + "acordarse de /cc trace antes de golpear, y el golpe ya paso");
        assertTrue(trace.contains("if(on()){"),
                "`server` no escribe con la puerta nueva: la linea del tajo no sale");
    }

    @Test
    @DisplayName("both art files ship, and the combo one is in the list and the JSON")
    void theArtShips() {
        for (String name : new String[]{"gauntlet_hit", "gauntlet_combo_hit"}) {
            Path png = Path.of("src", "main", "resources", "assets", "cortescombat", "textures",
                    "particle", name + ".png");
            assertTrue(Files.exists(png), "**falta " + name + ".png**");
        }
        assertTrue(code("src/main/java/com/cortes/combat/particle/SlashSprite.java")
                        .contains("\"gauntlet_combo_hit\""),
                "el nombre no esta en SlashSprite.SPRITES");
        assertTrue(code("src/main/resources/assets/cortescombat/particles/slash.json")
                        .contains("cortescombat:gauntlet_combo_hit"),
                "el nombre no esta en slash.json: el atlas no lo cuece y el remate dibuja nada");
    }
}
