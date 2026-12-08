package com.cortes.combat.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Client-only settings.
 *
 * <p>Balance numbers that must be identical on both sides are not here: those live in data
 * components, so a datapack can change them and both the client and the server agree. What is
 * here is only what genuinely belongs to one player's screen.</p>
 */
public final class ClientConfig {

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec SPEC;

    /**
     * The FOV the game starts at. Vanilla ships 70, which reads as looking down a drainpipe.
     *
     * <p>This is a <em>starting</em> value, not an override: it is applied only while the option
     * is still sitting at the vanilla default, so a player who later picks their own number
     * keeps it forever.</p>
     */
    public static final ModConfigSpec.IntValue STARTING_FOV;

    /**
     * Whether anything in the mod may move the camera.
     *
     * <p>A camera that rocks on its own is the classic motion-sickness trigger, and this project
     * treats every screen effect as something a player can switch off.</p>
     *
     * <p><b>One key for both shakes, and that is the point.</b> It used to be
     * {@code reactorShake} and only the nether star read it, which meant the orb's blast would
     * have gone on moving the camera for a player who had explicitly asked it not to. The
     * complaint this key answers is "the camera moves on its own" -- it does not know which
     * explosion moved it, and neither should the setting. Off costs the rumble and nothing else:
     * the particles, the sound and the countdown all stay.</p>
     */
    public static final ModConfigSpec.BooleanValue CAMERA_SHAKE;

    /** Master toggle for the viewmodel animation (motion sickness). */
    public static final ModConfigSpec.BooleanValue VIEW_MODEL_MOTION;

    /** The red damage flash (vignette is separate and always on). */
    public static final ModConfigSpec.BooleanValue DAMAGE_FLASH;

    /** Debug flag, exposed as config so it can be flipped without recompiling. */
    public static final ModConfigSpec.BooleanValue DEBUG;

    /** Multiplier on every camera-shake impulse: 0 turns them off, 2 doubles them. */
    public static final ModConfigSpec.DoubleValue SHAKE_INTENSITY;

    /** Whether the combat crosshair replaces the vanilla one (vanilla is drawn as fallback). */
    public static final ModConfigSpec.BooleanValue HUD_CROSSHAIR;

    /** The thin cooldown bracket line around the crosshair. */
    public static final ModConfigSpec.BooleanValue HUD_COOLDOWN_BRACKETS;

    /** The guard-hit orbs above the crosshair. */
    public static final ModConfigSpec.BooleanValue HUD_GUARD_ORBS;

    /** The charge bar under the crosshair (both slots: the hit charge and the arcane one). */
    public static final ModConfigSpec.BooleanValue HUD_CHARGE_BAR;

    /**
     * The small bar under the crosshair that shows the off hand's weapon getting ready.
     *
     * <p><b>Un widget con su propio toggle, como todos los del HUD.</b> Un widget que el
     * jugador no puede apagar es un widget que el jugador va a quejarse.</p>
     */
    public static final ModConfigSpec.BooleanValue HUD_OFFHAND_BAR;

    /** Size multiplier on the crosshair art. 1.0 is the drawn size. */
    public static final ModConfigSpec.DoubleValue HUD_CROSSHAIR_SIZE;

    /** Resting tint, as {@code #RRGGBB}. White is the art's own colour. */
    public static final ModConfigSpec.ConfigValue<String> HUD_CROSSHAIR_COLOR;

    /** Tint while a target is in reach. White keeps the shape the only difference. */
    public static final ModConfigSpec.ConfigValue<String> HUD_CROSSHAIR_AIM_COLOR;

    /** Tint of the cooldown brackets while nothing is flashing. */
    public static final ModConfigSpec.ConfigValue<String> HUD_BRACKET_COLOR;

    /** Tint of the hit-charge bar. */
    public static final ModConfigSpec.ConfigValue<String> HUD_CHARGE_BAR_COLOR;

