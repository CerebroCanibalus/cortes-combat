package com.cortes.combat.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * The 1.20.1 body of the client config. Same keys, defaults and comments as the shared twin;
 * only the spec type changes ({@code ForgeConfigSpec}).
 */
public final class ClientConfig {

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec SPEC;

    /**
     * The FOV the game starts at. Vanilla ships 70, which reads as looking down a drainpipe.
     *
     * <p>This is a <em>starting</em> value, not an override: it is applied only while the option
     * is still sitting at the vanilla default, so a player who later picks their own number
     * keeps it forever.</p>
     */
    public static final ForgeConfigSpec.IntValue STARTING_FOV;

    /**
     * Whether anything in the mod may move the camera.
     *
     * <p>A camera that rocks on its own is the classic motion-sickness trigger, and this project
     * treats every screen effect as something a player can switch off.</p>
     *
     * <p><b>One key for both shakes, and that is the point.</b> It used to be
     * {@code reactorShake} and only the nether star read it, which meant the orb's blast would
     * have gone on moving the camera for a player who had explicitly asked it not to.</p>
     */
    public static final ForgeConfigSpec.BooleanValue CAMERA_SHAKE;

    /** Master toggle for the viewmodel animation (motion sickness). */
    public static final ForgeConfigSpec.BooleanValue VIEW_MODEL_MOTION;

    /** The red damage flash (vignette is separate and always on). */
    public static final ForgeConfigSpec.BooleanValue DAMAGE_FLASH;

    /** Debug flag, exposed as config so it can be flipped without recompiling. */
    public static final ForgeConfigSpec.BooleanValue DEBUG;

    public static final ForgeConfigSpec.DoubleValue SHAKE_INTENSITY;
    public static final ForgeConfigSpec.BooleanValue HUD_CROSSHAIR;
    public static final ForgeConfigSpec.BooleanValue HUD_COOLDOWN_BRACKETS;
    public static final ForgeConfigSpec.BooleanValue HUD_GUARD_ORBS;
    public static final ForgeConfigSpec.BooleanValue HUD_CHARGE_BAR;
    /** The small bar under the crosshair that shows the off hand's weapon getting ready. */
    public static final ForgeConfigSpec.BooleanValue HUD_OFFHAND_BAR;
    public static final ForgeConfigSpec.DoubleValue HUD_CROSSHAIR_SIZE;
    public static final ForgeConfigSpec.ConfigValue<String> HUD_CROSSHAIR_COLOR;
    public static final ForgeConfigSpec.ConfigValue<String> HUD_CROSSHAIR_AIM_COLOR;
    public static final ForgeConfigSpec.ConfigValue<String> HUD_BRACKET_COLOR;
    public static final ForgeConfigSpec.ConfigValue<String> HUD_CHARGE_BAR_COLOR;
    public static final ForgeConfigSpec.ConfigValue<String> HUD_ARCANE_BAR_COLOR;
    public static final ForgeConfigSpec.BooleanValue HUD_CROSSHAIR_SHAKE;
    public static final ForgeConfigSpec.BooleanValue HUD_HIDE_WHEN_IDLE;
    public static final ForgeConfigSpec.IntValue HUD_HIDE_IDLE_TICKS;
    public static final ForgeConfigSpec.BooleanValue HUD_HIDE_CROSSHAIR_WHEN_IDLE;
    /** Si apuntar con un arma a distancia esconde la mira entera. */
    public static final ForgeConfigSpec.BooleanValue HUD_HIDE_CROSSHAIR_WHEN_AIMING;
    public static final ForgeConfigSpec.BooleanValue HUD_REACTIVE_CROSSHAIR;
    public static final ForgeConfigSpec.IntValue HUD_CROSSHAIR_LOOK_TICKS;
    public static final ForgeConfigSpec.IntValue HUD_CROSSHAIR_IMPACT_TICKS;
    public static final ForgeConfigSpec.BooleanValue PROJECTILE_PREVIEW;
    public static final ForgeConfigSpec.BooleanValue PROJECTILE_PREVIEW_OTHERS;
    public static final ForgeConfigSpec.BooleanValue PROJECTILE_PREVIEW_DOTS;
    public static final ForgeConfigSpec.BooleanValue PROJECTILE_PREVIEW_DISC;
    public static final ForgeConfigSpec.DoubleValue PROJECTILE_PREVIEW_ALPHA;
    public static final ForgeConfigSpec.DoubleValue PROJECTILE_PREVIEW_OTHERS_ALPHA;
    public static final ForgeConfigSpec.IntValue PROJECTILE_PREVIEW_MAX_BLOCKS;
    public static final ForgeConfigSpec.DoubleValue PROJECTILE_PREVIEW_DOT_SPACING;
    public static final ForgeConfigSpec.ConfigValue<String> PROJECTILE_PREVIEW_COLOR;
    public static final ForgeConfigSpec.ConfigValue<String> PROJECTILE_PREVIEW_TARGET_COLOR;
    public static final ForgeConfigSpec.ConfigValue<String> PROJECTILE_PREVIEW_OTHERS_COLOR;
    /** El rastro pixelado de las flechas. Apagado tambien saca el de vanilla. */
    public static final ForgeConfigSpec.BooleanValue ARROW_TRAIL;
    /** Alpha del rastro, 0..1. */
    public static final ForgeConfigSpec.DoubleValue ARROW_TRAIL_ALPHA;
    /** Chispas de enchanting table en el rastro de un arma encantada. */
    public static final ForgeConfigSpec.BooleanValue ARROW_TRAIL_ENCHANTED;
    /** El preview de la ballesta cargada, solo en combate. */
    public static final ForgeConfigSpec.BooleanValue CROSSBOW_PREVIEW;
    /** El preview del arcabuz: cuadrados sobre los blancos del disparo. */
    public static final ForgeConfigSpec.BooleanValue ARCABUZ_PREVIEW;
    /** Alpha de esos cuadrados, mucho mas bajo que el de la linea. */
    public static final ForgeConfigSpec.DoubleValue ARCABUZ_PREVIEW_ALPHA;
    /** Bloques a la redonda que despiertan el preview de la ballesta. */
    public static final ForgeConfigSpec.IntValue CROSSBOW_NEAR_BLOCKS;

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

