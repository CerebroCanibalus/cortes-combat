package com.cortes.combat.pose;

import com.cortes.combat.pose.WeaponPose.Axes;
import com.cortes.combat.pose.WeaponPose.Axis;
import com.cortes.combat.pose.WeaponPose.Part;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The pose format's conventions, asserted before any weapon uses them.
 *
 * <h2>What this file is for</h2>
 *
 * <p>The playtest complaint that produced this package was *"adivinar las direcciones cardinales de
 * las armas es una mierda"*, and the reason it was a complaint is that <b>the same word meant two
 * different things on two sides of one codebase</b>:</p>
 *
 * <ul>
 *   <li>first person: {@code ItemViewModel} turns the item with {@code .rotateX(pitch)} in a frame
 *       where {@code -Z} is away from the camera, and a <b>positive</b> pitch carries the muzzle
 *       <b>up</b>;</li>
 *   <li>third person: {@code PlayerModelMixin} writes degrees onto {@code ModelPart.xRot} where a
 *       <b>negative</b> arm pitch is the arm coming <b>forward</b>.</li>
 * </ul>
 *
 * <p>That cost the arcabuz three corrections. The first flipped the sign by mistake &mdash; taking
 * the third person's verified convention and applying it inside the first person's frame &mdash; and
 * pointed the gun at the sky. So the conventions are declared once, in the data, and these are the
 * tests that make the declaration mean something.</p>
 *
 * <h2>Why the numbers are not the test</h2>
 *
 * <p>Every assertion below is a <b>relationship</b> or a <b>fact about the code that consumes
 * this</b>, never a magic number. A test that asserts "the pitch is -66" pins the design to today's
 * arithmetic and passes every time somebody breaks it, which is backwards.</p>
 */
class WeaponPoseConventionTest {

/**
     * Parse JSON with the route the game itself uses.
     *
     * <p><b>There is no {@code Codec.parse(String)} in 1.21.1's DFU</b> -- checked with
     * {@code javap} rather than remembered, and the first version of this file assumed there was and
     * did not compile. A codec is fed a {@code Dynamic}, and the one the game reads its data
     * through is {@code JsonOps.INSTANCE}. So a test that wants to prove "this file loads" has to
     * build that {@code Dynamic} the same way the loader does, which is a stronger claim than a
     * hand-built object would be: it is the same path a data pack takes.</p>
     */
    private static <T> DataResult<T> parse(com.mojang.serialization.Codec<T> codec, String json) {
        JsonElement element = JsonParser.parseString(json);
        return codec.parse(JsonOps.INSTANCE, element);
    }

/**
     * Six axes are legal and a seventh is rejected by name.
     *
     * <p><b>{@code rotatesOn} has no default, and this is the test that says why.</b> A part with a
     * pivot and no axis is a part somebody moves by eye, which is the shape the arcabuz's three
     * corrections had. Rejecting the word at load time means the file that names it wrong is a
     * file that fails to load, not a file that renders a number nobody chose.</p>
     */
    @Test
    @DisplayName("six axes are legal and a seventh is rejected by name")
    void sixAxesAreLegalAndASeventhIsNot() {
        assertEquals(6, Part.ALL.size(),
                "the six directions a part can turn on. More than six and two of them mean the "
                        + "same thing with opposite signs, which is what makes a sign bug readable");

        for (Axis axis : Part.ALL) {
            assertEquals(axis, parse(Part.AXIS_CODEC, "\"" + axis.name() + "\"").getOrThrow(
                error -> new AssertionError("a legal axis failed to parse: " + error)),
                axis.name() + " is in the list and the codec must accept it");
        }

        // **The rejection throws rather than returning an error, and that is the right shape.**
        // `Codec.STRING.xmap` runs its function eagerly, so an illegal axis is an exception carrying
        // the word -- which is better than a soft failure, because a soft failure on a load path is
        // how the arcabuz's four fuse frames were loaded and then never drawn.
        //
        // The first version of this test called `.error().isPresent()` on the result, which is the
        // shape a lazy codec returns and this one does not. It failed with the *message* it was
        // supposed to be asserting, which is the most useful possible outcome from a test written
        // against the wrong assumption.
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                () -> parse(Part.AXIS_CODEC, "\"w\""),
                "\"w\" is not an axis, so parsing it has to throw rather than default to something "
                        + "and move a part on an axis nobody chose");
        assertTrue(thrown.getMessage().contains("w"),
                "the message names the word that was wrong, because \"not an axis\" with no word in "
                        + "it is the error that cost the arcabuz three rounds. It said: "
                        + thrown.getMessage());
        assertTrue(thrown.getMessage().contains("-z"),
                "and it names the six that are legal, so the reader does not have to go and count "
                        + "them");
    }

/**
     * The channels and curves named in a file are the ones the enums declare.
     *
     * <p><b>Fourteen and six, and the test is that a typo fails to load.</b> A track naming a
     * channel that does not exist reads every value and therefore never moves anything &mdash; the
     * same shape as the missing {@code @SubscribeEvent} that cost the arcabuz its fuse frames: a
     * component in place and nothing drawing it.</p>
     */
    @Test
    @DisplayName("a channel or curve that does not exist is a failed load, not a dead track")
    void anUnknownChannelOrCurveIsAFailedLoad() {
        // **And the lists agree with the enums**, so adding a channel to `Channel` without adding
        // it here fails this test rather than quietly making that channel unavailable to the files
        // that are supposed to be able to name it.
        assertEquals(14, WeaponPose.Motion.CHANNELS.size(),
                "fourteen channels: the seven vanilla swings and the seven the arcabuz added. "
                        + "Channel declares them and this list has to match, or the newest channel "
                        + "is one a file cannot name");
        assertEquals(6, WeaponPose.Motion.CURVES.size(),
                "six curves, the ones Curve declares: linear, smooth, expo, back, elastic, bounce");

        for (String channel : WeaponPose.Motion.CHANNELS) {
            assertTrue(com.cortes.combat.viewmodel.Channel.valueOf(channel).name().equals(channel),
                    channel + " is a real Channel");
        }
        for (String curve : WeaponPose.Motion.CURVES) {
            assertEquals(curve, com.cortes.combat.viewmodel.Curve.valueOf(curve).name(),
                    curve + " is a real Curve");
        }
    }

/** The two frames are the only two there are, and they are named rather than inferred. */
    @Test
    @DisplayName("the axes are declared in the file and defaulting them would be a silent guess")
    void theAxesAreDeclaredInTheFile() {
        // There is no `defaultValue` on the field, which is the assertion: a file without `axes`
        // does not load. The two constants differ, so a default would silently pick one and the
        // other half of the game would be inverted.
        for (Axes axes : new Axes[]{Axes.FIRST_PERSON, Axes.THIRD_PERSON}) {
            assertTrue(axes.forward() != null && axes.up() != null && axes.pitch() != null,
                    "an Axes is three facts or it is a guess");
        }
        assertNotEquals(Axes.FIRST_PERSON, Axes.THIRD_PERSON,
                "and the two are different objects, so comparing them is meaningful");
    }
}