    /** Tint of the arcane (special) charge bar. */
    public static final ModConfigSpec.ConfigValue<String> HUD_ARCANE_BAR_COLOR;

    /** Whether a landed hit may shake the crosshair. Camera shake is {@link #CAMERA_SHAKE}. */
    public static final ModConfigSpec.BooleanValue HUD_CROSSHAIR_SHAKE;

    /** Whether the bars fade out after a stretch of not fighting. */
    public static final ModConfigSpec.BooleanValue HUD_HIDE_WHEN_IDLE;

    /** How long without hitting or having a target before the bars hide, in ticks. */
    public static final ModConfigSpec.IntValue HUD_HIDE_IDLE_TICKS;

    /** Whether the idle fade also takes the crosshair itself. */
    public static final ModConfigSpec.BooleanValue HUD_HIDE_CROSSHAIR_WHEN_IDLE;

    /**
     * Whether aiming a ranged weapon hides the crosshair outright.
     *
     * <p><b>The preview is the aiming aid now.</b> A bow while it draws, a charged crossbow and a
     * loaded arcabuz all put a trajectory line on screen; the crosshair is a second marker for the
     * same shot, sitting on the exact centre of the camera. (o_o)</p>
     */
    public static final ModConfigSpec.BooleanValue HUD_HIDE_CROSSHAIR_WHEN_AIMING;

    /**
     * Whether the crosshair has its own two-clock presence timer.
     *
     * <p>Two seconds after looking or attacking, ten after a hit dealt or taken. Off leaves the
     * crosshair up always, which is how it behaves before this setting existed.</p>
     */
    public static final ModConfigSpec.BooleanValue HUD_REACTIVE_CROSSHAIR;

    /** How long the crosshair stays after looking, attacking or mining, in ticks. */
    public static final ModConfigSpec.IntValue HUD_CROSSHAIR_LOOK_TICKS;

    /** How long the crosshair stays after a combat hit, in ticks. */
    public static final ModConfigSpec.IntValue HUD_CROSSHAIR_IMPACT_TICKS;

    /** Master switch for the ranged trajectory preview (the dots and the impact disc). */
    public static final ModConfigSpec.BooleanValue PROJECTILE_PREVIEW;

    /** Whether another player drawing a ranged weapon shows its direction cloud. */
    public static final ModConfigSpec.BooleanValue PROJECTILE_PREVIEW_OTHERS;

    /** The trajectory dots. Off leaves only the impact disc. */
    public static final ModConfigSpec.BooleanValue PROJECTILE_PREVIEW_DOTS;

    /** The soft disc at the impact point. Off leaves only the dots. */
    public static final ModConfigSpec.BooleanValue PROJECTILE_PREVIEW_DISC;

    /** Base alpha of your own dots and disc, 0..1. */
    public static final ModConfigSpec.DoubleValue PROJECTILE_PREVIEW_ALPHA;

    /** Alpha of the other players' preview: grey and dimmer than yours, on purpose. */
    public static final ModConfigSpec.DoubleValue PROJECTILE_PREVIEW_OTHERS_ALPHA;

    /** How far the preview is simulated, in blocks. */
    public static final ModConfigSpec.IntValue PROJECTILE_PREVIEW_MAX_BLOCKS;

    /** Distance between trajectory vertices, in blocks. Smaller is a smoother line. */
    public static final ModConfigSpec.DoubleValue PROJECTILE_PREVIEW_DOT_SPACING;

    /** Colour of the line when the trajectory does not cross a living body. */
    public static final ModConfigSpec.ConfigValue<String> PROJECTILE_PREVIEW_COLOR;

    /** Colour of the line when the trajectory crosses a living body. */
    public static final ModConfigSpec.ConfigValue<String> PROJECTILE_PREVIEW_TARGET_COLOR;