        BUILDER.push("fx");
        SHAKE_INTENSITY = BUILDER
                .comment("How strong the camera shakes are, as a multiplier on every impulse:",
                        "0.0 is off, 1.0 is the tuned default, 2.0 is double.")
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
                        "#FFFFFF leaves the art's own colour; any value multiplies it. Invalid",
                        "text falls back to white.")
                .define("crosshairColor", "#FFFFFF");
        HUD_CROSSHAIR_AIM_COLOR = BUILDER
                .comment("Crosshair colour while a target is in reach, as #RRGGBB.")
                .define("crosshairAimColor", "#FFFFFF");
        HUD_BRACKET_COLOR = BUILDER
                .comment("Cooldown bracket colour while nothing is flashing, as #RRGGBB.",
                        "A landed hit still overrides it with the hit colour.")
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
                        "The camera has its own switch: cameraShake.")
                .define("crosshairShake", true);
        HUD_HIDE_WHEN_IDLE = BUILDER
                .comment("Hide the bars (brackets, charge bar and guard orbs) after a stretch of",
                        "not hitting anything and not having a target.")
                .define("hideWhenIdle", true);
        HUD_HIDE_IDLE_TICKS = BUILDER
                .comment("How long the BARS stay up without combat activity, in ticks.",
                        "The default is 80 (four seconds), deliberately much shorter than the",
                        "crosshair's timers: the bars are a readout, the crosshair is the aim.")
                .defineInRange("hideIdleTicks", 80, 20, 2400);
        HUD_HIDE_CROSSHAIR_WHEN_IDLE = BUILDER
                .comment("Whether the idle fade takes the crosshair too. Off by default.")
                .define("hideCrosshairWhenIdle", false);
        HUD_HIDE_CROSSHAIR_WHEN_AIMING = BUILDER
                .comment("Hide the crosshair while you aim a ranged weapon: a bow while it draws,",
                        "a charged crossbow and a loaded arcabuz. The trajectory preview is the",
                        "aiming aid there, and two markers for the same shot clutter the centre.",
                        "Vanilla's crosshair is hidden too, not just ours.")
                .define("hideCrosshairWhenAiming", true);
        HUD_REACTIVE_CROSSHAIR = BUILDER
                .comment("Give the crosshair its own timer: two seconds after looking at a",
                        "target or attacking, ten seconds after a hit dealt or taken. Off keeps",
                        "the crosshair on screen at all times, as it was before this setting.")
                .define("reactiveCrosshair", true);
        HUD_CROSSHAIR_LOOK_TICKS = BUILDER
                .comment("Ticks the crosshair stays after looking at a target, attacking or",
                        "mining (20 = one second). 160 is eight seconds, four times the old value.")
                .defineInRange("crosshairLookTicks", 160, 20, 1200);
        HUD_CROSSHAIR_IMPACT_TICKS = BUILDER
                .comment("Ticks the crosshair stays after a COMBAT hit dealt or taken.",
                        "600 is thirty seconds. Fall damage and drowning do not count.")
                .defineInRange("crosshairImpactTicks", 600, 20, 2400);
        PROJECTILE_PREVIEW = BUILDER
                .comment("Draw a preview while you draw a ranged weapon: a thin line along the",
                        "whole trajectory and a ring where it will land.",
                        "Nothing is drawn when the shot cannot happen.")
                .define("projectilePreview", true);
        PROJECTILE_PREVIEW_OTHERS = BUILDER
                .comment("Show the preview of OTHER players drawing a ranged weapon: a grey,",
                        "dimmer cloud that says which way they are aiming.")
                .define("projectilePreviewOthers", true);
        PROJECTILE_PREVIEW_DOTS = BUILDER
                .comment("The trajectory line. Its length IS the distance.")
                .define("projectilePreviewDots", true);
        PROJECTILE_PREVIEW_DISC = BUILDER
                .comment("The ring at the impact point: its radius is the shot's uncertainty.")
                .define("projectilePreviewDisc", true);
        PROJECTILE_PREVIEW_ALPHA = BUILDER
                .comment("Alpha of your own line and ring, 0..1. The line is one pixel wide.")
                .defineInRange("projectilePreviewAlpha", 0.6D, 0.0D, 1.0D);
        PROJECTILE_PREVIEW_OTHERS_ALPHA = BUILDER
                .comment("Alpha of the other players' line and ghost ring, 0..1.")
                .defineInRange("projectilePreviewOthersAlpha", 0.3D, 0.0D, 1.0D);
        PROJECTILE_PREVIEW_MAX_BLOCKS = BUILDER
                .comment("How far the preview is simulated, in blocks. 256 covers the reworked",
                        "bow's whole flight; a shorter range cut the line in mid air. It stops",
                        "at the first block in the way, and the ring marks the end of the line.")
                .defineInRange("projectilePreviewMaxBlocks", 256, 16, 512);
        PROJECTILE_PREVIEW_DOT_SPACING = BUILDER
                .comment("Distance between the line's vertices, in blocks. The line is capped",
                        "at 256 vertices either way.")
                .defineInRange("projectilePreviewDotSpacing", 0.5D, 0.1D, 3.0D);
        PROJECTILE_PREVIEW_COLOR = BUILDER
                .comment("Colour of the line when it does NOT cross a living body, as #RRGGBB.")
                .define("projectilePreviewColor", "#7DFF7D");
        PROJECTILE_PREVIEW_TARGET_COLOR = BUILDER
                .comment("Colour of the line when it crosses a living body, as #RRGGBB.")
                .define("projectilePreviewTargetColor", "#FF8A1E");
        PROJECTILE_PREVIEW_OTHERS_COLOR = BUILDER
                .comment("Colour of another player's line and of the ghost ring, as #RRGGBB.")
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
                        "combat: a target in reach, a swing, a hit or a recent shot. Same clock",
                        "as the reactive crosshair. Two exceptions unhide it: a living enemy",
                        "within crossbowNearBlocks, or a trajectory that passes near a body.")
                .define("crossbowPreview", true);
        CROSSBOW_NEAR_BLOCKS = BUILDER
                .comment("How close a living enemy has to be, in blocks, for a charged crossbow's",
                        "line to show outside combat. 0 turns the proximity rule off.")
                .defineInRange("crossbowNearBlocks", 5, 0, 32);
        ARCABUZ_PREVIEW = BUILDER
                .comment("Show a dim ring on every body the arcabuz shot would reach, and nothing",
                        "when there is none: the gun sweeps a cone, so the targets ARE the shot.",
                        "With Mungus the shot is a projectile instead, and this draws its arc.")
                .define("arcabuzPreview", true);
        ARCABUZ_PREVIEW_ALPHA = BUILDER
                .comment("Alpha of those squares, 0..1. It stays put: the blink is a colour",
                        "pulse now, not a fade. Raised from 0.32 because the squares read as too",
                        "dim next to the line.")
                .defineInRange("arcabuzPreviewAlpha", 0.65D, 0.0D, 1.0D);

        BUILDER.pop();

        SPEC = BUILDER.build();
    }

    /** Vanilla's own default. Checked so a deliberate choice is never stomped. */
    public static final int VANILLA_FOV = 70;

    public static float shakeIntensity() {
        if (SHAKE_INTENSITY == null) {
            return 1.0F;
        }
        double v = SHAKE_INTENSITY.get();
        if (v <= 0.0D) {
            return 0.0F;
        }
        if (v >= 2.0D) {
            return 2.0F;
        }
        return (float) v;
    }

    /** The crosshair size multiplier; the spec already clamps it to 0.5..3.0. */
    public static float crosshairScale() {
        if (HUD_CROSSHAIR_SIZE == null) {
            return 1.0F;
        }
        return HUD_CROSSHAIR_SIZE.get().floatValue();
    }

    /** Ticks without activity before the bars hide. */
    public static int hideIdleTicks() {
        if (HUD_HIDE_IDLE_TICKS == null) {
            return 80;
        }
        return HUD_HIDE_IDLE_TICKS.get();
    }

    /** Ticks the crosshair stays after looking, attacking or mining. */
    public static int crosshairLookTicks() {
        return HUD_CROSSHAIR_LOOK_TICKS == null ? 160 : HUD_CROSSHAIR_LOOK_TICKS.get();
    }

    /** Ticks the crosshair stays after a combat hit. */
    public static int crosshairImpactTicks() {
        return HUD_CROSSHAIR_IMPACT_TICKS == null ? 600 : HUD_CROSSHAIR_IMPACT_TICKS.get();
    }

    public static boolean projectilePreview() {
        return PROJECTILE_PREVIEW == null || PROJECTILE_PREVIEW.get();
    }

    public static boolean projectilePreviewOthers() {
        return PROJECTILE_PREVIEW_OTHERS == null || PROJECTILE_PREVIEW_OTHERS.get();
    }

    public static boolean projectilePreviewDots() {
        return PROJECTILE_PREVIEW_DOTS == null || PROJECTILE_PREVIEW_DOTS.get();
    }

    public static boolean projectilePreviewDisc() {
        return PROJECTILE_PREVIEW_DISC == null || PROJECTILE_PREVIEW_DISC.get();
    }

    public static float projectilePreviewAlpha() {
        return PROJECTILE_PREVIEW_ALPHA == null ? 0.6F
                : PROJECTILE_PREVIEW_ALPHA.get().floatValue();
    }

    public static float projectilePreviewOthersAlpha() {
        return PROJECTILE_PREVIEW_OTHERS_ALPHA == null ? 0.3F
                : PROJECTILE_PREVIEW_OTHERS_ALPHA.get().floatValue();
    }

    public static int projectilePreviewMaxBlocks() {
        return PROJECTILE_PREVIEW_MAX_BLOCKS == null ? 256 : PROJECTILE_PREVIEW_MAX_BLOCKS.get();
    }

    public static float projectilePreviewDotSpacing() {
        return PROJECTILE_PREVIEW_DOT_SPACING == null ? 0.5F
                : PROJECTILE_PREVIEW_DOT_SPACING.get().floatValue();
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