    /** Colour of another player's line and of the ghost ring of their shot. */
    public static final ModConfigSpec.ConfigValue<String> PROJECTILE_PREVIEW_OTHERS_COLOR;
    /** El rastro pixelado de las flechas. Apagado tambien saca el de vanilla. */
    public static final ModConfigSpec.BooleanValue ARROW_TRAIL;
    /** Alpha del rastro, 0..1. */
    public static final ModConfigSpec.DoubleValue ARROW_TRAIL_ALPHA;
    /** Chispas de enchanting table en el rastro de un arma encantada. */
    public static final ModConfigSpec.BooleanValue ARROW_TRAIL_ENCHANTED;
    /** El preview de la ballesta cargada, solo en combate. */
    public static final ModConfigSpec.BooleanValue CROSSBOW_PREVIEW;
    /** El preview del arcabuz: cuadrados sobre los blancos del disparo. */
    public static final ModConfigSpec.BooleanValue ARCABUZ_PREVIEW;
    /** Alpha de esos cuadrados, mucho mas bajo que el de la linea. */
    public static final ModConfigSpec.DoubleValue ARCABUZ_PREVIEW_ALPHA;
    /**
     * Bloques a la redonda que despiertan el preview de la ballesta.
     *
     * <p><b>La excepcion al reloj de combate.</b> Sin esto la linea solo aparecia cuando la mira
     * reactiva ya estaba encendida, y apuntar con la ballesta cargada mantiene ese reloj prendido
     * para siempre (o apagado, si se lo saca); ninguna de las dos es "hay un enemigo cerca". (o_o)
     */
    public static final ModConfigSpec.IntValue CROSSBOW_NEAR_BLOCKS;

    static {
        STARTING_FOV = BUILDER
                .comment("Field of view the client starts at, on the first launch that still has",
                        "the vanilla 70. If you set the FOV later in the video settings, this mod",
                        "never touches it again.")
                .defineInRange("startingFov", 90, 30, 110);

        CAMERA_SHAKE = BUILDER
                .comment("Whether the camera may be rocked: a kill, the arcabuz firing, an arrow",
                        "passing close, the nether star's overload and the pala's antimatter orb.",
                        "Turn it off for motion sickness; the sound and the particles are unaffected,",
                        "and so is the crosshair's own feedback.")
                .define("cameraShake", true);

        VIEW_MODEL_MOTION = BUILDER
                .comment("Whether the weapon's viewmodel animates (wind-up, strike, guard, charge).",
                        "Turn it off for motion sickness; the item renders in its vanilla pose and",
                        "the charge FOV effect still works.")
                .define("viewModelMotion", true);

        DAMAGE_FLASH = BUILDER
                .comment("The red flash on the screen when you take damage. The low-health vignette",
                        "is unaffected.")
                .define("damageFlash", true);

        DEBUG = BUILDER
                .comment("Enables the mod's debug logging. Off by default.")
                .define("debug", false);

        // **Secciones FX y HUD: el resto de lo que se ve y se oye, en un solo lugar.** Las cuatro
        // llaves de arriba no se MUEVEN a secciones: ya hay config guardada con ellas en la raiz,
        // y moverlas silencia las preferencias de quien ya las habia cambiado. Lo nuevo nace con
        // seccion y la razon del multiplicador y de los tres toggles esta en cada uno.
        BUILDER.push("fx");
        SHAKE_INTENSITY = BUILDER
                .comment("How strong the camera shakes are, as a multiplier on every impulse:",
                        "0.0 is off, 1.0 is the tuned default, 2.0 is double. Applies to every",
                        "shake source at once -- the kill, the arcabuz, the arrow, the reactor --",
                        "so one number answers 'todo sacude mucho o poco' without eight dials.")
                .defineInRange("shakeIntensity", 1.0, 0.0, 2.0);
        BUILDER.pop();

        BUILDER.push("hud");
        HUD_CROSSHAIR = BUILDER
                .comment("Replace the vanilla crosshair with the combat one (grows on hit, shows",
                        "aim state). With this off the vanilla crosshair is drawn instead.")
                .define("combatCrosshair", true);
        HUD_COOLDOWN_BRACKETS = BUILDER
                .comment("The thin bracket line around the crosshair that shows the attack")
                .define("cooldownBrackets", true);
        HUD_GUARD_ORBS = BUILDER
                .comment("The small orbs above the crosshair that show guard hits remaining")
                .define("guardOrbs", true);
        HUD_CHARGE_BAR = BUILDER
                .comment("The charge bar under the crosshair: the hit charge and the arcane one.",
                        "Off leaves the crosshair and the brackets, and nothing else tells you",
                        "how far the charge got.")
                .define("chargeBar", true);
        HUD_OFFHAND_BAR = BUILDER
                .comment("The small bar under the crosshair that shows the OFF HAND weapon",
                        "getting ready. Only appears when there is a weapon in the off hand,",
                        "and only in a duel (two armed hands).")
                .define("offhandBar", true);
        HUD_CROSSHAIR_SIZE = BUILDER
                .comment("How big the crosshair is drawn, as a multiplier on the art's own size.",
                        "0.5 is half, 1.0 is the drawn size, 3.0 is triple. The hit and aim growth",
                        "still multiply on top of this, so the reaction never disappears.")
                .defineInRange("crosshairSize", 1.0, 0.5, 3.0);
        HUD_CROSSHAIR_COLOR = BUILDER
                .comment("Crosshair colour while nothing is happening, as #RRGGBB (or RRGGBB).",
                        "#FFFFFF leaves the art's own colour; any value multiplies it, so a dark",
                        "colour on light art reads as a dim tint. Invalid text falls back to white.")
                .define("crosshairColor", "#FFFFFF");
        HUD_CROSSHAIR_AIM_COLOR = BUILDER
                .comment("Crosshair colour while a target is in reach, as #RRGGBB.",
                        "The aim state also changes the sprite; this is the extra half for",
                        "players who want the state to read at a glance.")
                .define("crosshairAimColor", "#FFFFFF");
        HUD_BRACKET_COLOR = BUILDER
                .comment("Cooldown bracket colour while nothing is flashing, as #RRGGBB.",
                        "A landed hit still overrides it with the hit colour: the flash is feedback,",
                        "this is the resting state.")
                .define("bracketColor", "#FFFFFF");
        HUD_CHARGE_BAR_COLOR = BUILDER
                .comment("Hit-charge bar colour, as #RRGGBB. #FFFFFF keeps the art as drawn.")
                .define("chargeBarColor", "#FFFFFF");
        HUD_ARCANE_BAR_COLOR = BUILDER
                .comment("Arcane (special) bar colour, as #RRGGBB. The default is the violet the",
                        "bar has always been.")
                .define("arcaneBarColor", "#C06BFF");
        HUD_CROSSHAIR_SHAKE = BUILDER
                .comment("Whether a landed hit may shake the crosshair a couple of pixels.",
                        "Off removes the jitter and keeps the growth and the colour flash.",
                        "The camera has its own switch: cameraShake.")
                .define("crosshairShake", true);
        HUD_HIDE_WHEN_IDLE = BUILDER
                .comment("Hide the bars (brackets, charge bar and guard orbs) after a stretch of",
                        "not hitting anything and not having a target. Off keeps them on screen",
                        "always; the delay is hideIdleTicks.")
                .define("hideWhenIdle", true);
        HUD_HIDE_IDLE_TICKS = BUILDER
                .comment("How long the BARS stay up without combat activity, in ticks.",
                        "The default is 80 (four seconds), deliberately much shorter than the",
                        "crosshair's timers: the bars are a readout, the crosshair is the aim.")
                .defineInRange("hideIdleTicks", 80, 20, 2400);
        HUD_HIDE_CROSSHAIR_WHEN_IDLE = BUILDER
                .comment("Whether the idle fade takes the crosshair too. Off by default: the",
                        "crosshair is what the player aims with, and a pointer that vanishes is",
                        "not a cleaner HUD, it is a missing pointer.")
                .define("hideCrosshairWhenIdle", false);
        HUD_HIDE_CROSSHAIR_WHEN_AIMING = BUILDER
                .comment("Hide the crosshair while you aim a ranged weapon: a bow while it draws,",
                        "a charged crossbow and a loaded arcabuz. The trajectory preview is the",
                        "aiming aid there, and two markers for the same shot clutter the centre",
                        "of the camera, which is exactly where the player looks.")
                .define("hideCrosshairWhenAiming", true);
        HUD_REACTIVE_CROSSHAIR = BUILDER
                .comment("Give the crosshair its own timer: two seconds after looking at a",
                        "target or attacking, ten seconds after a hit dealt or taken. Off keeps",
                        "the crosshair on screen at all times, as it was before this setting.")
                .define("reactiveCrosshair", true);
        HUD_CROSSHAIR_LOOK_TICKS = BUILDER
                .comment("Ticks the crosshair stays after looking at a target, attacking or",
                        "mining (20 = one second). 160 is eight seconds, four times the old value:",
                        "the crosshair is the aim and has to outlive a pause in the fight.")
                .defineInRange("crosshairLookTicks", 160, 20, 1200);
        HUD_CROSSHAIR_IMPACT_TICKS = BUILDER
                .comment("Ticks the crosshair stays after a COMBAT hit dealt or taken.",
                        "600 is thirty seconds. Fall damage and drowning do not count.")
                .defineInRange("crosshairImpactTicks", 600, 20, 2400);

        // **El preview a distancia.** Las ocho llaves del plan (§8.7), en la seccion del HUD
        // porque es informacion de pantalla y no un numero de gameplay: el server no las lee.
        PROJECTILE_PREVIEW = BUILDER
                .comment("Draw a preview while you draw a ranged weapon: a thin line along the",
                        "whole trajectory and a ring where it will land.",
                        "It only shows the shot the server is actually going to take: below the",
                        "bow's minimum power, or with no arrow, nothing is drawn.")
                .define("projectilePreview", true);
        PROJECTILE_PREVIEW_OTHERS = BUILDER
                .comment("Show the preview of OTHER players drawing a ranged weapon: a grey,",
                        "dimmer cloud that says which way they are aiming. Their charge is",
                        "private, so it is direction only -- never a promise about their shot.")
                .define("projectilePreviewOthers", true);
        PROJECTILE_PREVIEW_DOTS = BUILDER
                .comment("The trajectory line. Its length IS the distance: with partial draw it",
                        "shortens, which teaches the charge better than any tooltip.")
                .define("projectilePreviewDots", true);
        PROJECTILE_PREVIEW_DISC = BUILDER
                .comment("The ring at the impact point. Its radius is the shot's",
                        "uncertainty: small at full draw, growing as the charge falls.")
                .define("projectilePreviewDisc", true);
        PROJECTILE_PREVIEW_ALPHA = BUILDER
                .comment("Alpha of your own line and ring, 0..1. 0.6 is the tuned default:",
                        "the line is one pixel wide, so more alpha reads as a wall.")
                .defineInRange("projectilePreviewAlpha", 0.6D, 0.0D, 1.0D);
        PROJECTILE_PREVIEW_OTHERS_ALPHA = BUILDER
                .comment("Alpha of the other players' line and ghost ring, 0..1. Dimmer on",
                        "purpose: if theirs looked like yours you could not tell who is aiming",
                        "at whom.")
                .defineInRange("projectilePreviewOthersAlpha", 0.3D, 0.0D, 1.0D);
        PROJECTILE_PREVIEW_MAX_BLOCKS = BUILDER
                .comment("How far the preview is simulated, in blocks. 256 covers the reworked",
                        "bow's whole flight; a shorter range cut the line in mid air, before it",
                        "reached the ground. The simulation stops at the first block in the way,",
                        "and the ring always marks the end of the line.")
                .defineInRange("projectilePreviewMaxBlocks", 256, 16, 512);
        PROJECTILE_PREVIEW_DOT_SPACING = BUILDER
                .comment("Distance between the line's vertices, in blocks. Smaller is a smoother",
                        "curve; the line is capped at 256 vertices either way.")
                .defineInRange("projectilePreviewDotSpacing", 0.5D, 0.1D, 3.0D);
        PROJECTILE_PREVIEW_COLOR = BUILDER
                .comment("Colour of the line when it does NOT cross a living body, as #RRGGBB.",
                        "#7DFF7D is the tuned fluorescent green. Invalid text falls back to it.")
                .define("projectilePreviewColor", "#7DFF7D");
        PROJECTILE_PREVIEW_TARGET_COLOR = BUILDER
                .comment("Colour of the line when it crosses a living body, as #RRGGBB.",
                        "#FF8A1E is the tuned intense orange: it has to read at a glance.")
                .define("projectilePreviewTargetColor", "#FF8A1E");
        PROJECTILE_PREVIEW_OTHERS_COLOR = BUILDER
                .comment("Colour of another player's line and of the ghost ring of their shot,",
                        "as #RRGGBB. Grey on purpose: your green and orange mean 'what I am",
                        "about to hit'.")
                .define("projectilePreviewOthersColor", "#C9CBD6");
        ARROW_TRAIL = BUILDER
                .comment("Draw a pixel trail behind every arrow, coloured by whose it is and what",
                        "it carries: white for yours, deep crimson for an enemy's, yellow for a",
                        "spectral arrow, and the potion's colour for a tipped one. Off removes",
                        "the vanilla critical trail too -- this setting IS the trail.")
                .define("arrowTrail", true);
        ARROW_TRAIL_ALPHA = BUILDER
                .comment("Alpha of the arrow trail, 0..1. The trail is a pixel, so more alpha",
                        "reads as a wall of colour.")
                .defineInRange("arrowTrailAlpha", 0.85D, 0.0D, 1.0D);
        ARROW_TRAIL_ENCHANTED = BUILDER
                .comment("Subtle enchanting-table sparks on the trail of an arrow shot from an",
                        "enchanted weapon.")
                .define("arrowTrailEnchanted", true);
        CROSSBOW_PREVIEW = BUILDER
                .comment("Show the trajectory of a charged crossbow -- but only while you are in",
                        "combat: a target in reach, a swing, a hit or a recent shot. It is the",
                        "same clock the reactive crosshair runs on, so the line is not on",
                        "screen while you are just holding the weapon. Two exceptions unhide",
                        "it: a living enemy within crossbowNearBlocks, or a trajectory that",
                        "passes near a body.")
                .define("crossbowPreview", true);
        CROSSBOW_NEAR_BLOCKS = BUILDER
                .comment("How close a living enemy has to be, in blocks, for a charged crossbow's",
                        "line to show outside combat. The line also shows when the trajectory",
                        "passes near an entity. 5 is the tuned default; 0 turns the proximity",
                        "rule off and leaves only the crosshair's own clock.")
                .defineInRange("crossbowNearBlocks", 5, 0, 32);
        ARCABUZ_PREVIEW = BUILDER
                .comment("Show a dim ring on every body the arcabuz shot would reach, and nothing",
                        "when there is none: the gun sweeps a cone, so the targets ARE the shot.",
                        "With Mungus the shot is a projectile instead, and this draws its arc.")
                .define("arcabuzPreview", true);
        ARCABUZ_PREVIEW_ALPHA = BUILDER
                .comment("Alpha of those squares, 0..1. It stays put: the blink is a colour",
                        "pulse now, not a fade, so this is how visible the frame is at all",
                        "times. Raised from 0.32 because the squares read as too dim next to",
                        "the line; lower it if ten frames at once cover the scene.")
                .defineInRange("arcabuzPreviewAlpha", 0.65D, 0.0D, 1.0D);

        BUILDER.pop();

        SPEC = BUILDER.build();
    }

    /** Vanilla's own default. Checked so a deliberate choice is never stomped. */
    public static final int VANILLA_FOV = 70;

    /** The shake multiplier as a plain float, asked at the frequency the shakes ask it. */
    public static float shakeIntensity() {
        return SHAKE_INTENSITY.get().floatValue();
    }

    /** The crosshair size multiplier; the spec already clamps it to 0.5..3.0. */
    public static float crosshairScale() {
        return HUD_CROSSHAIR_SIZE.get().floatValue();
    }

    /** Ticks without activity before the bars hide. */
    public static int hideIdleTicks() {
        return HUD_HIDE_IDLE_TICKS.get();
    }

    /** Ticks the crosshair stays after looking, attacking or mining. */
    public static int crosshairLookTicks() {
        return HUD_CROSSHAIR_LOOK_TICKS.get();
    }

    /** Ticks the crosshair stays after a combat hit. */
    public static int crosshairImpactTicks() {
        return HUD_CROSSHAIR_IMPACT_TICKS.get();
    }

    /** The master switch of the ranged trajectory preview. */
    public static boolean projectilePreview() {
        return PROJECTILE_PREVIEW.get();
    }

    /** Whether other players' drawing bows show their direction cloud. */
    public static boolean projectilePreviewOthers() {
        return PROJECTILE_PREVIEW_OTHERS.get();
    }

    /** The trajectory dots. */
    public static boolean projectilePreviewDots() {
        return PROJECTILE_PREVIEW_DOTS.get();
    }

    /** The impact disc. */
    public static boolean projectilePreviewDisc() {
        return PROJECTILE_PREVIEW_DISC.get();
    }

    /** Base alpha of your own preview. */
    public static float projectilePreviewAlpha() {
        return PROJECTILE_PREVIEW_ALPHA.get().floatValue();
    }

    /** Alpha of another player's preview. */
    public static float projectilePreviewOthersAlpha() {
        return PROJECTILE_PREVIEW_OTHERS_ALPHA.get().floatValue();
    }

    /** How far the preview is simulated, in blocks. */
    public static int projectilePreviewMaxBlocks() {
        return PROJECTILE_PREVIEW_MAX_BLOCKS.get();
    }

    /** Distance between dots, in blocks. */
    public static float projectilePreviewDotSpacing() {
        return PROJECTILE_PREVIEW_DOT_SPACING.get().floatValue();
    }

    /** El rastro de las flechas. */
    public static boolean arrowTrail() {
        return ARROW_TRAIL.get();
    }

    /** Alpha del rastro. */
    public static float arrowTrailAlpha() {
        return ARROW_TRAIL_ALPHA.get().floatValue();
    }

    /** Chispas de encantamiento en el rastro. */
    public static boolean arrowTrailEnchanted() {
        return ARROW_TRAIL_ENCHANTED.get();
    }

    /** El preview de la ballesta. */
    public static boolean crossbowPreview() {
        return CROSSBOW_PREVIEW.get();
    }

    /** Bloques a la redonda que encienden el preview de la ballesta. */
    public static int crossbowNearBlocks() {
        return CROSSBOW_NEAR_BLOCKS == null ? 5 : CROSSBOW_NEAR_BLOCKS.get();
    }

    /** El preview del arcabuz. */
    public static boolean arcabuzPreview() {
        return ARCABUZ_PREVIEW.get();
    }

    /** Alpha de los aros del arcabuz. */
    public static float arcabuzPreviewAlpha() {
        return ARCABUZ_PREVIEW_ALPHA.get().floatValue();
    }

    private ClientConfig() {
    }
}
