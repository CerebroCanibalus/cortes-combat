package com.cortes.combat.viewmodel;

import com.cortes.combat.core.weapon.WeaponProfile;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The viewmodel each weapon profile gets until someone writes a better one.
 *
 * <p>This is a placeholder table with one real entry, and it is here rather than in
 * {@code ViewModelRenderer} for the reason the rest of the project keeps data out of code: the
 * renderer must not know which weapon is which. Adding the remaining twenty-nine weapons is a
 * row here, and so is a foreign mod's, without a single line changing in the machinery.</p>
 *
 * <p>The numbers below were written, not tuned. They are the right order of magnitude and the
 * right shape, and what they are not is a feel anyone has played. Treat them as a starting point
 * and change them against the game, not against a test.</p>
 */
public final class ViewModelDefaults {

    private static final Map<WeaponProfile, ViewModelProfile> TABLE = new EnumMap<>(WeaponProfile.class);

    /** La alabarda tiene dos siluetas, una por modo; las dos se construyen una vez. (o_o) */
    private static final ViewModelProfile HALBERD_CUT = halberdCut();
    private static final ViewModelProfile HALBERD_LANCE = halberdLance();

    static {
        TABLE.put(WeaponProfile.SWORD, chargedSword());
        TABLE.put(WeaponProfile.UNARMED, chargingFist());
        TABLE.put(WeaponProfile.ROPERA, ropera());
        TABLE.put(WeaponProfile.DAGGER, dagger());
        TABLE.put(WeaponProfile.SABRE, shotel());
        TABLE.put(WeaponProfile.HALBERD, HALBERD_CUT);
        TABLE.put(WeaponProfile.WARHAMMER, warhammer());
    TABLE.put(WeaponProfile.ARCABUZ, arcabuz());
    TABLE.put(WeaponProfile.AXE, axe());
        // The trident is the fifth vanilla tool to get a profile, and the only one whose strike is
        // copied from another weapon rather than drawn.
        TABLE.put(WeaponProfile.TRIDENT, trident());
        // **The maza, which used to be absent on the "vanilla art" argument and is the exception
        // to it.** The argument was that a hand-drawn motion on an item whose silhouette we did
        // not draw fights the model -- true of the pickaxe, which is a tool whose vanilla swing is
        // already correct. The maza is not a tool: it is a weapon whose whole identity is the fall,
        // and a smash that plays the vanilla swing says nothing about it. The playtest asked for
        // the motion, which is the only test that settles an argument about what a player can read
        // off a screen.
        TABLE.put(WeaponProfile.MACE, mace());
        // **The two tools the playtest asked for by name, and the shovel is the one that breaks the
        // old rule.** The shovel has a three and a half second charge whose payoff is a shove nobody
        // can aim without seeing, and the hoe is the only weapon that fights an area with its
        // ordinary swing as well as its right button -- both of which are exactly the cases the
        // "vanilla art" argument left a bar on screen to say. So they get motions of their own, and
        // `ChopVersusThrustTest` was updated to stop calling them a documented gap.
        TABLE.put(WeaponProfile.SHOVEL, shovel());
        TABLE.put(WeaponProfile.HOE, hoe());

    // The gloves: a punch, and no wind-up at all.
    //
    // **Sin wind-up porque no hay carga.** El canal del wind-up es "cuanto esta cockeada el
    // arma", y los guanteletes no tienen nada que cockear: un puño que se.arma durante medio
    // segundo es un puño que tarda medio segundo en pegar, y el General los pidio sin carga.
    //
    // **Y el golpe es mas corto y mas rapido que el del puño desnudo**, porque el guante tiene
    // peso: el nudillo del metal llega antes y vuelve mas rapido. Los numeros salen del puño y
    // no al reves: el guante es el puño con una armadura encima.
    TABLE.put(WeaponProfile.GUANTES, guantes());
        // **And the pickaxe is deliberately still absent, and now it is the only one.** It was
        // removed from combat at `WeaponKinds.fights`, so it has no charge, no cone worth reading
        // and nothing a motion could say; a weapon with no entry gets the exact vanilla pose, which
        // is the correct default.
    }

    /**
     * El gesto de impacto de cada arma: lo que hace cuando el golpe ENTRA. (o_o)
     *
     * <p><b>Un canal nuevo para una pregunta nueva.</b> Hasta hoy cada perfil dibujaba el swing y
     * nada mas; el golpe al aire y el golpe que partía a un zombie se veían idénticos. El servidor
     * ya le dice al cliente "entró" (lo mismo que pinta la mira), así que lo que faltaba era que
     * el arma tuviera algo que hacer con esa confirmación. Cada fila es el carácter de esa arma en
     * un choque: la espada muerde y rebota, el martillo rebota fuerte, la daga se hunde, la ropera
     * se clava, el gancho tira. Números escritos, no jugados: se ajustan contra el juego.</p>
     */
    private static final Map<WeaponProfile, Offset> IMPACT_BY_PROFILE = impacts();

    static {
        // La tabla de perfiles se envuelve UNA vez, con el impacto de cada arma como último track.
        // Precalculado porque `of` corre por frame: componer el track en vivo sería una lista
        // nueva por arma por frame, que es justo lo que este paquete evita. (o_o)
        TABLE.replaceAll((profile, base) -> withImpact(base, IMPACT_BY_PROFILE.get(profile)));
    }

    private ViewModelDefaults() {
    }

    /** A un perfil, su track de impacto como último argumento y sin copiar nada más. (o_o) */
    private static ViewModelProfile withImpact(ViewModelProfile base, Offset impact) {
        if (impact == null) {
            return base;
        }
        List<Track> tracks = new ArrayList<>(base.tracks());
        tracks.add(Track.of(Channel.IMPACT, Curve.LINEAR, impact));
        return new ViewModelProfile(base.rest(), tracks, base.ownsSwing());
    }

    /** El reparto de impactos de {@link #IMPACT_BY_PROFILE}; la alabarda va en sus dos factories. */
    private static Map<WeaponProfile, Offset> impacts() {
        Map<WeaponProfile, Offset> map = new EnumMap<>(WeaponProfile.class);
        // La hoja muerde y rebota hacia arriba, corto.
        map.put(WeaponProfile.SWORD, new Offset(0.0, 0.04, 0.07, 16.0, 0.0, 5.0));
        // El puño retrocede un poco.
        map.put(WeaponProfile.UNARMED, new Offset(0.0, 0.02, 0.06, 10.0, 0.0, 0.0));
        // La punta se clava y rebota.
        map.put(WeaponProfile.ROPERA, new Offset(0.0, 0.03, 0.10, 10.0, 0.0, 0.0));
        // La daga se hunde y tiembla: el pick llega y se queda.
        map.put(WeaponProfile.DAGGER, new Offset(0.0, 0.04, -0.02, 6.0, 0.0, -4.0));
        // El gancho agarra y tira hacia el jugador.
        map.put(WeaponProfile.SABRE, new Offset(-0.03, 0.03, 0.06, 8.0, -10.0, 6.0));
        // La estocada se detiene.
        map.put(WeaponProfile.TRIDENT, new Offset(0.0, 0.03, 0.09, 8.0, 0.0, 0.0));
        // El martillo rebota pesado, hacia arriba.
        map.put(WeaponProfile.WARHAMMER, new Offset(0.0, 0.06, 0.07, 34.0, 0.0, 0.0));
        // La maza se clava y casi no vuelve.
        map.put(WeaponProfile.MACE, new Offset(0.0, 0.07, 0.05, 30.0, 0.0, -3.0));
        // El hacha muerde, rebota y se retuerce: mas que el martillo en roll porque la hoja
        // entra girada con el tajo diagonal. (o_o)
        map.put(WeaponProfile.AXE, new Offset(0.05, 0.08, 0.10, 38.0, -14.0, 10.0));
        // La pala frena la carga.
        map.put(WeaponProfile.SHOVEL, new Offset(0.0, 0.05, 0.06, 20.0, 0.0, 0.0));
        // La azada, un poco mas corta.
        map.put(WeaponProfile.HOE, new Offset(0.0, 0.05, 0.06, 22.0, 0.0, 0.0));
        // El arcabuz: una sacudida chica, para la bayoneta o el perdigonazo.
        map.put(WeaponProfile.ARCABUZ, new Offset(0.0, 0.03, 0.05, 12.0, 0.0, 0.0));
        // Los guantes: retroceso seco del puño.
        map.put(WeaponProfile.GUANTES, new Offset(0.02, 0.03, 0.05, 12.0, -8.0, 5.0));
        return map;
    }

    /**
     * The sword: drawn back in proportion to the charge, trembling harder the fuller it gets, cut
     * forward on release and falling back under its own weight.
     *
     * <p>Four tracks and each is a different question. "How far back am I" has to be proportional
     * or the player cannot read the charge off the item. "How much is this shaking" has to be
     * invisible at the start: a tremble running from the first tick reads as a broken viewmodel
     * rather than as effort. "The cut" is on its own channel so it can be hard and fast while the
     * wind-up is still unwinding underneath. "The fall" is on a channel that starts where the cut
     * finishes, because a cut that goes out and comes back is two displacements with a peak
     * between them and one bump averages them into a single shove.</p>
     *
     * <p>Positions are item units, where a held item is about one across, and angles are degrees.
     * Both are vanilla's own units, because these numbers are written against vanilla's frame: the
     * profile is applied at the tail of {@code applyItemArmTransform}, which is where the item
     * sits at {@code ITEM_POS = (0.56, -0.52, -0.72)}. <b>Negative Z is away from the camera</b>,
     * so a cut forward is a negative Z, and a rotation pivots on the grip so the tip of the blade
     * travels while the hand stays put.</p>
     */
    private static ViewModelProfile chargedSword() {
        return ViewModelProfile.owningSwing(
                // The wind-up: drawn back and lifted, no sway.
                //
                // The lateral cocking went to the fist, not here. The playtest was explicit: a
                // sword winds up by being drawn back, and a hand winds up by being cocked to the
                // side. Twenty two degrees of yaw on a sword reads as the player turning the
                // weapon rather than loading it, so it is on UNARMED below and not duplicated
                // here.
                //
                // EXPO and not SMOOTH, and that is the answer to "the cocking starts too late".
                // Smoothstep is flatter than a straight line at both ends and steeper in the
                // middle, so it spends the first part of the hold almost still and then rushes.
                // The wind-up is the one motion in this profile that has to read as immediate
                // feedback that the press was heard, so it is the one motion that has to be
                // ahead of linear rather than behind it.
                Track.of(Channel.WINDUP, Curve.LINEAR,
                        new Offset(-0.02, 0.20, -0.14, 10.0, 0.0, 0.0)),
                // The tremble. Weighted on the wind-up so it is a suggestion at a quarter charge
                // and unmistakable at full, and never stepped: a shake that switches on is a
                // glitch, a shake that grows is a weapon under load.
                Track.shaking(Channel.WINDUP, Curve.LINEAR, Offset.ZERO,
                        new Offset(0.0, 0.0, 0.014, 1.8, 0.6, 0.9),
                        14.0F, Curve.SMOOTH),
                // The cut. Deep, slow, and almost straight down.
                //
                // The playtest asked for three things and they are one thing: a much heavier
                // swing, a normal swing nearly as heavy as the charged one, and both pointing at
                // the middle of the screen rather than off to the side. So the lateral goes to
                // almost nothing, the pitch takes everything, and the weight that is left comes
                // from the swing lasting as long as the weapon's cooldown rather than from a
                // bigger angle travelled faster.
                //
                // Then it came back one notch: a hundred fifty two was "a little too heavy and
                // otherwise perfect", which is the only number anybody has ever given about this
                // that was not a complaint, so it is worth writing down that the ceiling was
                // found rather than guessed.
                //
                // Yaw 4 and roll -6 are a hint of a diagonal and no more. Anything larger
                // reads as the player swiping across the screen instead of cutting into it, and
                // the crosshair is the thing the player is aiming with.
                Track.of(Channel.CHOP, Curve.LINEAR,
                        new Offset(0.02, -0.04, -0.14, -140.0, 4.0, -6.0)),
                // The weight, which is a separate beat and not part of the attack. It goes down
                // and back to where the hand is, which is what the playtest asked for by name:
                // the weight is not the cut going further, it is the fall after it.
                //
                // It unwinds most of the pitch, so the blade comes back up the way it went down.
                // Anything less and the sword spends the rest of the swing pointing at the floor,
                // which is the "drifts off the vanilla pose" trap the channel design exists to
                // to prevent.
                Track.of(Channel.RECOVER, Curve.SMOOTH,
                        new Offset(-0.02, -0.36, 0.12, 118.0, -3.0, 5.0)),
                // The guard: the sword across the body, blade up and forward.
                //
                // Not invented. Vanilla's own blocking pose was read out of the 1.21.1 bytecode,
                // inside renderArmWithItem's isUsingItem branch, and it is a pose in exactly the
                // frame this profile is written in:
                //
                //     translate(-0.4786 * side, -0.0944, +0.0573)
                //     rotateX(-11.935)  rotateY(65.3 * side)  rotateZ(-9.785 * side)
                //
                // That is Mojang's answer to "hold this thing up in front of you", in this frame,
                // and copying its directions beats three signed numbers picked from a
                // description. What a sword needs that a shield does not is LENGTH: the blade has
                // to come up rather than just angle across, so the pitch is pushed further in the
                // direction the swing already goes, and the yaw is pulled in, because a sword held
                // at the shield's sixty-five degrees points off the side of the screen instead of
                // in front of it.
                //
                // One binary unknown, and it is worth naming: the sign of the pitch is the one
                // thing that cannot be read off a screen. It follows vanilla's swing sign, which
                // is known good because it IS vanilla's -80 on X, so if the blade ends up
                // pointing at the floor the fix is one sign on one number here.
                // The guard, and the third time this number moved in the same direction.
                //
                // Vanilla's blocking pose is a **verified** pose in exactly the frame this
                // profile is written in, read out of the 1.21.1 bytecode:
                //
                //     translate(-0.4786 * side, -0.0944, +0.0573)
                //     rotateX(-11.935)  rotateY(65.3 * side)  rotateZ(-9.785 * side)
                //
                // I read a screenshot of it, decided the sixty-five degrees of yaw was "too far
                // to the side", and took it to 30, then to 6, then to 0. Two playtests later the
                // report was the most precise sentence anyone has written about this: "it has to
                // be ROTATED TOWARDS THE PLAYER".
                //
                // Which is the yaw. A held sword shows its EDGE to the camera, and turning the
                // flat of the blade toward the player is a rotation of about a quarter turn on Y.
                // Sixty-five degrees is that, and it is Mojang's number rather than mine. "Too far
                // to the side" and "the blade faces the wrong way" are the same complaint about
                // two different axes, and I spent two rounds moving the wrong one.
                //
                // The pitch is the part that was genuinely too big: a rotation pivots on the grip
                // and the tip is over a unit from it, so -46 swept the tip further than the whole
                // distance between the hand and the eye. It is a third of that now.
                Track.of(Channel.GUARD, Curve.SMOOTH,
                        new Offset(-0.34, -0.02, 0.02, -14.0, 62.0, -9.0)),
                // The collapse when the guard breaks: a short punch, down and back.
                //
                // Small on purpose, and **the opposite direction** to the stance above: the guard
                // was up and forward and this throws it down and back. Same direction would read
                // as a deeper guard rather than as a hit landing on it.
                //
                // It was a five second slow drift and it was not a numbers problem. The motion
                // ended the collapse in seven ticks the whole time; the caller was restarting it
                // on every tick of the item cooldown's countdown, so a short bump was held at its
                // first seventh for a hundred ticks. The fix is on the caller's edge and the
                // lesson is in ViewModelMotion.observeStagger.
                Track.of(Channel.BREAK, Curve.SMOOTH,
                        new Offset(0.05, -0.07, 0.06, 16.0, 7.0, 4.0)));
    }

    /**
     * The bare hand, which the design makes chargeable.
     *
     * <p>Same three beats as the sword and about half the travel, because a fist is not a blade.
     * It charges because in the design the fists are the fastest thing in the game and that speed
     * is the only thing that makes them worth having with nothing equipped.</p>
     *
     * <p>No tremble track, and that is a judgement rather than an omission: a fist shaking is a
     * different and much sillier read than a sword shaking, and it would be the first thing a
     * player noticed and the last thing they would want.</p>
     */
    /**
     * The gloves: a hook, not a jab.
     *
     * <p><b>No wind-up.</b> The wind-up channel is "how far back the weapon is cocked", and the
     * gloves have nothing to cock: no charge, no window, no pull-back. A half second of
     * cocking before a punch is a weapon that takes half a second to punch, and the General
     * asked for no charge at all.</p>
     *
     * <p><b>The strike is an ARC, and that is the whole point of the gauntlet.</b> The first
     * version copied the bare fist almost exactly (pitch -72 against the fist's -68) and the
     * General's answer was that the two had to read differently on screen: a gauntlet has to
     * feel heavier. So the motion is no longer a straight downward drive. The <em>yaw</em>
     * carries it: the arm starts pointing into the screen (that is what the display transform
     * does) and the strike sweeps it across and down, so the fist travels along an arc rather
     * than along a line. The roll twists the knuckles through the sweep, which is what the eye
     * reads as force rather than as reach.</p>
     *
     * <p>The rotation order is {@code Rx*Ry*Rz} (see {@code ViewModelPose}), so on the arm axis
     * {@code -Z}: a positive <em>yaw</em> sweeps it toward {@code -X} (across the body) and a
     * negative <em>pitch</em> drops it. The numbers are chosen so neither dominates -- a pure
     * yaw is a slap and a pure pitch is the old jab. (≧∇≦)</p>
     */
    private static ViewModelProfile guantes() {
        return ViewModelProfile.owningSwing(
                Track.of(Channel.STRIKE, Curve.LINEAR,
                        new Offset(-0.10, -0.06, -0.16, -34.0, 55.0, 28.0)),
                Track.of(Channel.RECOVER, Curve.SMOOTH,
                        new Offset(0.02, -0.14, 0.06, 40.0, -10.0, -12.0)));
    }

    private static ViewModelProfile chargingFist() {        return ViewModelProfile.owningSwing(
                // The wind-up: cocked to the side, which is the part a sword does not do.
                //
                // The playtest asked for the lateral cocking on the hand and the sword was moved
                // back to a plain draw-back, because a hand is a joint and a blade is a lever:
                // twenty degrees of yaw is a wrist, and it would read as the player turning the
                // weapon rather than as loading it. It lives here and only here.
                Track.of(Channel.WINDUP, Curve.LINEAR,
                        new Offset(-0.02, 0.08, -0.12, 6.0, 20.0, 0.0)),
                // A fist does not have a blade to sweep, so the motion is a hook and a straight
                // drive rather than an arc. The angles are well under the sword's because there
                // is no leverage: the same rotation on a hand reads as a twitch and on a blade as
                // a cut, and the difference is entirely the length of the thing rotating.
                Track.of(Channel.STRIKE, Curve.LINEAR,
                        new Offset(0.01, -0.03, -0.09, -68.0, 5.0, -5.0)),
                Track.of(Channel.RECOVER, Curve.SMOOTH,
                        new Offset(-0.01, -0.16, 0.06, 52.0, -4.0, 4.0)));
    }

    /**
     * The ropera: a thrust, not a swing.
     *
     * <p>Every other profile here is a cut, because a sword is a cut and the ropera is the one
     * weapon in the set that is not.</p>
     *
     * <p><b>Which axis is which, read out of vanilla instead of guessed.</b> The first person
     * item transform is {@code translate(0.51, -0.08, -0.75)}, so <b>−z is into the screen</b>.
     * Vanilla's verified blocking pose is {@code translate(-0.4786 * side, -0.0944, +0.0573)},
     * which moves almost half a unit sideways and a twentieth of one in depth, so <b>x is
     * lateral</b>. The first version of this profile put the travel on x and the playtest said
     * so in four words: "se hace de lado". A thrust drawn along the lateral axis is a cut, and no
     * amount of making it big turns a cut into a thrust.</p>
     *
     * <p><b>And the resting blade points UP, which is the half of the motion that was missing.</b>
     * The ropera's texture is drawn with the blade vertical, so pushing it away from the camera
     * slides an <em>upward</em> pointing blade into the screen -- a poke at the ceiling. A thrust
     * is <b>ninety degrees of rotation and then a push</b>, and the rotation is the bigger half:
     * at the peak of the strike the pitch is <b>−90</b> and the point is level with the crosshair.
     *
     * <p>That also explains why the number is not a small one. A rotation pivots on the grip and
     * a rapier's point is a unit and a half from it, so ninety degrees throws the tip much further
     * than the distance between the hand and the eye -- and that is not a problem here, because
     * <em>forward</em> is where the tip is supposed to end up. The warning about big pitches is
     * about a sword whose tip should stay in the frame; a rapier's tip is meant to leave it.</p>
     *
     * <p>The lunge is the same thrust with the pitch stopped short of level. At <b>−70</b> the
     * point finishes above the crosshair, which is what a real lunge is: the body goes forward and
     * up at the same time. It is also deeper, because the step already committed the player.</p>
     *
     * <p>Yaw stays at zero and it is the third time this number has moved in the same direction
     * across the project. "Too much to the side" and "the blade faces the wrong way" are the same
     * complaint about two different axes, and the sword already paid two playtests for having
     * them confused.</p>
     *
     * <p>No tremble at all, and this is a judgement rather than an omission. A rapier held like
     * this is aimed, and a shaking point would read as the crosshair being unsteady.</p>
     *
     * <p><b>These numbers are written, not played.</b> The axes are derived from the frame and the
     * ninety is derived from the art; how hard the push reads on screen is a playtest question.</p>
     */
    /**
     * The trident: the ropera's thrust on a longer shaft.
     *
     * <p><b>The strike is the ropera's, unchanged, and that is the point.</b> The design says the
     * trident uses the ropera's motion and the dagger's, and a weapon at five and a half blocks of
     * reach is a thrust and not a pick &mdash; so the thrust is the ropera's and the dagger's
     * contribution is what happens around it. {@code TridentPoseReuseTest} asserts the numbers are
     * <em>identical</em>, because a profile that reuses a motion and then quietly retunes it is a
     * copy, and a copy is a second thing to forget.</p>
     *
     * <p><b>Two things are its own, and both are the length.</b> The rest sits at
     * {@code -28} rather than the ropera's {@code -58}: a spear is carried nearer the horizontal,
     * and a shaft two and a half blocks long held at fifty eight degrees up is pointing at the
     * ceiling. <b>That rest pose was wrong and is gone</b> -- see the note at the factory call. What
     * is the trident's own is the cock: four tenths of a unit back against the ropera's thirteen
     * hundredths, because a long shaft takes the space behind the hand with the twenty five ticks
     * it is given.</p>
     *
     * <p>Nothing here is a charged variant. <b>The charge is the {@code WINDUP} channel</b>, which
     * is the raw hold for every weapon in the game, so a tap reads almost nothing here and a full
     * charge reads all of it &mdash; and the charged thrust that drags the target in is
     * {@code Knockback.pull}, not a second animation. One channel, one meaning.</p>
     */
    private static ViewModelProfile trident() {
        return ViewModelProfile.owningSwing(
                // **No rest pose, and the first version of this had one at -28.**
                //
                // <p>The ropera is the only weapon in the game with a rest pose, and it is not a
                // style: its art is drawn with the blade standing vertical, so the vanilla grip
                // holds a rapier pointing at the ceiling and fifty eight degrees is what turns it
                // into a thrust. A rest pose is a correction for art that was drawn wrong for the
                // weapon's job.</p>
                //
                // <p><b>The trident's art is vanilla's and it is drawn the way a trident is
                // held.</b> Rotating it twenty eight degrees puts the point at the floor when the
                // player is standing still, which is the version of this that compiles, passes
                // every test, and looks broken on the first frame of every idle.</p>
                // **Nearly three times the ropera's cock**, and it is the only number here that is
                // genuinely the trident's own. It is what a long shaft does with the twenty five
                // ticks it is given: it goes back further, because going back further is all it can
                // do without the tip leaving the screen.
                Track.of(Channel.WINDUP, Curve.LINEAR,
                        new Offset(0.0, 0.02, 0.38, 22.0, 0.0, 0.0)),
                // **The ropera's thrust, verbatim.** Sixty degrees and most of a unit into the
                // screen, EXPO so the shaft LEAVES rather than easing out, and it rotates past
                // level so the point ends eight degrees under the line. Not retuned: at five and a
                // half blocks this is the motion that reads as a spear reaching something, and a
                // different number would be a guess about a weapon nobody has drawn.
                Track.of(Channel.STRIKE, Curve.EXPO,
                        new Offset(0.0, -0.06, -0.62, -60.0, 0.0, 0.0)),
                // And the ropera's recovery, verbatim, for the same reason: a thrust that
                // stops where it started is a machine returning to a position.
                Track.of(Channel.RECOVER, Curve.SMOOTH,
                        new Offset(0.0, 0.02, 0.21, 14.0, 0.0, 0.0)));
    }

    private static ViewModelProfile ropera() {
        return ViewModelProfile.heldAs(
                // **The rest pose is the fix, and it is a field rather than a channel.** The art
                // is drawn with the blade vertical, so the vanilla grip is a lowered guard and
                // every thrust had to spend ninety degrees to become level -- which the playtest
                // called "casi como un dash". Fifty-eight degrees holds the line just above
                // horizontal, which is where a rapier lives, and it takes the strike's rotation
                // from ninety degrees down to about thirty. That is the whole difference between
                // a thrust and a movement the arm makes.
                new Offset(0.0, 0.0, 0.0, -58.0, 0.0, 0.0),
                true,
                // Cocked: the point tips up off the line, toward the player. Positive, because up
                // is less negative in this frame, and it is a wrist and not an arm.
                Track.of(Channel.WINDUP, Curve.LINEAR,
                        new Offset(0.0, 0.03, 0.13, 16.0, 0.0, 0.0)),
                // The thrust. Sixty degrees and most of a unit into the screen, and EXPO rather
                // than LINEAR so the blade LEAVES instead of easing out: the playtest called the
                // thrust "not enough intensity", and a movement that reaches its furthest point
                // gradually is a swing, because a swing is a movement that takes its time.
                //
                // It also rotates past level rather than onto it. The rest is 58 degrees up off
                // horizontal and the strike adds sixty, so the point ends up eight degrees BELOW
                // the line -- the blade has gone over the top of its arc and is driving down into
                // the target, which is where a thrust actually ends. Landing exactly on level
                // would be a stab that stopped when it arrived.
                Track.of(Channel.STRIKE, Curve.EXPO,
                        new Offset(0.0, -0.06, -0.62, -60.0, 0.0, 0.0)),
                // Back onto the line and well past it, which is what a wrist does after a thrust.
                // A motion that stops exactly where it started is a machine returning to a
                // position, and the overshoot is what has to sell the whole thing as a lunge
                // rather than a poke.
                Track.of(Channel.RECOVER, Curve.SMOOTH,
                        new Offset(0.0, 0.02, 0.21, 14.0, 0.0, 0.0)),
                // The lunge, on its own channel because it finishes at a different angle: the step
                // is already paid for, so the blade goes further and it goes UP off the line.
                // EXPO spends most of its range in the first third, which is what makes an
                // extension read as explosive rather than as a longer version of the same push.
                Track.of(Channel.LUNGE, Curve.EXPO,
                        // Further than the thrust and finishing ABOVE it. The thrust now drives the
                        // point eight degrees below level, because that is where a stab ends; the
                        // lunge stops short of that by eighteen, so the body is going forward and
                        // up at the same time and the blade leads it. Deeper than the thrust too,
                        // by an eighth of a unit -- small, and deliberately so: the step is what
                        // carries the lunge, and a blade that shoots out a metre further than the
                        // thrust reads as a different weapon rather than as the same one committed.
                        new Offset(0.0, -0.09, -0.72, -26.0, 0.0, 4.0)));
    }

    /**
     * The dagger: the shortest motion of the five and the fastest.
     *
     * <p>Less travel than the fist on the strike, because a dagger at 2.6 attacks per second is
     * a flick and a flick that travels far reads as slow. What it has instead is a roll: the
     * blade turns over as it comes in, which is what makes a small weapon read as a stab rather
     * than as a poke.</p>
     */
    /**
     * The dagger, and it is a pick going up rather than a stab going forward.
     *
     * <p><b>"It hits with the edge and it should be an upward pick."</b> The old stab was
     * {@code Offset(0, 0.03, -0.34, 14, 0, 6)}: a third of an item of forward travel with the pitch
     * at fourteen degrees. Fourteen degrees on a knife whose art is drawn with the blade standing up
     * means the blade is <em>still</em> standing up while the hand thrusts -- so what arrives first is
     * the flat of the blade, and it arrives sideways. That is a cut delivered by a weapon that was
     * supposed to be poking, and it is why the point of a dagger was being wasted.</p>
     *
     * <p><b>Two changes and they are one change.</b> The hand goes UP rather than forward -- nearly a
     * quarter of an item of {@code y} against a third of an item of {@code z} -- and the pitch drops
     * to thirty degrees so the point leads instead of the edge. Rake and travel in the same direction
     * is what makes it a pick: the tip is the lowest thing on screen at the start and the thing that
     * arrives highest at the end.</p>
     *
     * <p>The cock drops the hand and cocks the blade back, so the upward drive has something to push
     * against, and the follow-through comes back down the same line -- one gesture, not a jab and a
     * settle. It is the fastest weapon in the set, so the motion is short by necessity.</p>
     */
    private static ViewModelProfile dagger() {
        return ViewModelProfile.owningSwing(
                // The cock: the hand drops and the blade is thrown BACK off the line, forty degrees
                // of it, so the drive has a hundred and twelve degrees of rotation to travel
                // through. A pick that starts aligned has nothing to swing.
                Track.of(Channel.WINDUP, Curve.LINEAR,
                        new Offset(-0.02, -0.15, 0.05, 40.0, 0.0, 4.0)),
                // **The pick, and the rotation is the second half of it.**
                //
                // "It attacks without rotating, straight up, it has to be with a stock, rotated
                // toward the front." The first attempt at this motion added the travel and left the
                // pitch at thirty degrees, and thirty degrees on a blade whose art is drawn standing
                // up is *still standing up*: the hand went up and the knife went up with it, edge
                // first, which is a slash drawn vertically rather than a pierce.
                //
                // Seventy two degrees is the number that matters. It is the ropera's thrust pitch
                // (sixty) plus the twelve that a dagger being shorter can afford, and it is what
                // takes the point from straight up to straight forward -- so at the top of the
                // travel the thing arriving at the target is the point, and the hand having gone up
                // is what carried it there.
                Track.of(Channel.STRIKE, Curve.LINEAR,
                        new Offset(0.0, 0.22, -0.14, -72.0, 0.0, -6.0)),
                // And it comes back down the same line, so the follow-through is not a second motion.
                Track.of(Channel.RECOVER, Curve.SMOOTH,
                        new Offset(0.0, -0.13, 0.06, 22.0, 0.0, 3.0)));
    }
    /**
     * The shotel: a cut that comes back around, because the blade is curved.
     *
     * <p>The only profile here with a real lateral component, and the reason is the shape of the
     * weapon rather than a preference: a curved blade cutting inward is a hook, and a hook that
     * goes straight reads as a sword. Seventy five degrees of cone is the widest in the game and
     * the reach is among the shortest, so the motion has to sell a lot of sweep from very little
     * distance.</p>
     *
     * <p>Charges, and charges hard: the shotel's full charge doubles damage, the only weapon that
     * does, so the tremble is weighted high up its curve. It is the one weapon where a player
     * should be able to see the charge on the item and not just on the bar.</p>
     *
     * <p><b>EXPO and not SMOOTH for the tremble weight, and the difference is the whole claim.</b>
     * SMOOTH is flat at both ends, so a tremble weighted by it is nearly invisible for the first
     * third of the charge and then rushes -- the player sees nothing, then everything. EXPO spends
     * almost all of its range up front, which is what "a suggestion at half charge and
     * unmistakable at full" actually means: a weight that grows the whole way.</p>
     */
    private static ViewModelProfile shotel() {
        return ViewModelProfile.owningSwing(
                Track.of(Channel.WINDUP, Curve.LINEAR,
                        new Offset(-0.04, 0.10, -0.09, 8.0, -16.0, 6.0)),
                // Weighted on the wind-up with EXPO, so the tremble is a suggestion at half charge
                // and unmistakable at full. A charge that doubles damage should look like it.
                Track.shaking(Channel.WINDUP, Curve.LINEAR, Offset.ZERO,
                        new Offset(0.0, 0.0, 0.012, 2.0, -1.2, 1.0),
                        17.0F, Curve.EXPO),
                // The cut goes across and down, which is a hook rather than a chop.
                Track.of(Channel.CHOP, Curve.LINEAR,
                        new Offset(0.05, -0.03, -0.11, -96.0, 26.0, -10.0)),
                // Comes back the way it went, from the other side.
                Track.of(Channel.RECOVER, Curve.SMOOTH,
                        new Offset(-0.05, -0.30, 0.10, 86.0, -22.0, 9.0)),
                // The parry: the blade comes up ACROSS the body, edge out, and the yaw is large
                // because that is the read. A parry is not a guard pose and it must not look like
                // one: the sabre cannot block, so the motion that says "I am not protecting
                // myself, I am waiting for your hit" has to be a different shape from the one that
                // says "I am protecting myself". The big yaw is the whole difference -- turned to
                // the side, the flat of the blade faces the attacker, which is what a parry is.
                //
                // This replaced a GUARD track that was here and never ran: the sabre's guard
                // profile is NONE, so the channel was pinned at zero for every frame of every
                // session. A track on a channel nothing can move is a comment that costs a sum
                // and reads like a feature.
                Track.of(Channel.PARRY, Curve.SMOOTH,
                        new Offset(-0.26, 0.06, -0.14, -22.0, 104.0, -18.0)),
                // The parry lockout, on the guard's own collapse channel and with the guard's own
                // numbers. The player has already seen this motion mean "not right now": it is
                // what a shield does when something knocks it down, and this is the same blade
                // saying the same thing for a different reason.
                //
                // Copied rather than invented, and that is the point -- a second set of numbers
                // for "you cannot do this yet" would be a second thing to learn, and a player
                // holding a sabre and a shield should not have to work out that the two
                // unavailable motions are the same unavailable motion.
                //
                // It rides the BREAK channel, whose bump is one hundred ticks long here instead of
                // seven. The shape carries the reason and the length carries the time, so the
                // weapon coming back is the recharge indicator and nothing had to be drawn.
                Track.of(Channel.BREAK, Curve.SMOOTH,
                        new Offset(0.05, -0.07, 0.06, 16.0, 7.0, 4.0)));
    }

    /**
     * The halberd: the widest sweep and the slowest recovery, and it is a polearm.
     *
     * <p>A two and a half metre weapon on screen has to be told apart from a sword by its reach
     * alone, so this profile is the one with real travel: a wide lateral arc, a big recovery, and
     * a pitch that ends well below where it started.</p>
     *
     * <p>The wide cone at fifty five degrees is the design's answer to crowds, and the motion is
     * shaped to match: the yaw is the largest of any profile here. A wide swing that looks like
     * a narrow one teaches the player the wrong thing about which enemies it reaches.</p>
     */
    private static ViewModelProfile halberdCut() {
        return ViewModelProfile.owningSwing(
                Track.of(Channel.WINDUP, Curve.LINEAR,
                        new Offset(-0.05, 0.16, -0.10, 10.0, -34.0, 4.0)),
                Track.shaking(Channel.WINDUP, Curve.LINEAR, Offset.ZERO,
                        new Offset(0.0, 0.0, 0.010, 1.4, -0.8, 0.6),
                        12.0F, Curve.SMOOTH),
                // **The sweep, and every sign in it was flipped by a playtest.**
                //
                // The ask was: the tip has to rotate toward the FRONT, then toward the side OPPOSITE
                // to which it currently rotates, and swing across the screen until it returns to the
                // hand. It was doing none of them, because it was built to mirror the thrust -- yaw
                // negative against the thrust's +62 -- and mirroring an opposite motion is only
                // correct if the player is on the other side of it.
                //
                // So x, yaw and roll all went positive, and the last playtest asked for more still:
                // "it should go almost to the off hand and come back". **The lateral travel is very
                // nearly an entire item**, which is what reaches across to the other hand rather than
                // crossing a third of the way. Seventy four of yaw against the thrust's sixty two,
                // and thirty of roll turning the blade over as it goes.
                //
                // The pitch is the "toward the front" and it is the new part: it was fourteen degrees
                // with a comment saying a swept polearm stays level -- true of a polearm being held
                // and not of one being swung.
                //
                // The shape was never wrong. `Channel.SWEEP` is a one to zero decay, so the weapon is
                // at this offset on the first frame and back at the hand on the last, which is
                // literally a swing across the screen until it returns to the hand.
                Track.of(Channel.SWEEP, Curve.LINEAR,
                        new Offset(0.98, -0.08, -0.30, -52.0, 74.0, -30.0)),
                // The thrust, which is a chop like everything else that is not a ropera.
                Track.of(Channel.CHOP, Curve.LINEAR,
                        new Offset(0.10, -0.05, -0.10, -70.0, 62.0, -8.0)),
                // A polearm's recovery is long, and that is what makes the multi-hit's penalty
                // read as a cost rather than as a cooldown.
                Track.of(Channel.RECOVER, Curve.SMOOTH,
                        new Offset(-0.09, -0.40, 0.13, 62.0, -54.0, 7.0)),
                // **El barrido que encuentra algo muerde.** Gira un poco en contra de su propio
                // sentido y sube, así se lee como el filo frenando en un cuerpo y no como un
                // barrido que pasó de largo. (o_o)
                Track.of(Channel.IMPACT, Curve.LINEAR,
                        new Offset(-0.04, 0.03, 0.06, 10.0, -14.0, 5.0)));
    }

    /**
     * La silueta de la lanza: una estocada, no un tajo. (o_o)
     *
     * <p><b>La mano va hacia ADELANTE (z negativo) y casi no gira.</b> El corte barre de costado;
     * la lanza empuja en linea. Por eso el canal es el mismo {@code CHOP} pero con la traslacion
     * en z y el yaw/roll casi en cero: lo que cambia entre modos es la forma, no el canal.</p>
     *
     * <p>Sin track de {@code SWEEP}: la lanza no tiene barrido, y un canal que nunca sube es una
     * suma que no hace nada.</p>
     */
    private static ViewModelProfile halberdLance() {
        return ViewModelProfile.heldAs(
                // **La postura de la lanza, que es lo que le faltaba.** Un arma con stances no
                // puede distinguirse solo durante el golpe: si el idle es el mismo, el jugador
                // cambia de modo y no ve nada hasta que pega. El modelo de la alabarda se dibuja
                // en diagonal hacia arriba; cuarenta y dos grados la echan hacia adelante y la
                // dejan apuntando, que es como se lleva una lanza y no como se lleva un hacha.
                // Es el mismo recurso que usa la ropera con los cincuenta y ocho. (o_o)
                new Offset(0.02, 0.00, -0.08, -42.0, 0.0, 0.0),
                true,
                // Se echa atras y arriba: la punta sale desde la cadera.
                Track.of(Channel.WINDUP, Curve.LINEAR,
                        new Offset(0.02, 0.06, 0.12, 10.0, 4.0, 2.0)),
                Track.shaking(Channel.WINDUP, Curve.LINEAR, Offset.ZERO,
                        new Offset(0.0, 0.0, 0.010, 1.2, -0.6, 0.4),
                        10.0F, Curve.SMOOTH),
                // La estocada: la mano viaja hacia adelante (z negativo), casi sin rotar. **Va por
                // STRIKE y no por CHOP**: una estocada es un golpe que sale y vuelve (un bump), no
                // un hachazo que cae. Ese es tambien el canal que la tercera persona mapea a la
                // pose de estocada. (o_o)
                Track.of(Channel.STRIKE, Curve.LINEAR,
                        new Offset(-0.02, -0.03, -0.50, -16.0, 6.0, -3.0)),
                // Y vuelve a la cadera.
                Track.of(Channel.RECOVER, Curve.SMOOTH,
                        new Offset(0.03, -0.06, 0.10, 10.0, -4.0, 1.0)),
                // **La lanza se clava hacia adelante y se queda un instante.** Al revés que el
                // resto: la punta sigue un poco en la dirección en que iba, que es lo que hace
                // una estocada que encuentra carne en vez de una que pincha el aire. (o_o)
                Track.of(Channel.IMPACT, Curve.LINEAR,
                        new Offset(0.0, 0.01, -0.05, 4.0, 0.0, 0.0)));
    }

    /** La silueta de un modo de la alabarda, por id. Sin id o desconocido, el corte. (o_o) */
    public static ViewModelProfile halberdFor(String modeId) {
        // **Por el enum y no por el string**, porque el YAML dice "lanza" y el enum dice
        // "lance": comparar contra una sola de las dos formas dejo la lanza con la silueta del
        // corte y la pose "no cambiaba" en el playtest. (o_o)
        return com.cortes.combat.special.HalberdMode.byId(modeId)
                == com.cortes.combat.special.HalberdMode.LANCE
                ? HALBERD_LANCE
                : HALBERD_CUT;
    }

    /**
     * The warhammer: the slowest thing in the game, and the heaviest.
     *
     * <p>Twenty two ticks between swings, so there is time to watch a motion that would read as a
     * twitch on a fast weapon. That is what the duration buys, and it is why this profile has the
     * largest angles in the set rather than the smallest.</p>
     *
     * <p>Almost straight down and barely any lateral, for the same reason the sword's is almost
     * straight down: the crosshair is the thing the player is aiming with, and a swing that ends
     * up off to the side has spent its weight on decoration. The pitch is what carries the mass.</p>
     *
     * <p>No guard track. A warhammer does not go across the body -- it is not a stance weapon and
     * the design gives it no right-click -- and a guard pose on it would teach a posture the
     * weapon cannot hold.</p>
     */
    private static ViewModelProfile warhammer() {
        return ViewModelProfile.owningSwing(
                // Lifted, not drawn back. The wind-up is the only upward motion in the set.
                Track.of(Channel.WINDUP, Curve.LINEAR,
                        new Offset(-0.01, 0.26, -0.06, -22.0, 0.0, 0.0)),
                // A slow tremble, and weighted low: a warhammer at full charge ignores armour, and
                // that should feel like something under load rather than like a fast weapon.
                Track.shaking(Channel.WINDUP, Curve.LINEAR, Offset.ZERO,
                        new Offset(0.0, 0.0, 0.009, 1.1, 0.0, 0.5),
                        9.0F, Curve.SMOOTH),
                // The largest pitch of any profile, and almost no yaw. All of the weight is in
                // the rotation: a translation would move the head and the grip alike and read as
                // a shove no matter how far it went.
                Track.of(Channel.CHOP, Curve.LINEAR,
                        new Offset(0.0, -0.06, -0.10, -168.0, 2.0, -4.0)),
                // Comes most of the way back. A warhammer is not a sword and it does not recover
                // like one.
                Track.of(Channel.RECOVER, Curve.SMOOTH,
                        new Offset(0.0, -0.44, 0.09, 126.0, -2.0, 3.0)));
    }

    /**
     * The arcabuz: four states, and the fourth is the one everything else exists for.
     *
     * <p><b>IDLE needed no track.</b> It is the profile's {@code rest}, and the resting pose is by
     * definition the one with nothing happening -- which is the whole answer to "why is there no IDLE
     * animation". An item with a track for being empty is an item that has to be told to be empty.</p>
     *
     * <p><b>LOADED is a channel and not a state machine</b>, so it fits the framework rather than
     * bending it: the {@code HELD} channel is 1 while a firestone is in the gun, and the track on it
     * moves the flintlock down and squares the weapon against the shoulder. One track, and the weapon
     * is either loaded or it is not.</p>
     *
     * <p><b>RELOAD tilts the muzzle down and over, and comes back.</b> Half a second, a bump, and the
     * muzzle goes to <em>down</em> because the player's hand is putting a ball in the pan of a gun,
     * which is down and to the side. It is the only weapon here whose reload is a motion at all.</p>
     *
     * <p><b>SHOOT is the reason the fuse is a ramp and not a bump.</b> A bump is over in a few ticks
     * and a fuse is a second, so a bump would finish before the player saw it begin. The recoil kicks
     * hard and then the weapon settles back over the rest of the burn, and the channel only reaches
     * zero when the server says the shot is over.</p>
     */
    private static ViewModelProfile arcabuz() {
        return ViewModelProfile.heldAs(
                // IDLE: a long gun held across the body, muzzle down at the ground in front of you.
                //
                // **The pitch is -20 and it used to be -12, and the reason is a question the
                // playtest asked: "the loaded pose and the unloaded one point the same way".**
                // They did, and not by accident -- the LOADED track carried a pitch of exactly zero,
                // so both states were the rest's own -12 and the only thing that changed between
                // them was how deep the gun sat. Two poses that differ in depth and not in angle
                // are one pose.
                //
                // The convention, so it does not have to be re-derived: `pitch` becomes a rotateX
                // in the item's own frame, `-Z` is away from the camera, and a positive rotateX
                // carries the muzzle up. **Negative is nose down.** So "aim a bit at the ground" is
                // a more negative number and there is nothing to import from anywhere else.
                new Offset(0.0, -0.06, 0.10, -20.0, 0.0, 0.0),
                true,
                  // LOADED: the gun comes DOWN and forward, and comes UP level with the sight line.
                  //
                  // **The pitch is +18, and it is positive because the states have to differ.**
                  // It adds to the rest's -20 and lands the loaded weapon at -2: level, which is
                  // what "apunta al frente" asks for. Zero here would put it back at -20, which is
                  // the bug this track was fixed for.
                  //
                  // **The depth is half of what it was, because the playtest said "too low".**
                  // Ten centimetres down from a rest that is already six is a gun at the player's
                  // knees; five is a gun that has been brought down onto the pan and no further.
                  Track.of(Channel.HELD, Curve.LINEAR,
                          new Offset(0.0, -0.05, -0.06, 18.0, 0.0, 0.0)),
                  // RELOAD: the hand going to the pan, down and to the side. The only track in
                  // this file that carries roll, because that is what makes it read as *ladeado*
                  // rather than as a weapon that slid sideways.
                  //
                  // **This offset has now been cut twice and tripled once, and the three numbers
                  // are the three things that were wrong with it.** It started at z = 0.24 -- a
                  // quarter of a block *toward the camera* -- with a pitch of 46, written back when
                  // the channel was a ten tick bump that nothing in the game ever started, so it
                  // had never been seen on screen once. The first time it ran, it dragged the
                  // weapon into the lens and the playtest called the gun enormous. Cutting it to
                  // five centimetres and sixteen degrees overcorrected into invisibility: the next
                  // playtest said the reload had no motion at all. Twelve centimetres and sixteen
                  // degrees on a first person arm is not a movement, it is noise -- the weapon has
                  // to travel far enough that the eye reads it as an arm moving rather than a
                  // model drifting. This is the third cut, and the first one to have been chosen
                  // by watching the reload rather than by reasoning about how far twenty
                  // centimetres looks.
                  Track.of(Channel.RELOAD, Curve.LINEAR,
                          new Offset(0.10, -0.26, 0.10, 34.0, 0.0, 14.0)),
                // SHOOT: the recoil, four ticks, started by the fuse going out.
                  // up and back" while every sign pointed it down and toward the lens. The playtest
                  // called it "it goes down instead of forward", which is this line, read correctly
                  // for the first time.
                  Track.of(Channel.SHOOT, Curve.LINEAR,
                          new Offset(0.0, -0.16, 0.26, 30.0, 0.0, 0.0)),
                // The bayonet. This is the left click, and it was the one hole in the profile:
                // the three tracks above are all the RIGHT button, so a swing did nothing at all in
                // first person -- the gun stayed exactly where it was while it hit.
                //
                // **A thrust, and not a chop, and barely a rotation.** A bayonet poke is mostly
                // translation: the weapon goes forward a little and stays pointed where it was
                // aimed. The ropera's is 0.62 into the screen and sixty degrees of pitch, which is
                // right for a one-handed lunge and wrong here twice over -- a musket is held in
                // both hands and pivots through the shoulder rather than the wrist, and its point
                // is a bayonet rather than a metre and a half of rapier. So this is under half
                // the push and under a quarter of the rotation.
                //
                // **The pitch is negative, and it drives the muzzle DOWN, not up to the sight
                // line.** The old comment here said the opposite -- that a jab "brings the muzzle
                // level" -- and that was never true: a track's numbers are *added* to the rest's
                // (`ViewModelProfile#evaluate` starts at `rest`), so a negative pitch on top of a
                // nose-down rest is more nose-down. A comment that asserts the wrong sign is worse
                // than no comment, because the next reader tunes against it.
                //
                // What the poke is: the barrel drops as the arm drives it, the point stays roughly
                // where it was aimed, and the whole thing is a small motion. Which is why this is
                // mostly the -0.28 of translation and only fourteen degrees of rotation.
                //
                // **These numbers are written, not played.** What a bayonet poke should read like
                // on screen is a playtest question, and it is a short one to answer because the
                // weapon has a point in frame that moves about a hand's width. Note that raising
                // the rest to -20 also deepens this one by the same eight degrees, because the two
                // add.
                Track.of(Channel.STRIKE, Curve.EXPO,
                        new Offset(0.0, -0.02, -0.28, -14.0, 0.0, 0.0)),
                // And back. The overshoot is what makes it a jab rather than a machine returning
                // to a position, which is the same reason the ropera's recover goes past the line.
                Track.of(Channel.RECOVER, Curve.SMOOTH,
                        new Offset(0.0, 0.01, 0.09, 6.0, 0.0, 0.0)));
    }

    /**
     * The axe: a swing with the whole body behind it, and a tremble worth feeling.
     *
     * <p><b>Its tempo is 0.85, the slowest in the set after the warhammer, and that is the
     * playtest's word.</b> The first pass at 0.9 was called "inusable", and the difference matters:
     * slow is a cost the player chose, and unusable is a weapon that does not do its job. So it
     * gave up a little speed for reach -- 2.6 became 2.9 -- and the cone went from 40 to 35.</p>
     *
     * <p><b>The charge is a bonus of two and it does not change the tempo.</b> A charged swing has
     * to lose on damage per second to tapping, or holding the button is free damage; at 2.0 over
     * sixty ticks the charged hit is eighty six percent of what fast tapping produces, which is a
     * real cost for a real payoff. A bonus of 1.2 over seventy was tried first and it came out
     * forty four percent <em>below</em> tapping, which is not a choice, it is a trap.</p>
     *
     * <p><b>Rework 2026-12-13: un tajo diagonal, no un martillo.</b> El gesto viejo subia y
     * bajaba casi en linea recta, y en un hacha de asta eso se leia como una pala mas pesada: sin
     * giro, sin filo. Ahora el amague levanta la cabeza <em>por encima del hombro</em> (yaw y
     * roll), el tajo baja y cruza mientras la hoja rueda por el corte, y la vuelta la sube por el
     * otro lado. La diagonal es toda la diferencia entre "algo cayo" y "un hacha mordio".</p>
     */
    private static ViewModelProfile axe() {
        return ViewModelProfile.owningSwing(
                // El amague: levantada sobre el hombro y girada, la hoja atras y al costado.
                Track.of(Channel.WINDUP, Curve.LINEAR,
                        new Offset(-0.06, 0.34, -0.12, 50.0, -20.0, -10.0)),
                // Un temblor que se siente, cargado en la mitad alta de la espera.
                Track.shaking(Channel.WINDUP, Curve.LINEAR, Offset.ZERO,
                        new Offset(0.0, 0.0, 0.018, 2.4, -1.2, 0.9),
                        6.5F, Curve.EXPO),
                // **El tajo: abajo Y al costado.** El pitch lleva el peso, el yaw lo saca de la
                // linea y el roll mete el filo en el corte. Un hachazo sin yaw es un martillo; la
                // diagonal es para lo que esta hecha la silueta del hacha.
                Track.of(Channel.CHOP, Curve.LINEAR,
                        new Offset(0.10, -0.30, -0.12, -196.0, 28.0, 16.0)),
                // Vuelve a subir por el otro lado, pesada.
                Track.of(Channel.RECOVER, Curve.SMOOTH,
                        new Offset(-0.04, -0.26, 0.14, 42.0, -16.0, -9.0)));
    }

    /** The viewmodel for a weapon profile, or {@link ViewModelProfile#NONE} if it has none yet. */
    public static ViewModelProfile of(WeaponProfile profile) {
        return TABLE.getOrDefault(profile, ViewModelProfile.NONE);
    }

    /**
     * El Colimador: cebado, haz, rotura del cristal y lente nueva. (o_o)
     *
     * <p><b>No entra en {@link #TABLE} porque no tiene molde de arma.</b> Su verbo es el boton
     * derecho sostenido y el perfil se cuelga del item por el componente (1.21.1) o por la fachada
     * (1.20.1); meterlo en la tabla por {@code WeaponProfile.NONE} le habria dado este perfil a
     * toda herramienta sin molde del juego. (^_^)</p>
     *
     * <p><b>Los cuatro canales son los de {@link Channel#IGNITE}, {@link Channel#BEAM},
     * {@link Channel#SHATTER} e {@link Channel#INSTALL}.</b> El cebado levanta el arma y la echa
     * atras con un temblor que crece; el haz la empuja al frente y la hace vibrar mientras la rampa
     * sube; la rotura del cristal es una sacudida seca hacia atras y abajo; y la lente nueva es el
     * gesto corto de ladeo para encajarla. Los numeros son escritos, no jugados: se ajustan en el
     * playtest. (o_o)</p>
     */
    public static ViewModelProfile colimador() {
        return ViewModelProfile.heldAs(
                // **El mismo porte que el arcabuz**: arma larga llevada cruzada y con la punta
                // baja (pitch -20). Antes el reposo era cero y por eso se veia como un item
                // normal en la mano; la postura de dos manos empieza en esta linea. (o_o)
                new Offset(0.0, -0.06, 0.10, -20.0, 0.0, 0.0),
                false,
                // **La lente es el estado del arma en primera persona.** Sin lente se queda en
                // el reposo bajo; con lente sube y apunta al frente, igual que el arcabuz
                // cargado. (o_o)
                Track.of(Channel.HELD, Curve.LINEAR,
                        new Offset(0.0, -0.05, -0.06, 18.0, 0.0, 0.0)),
                // El cebado: el arma se echa hacia atras y levanta la boca, con un temblor que
                // arranca suave y se vuelve inconfundible cuando falta poco para el haz. (^_^)
                Track.of(Channel.IGNITE, Curve.SMOOTH,
                        new Offset(-0.03, 0.04, 0.08, 6.0, -2.0, 0.0)),
                Track.shaking(Channel.IGNITE, Curve.LINEAR, Offset.ZERO,
                        new Offset(0.0, 0.0, 0.008, 1.2, 0.5, 0.7),
                        16.0F, Curve.EXPO),
                // El haz: la rampa empuja el arma hacia adelante y la nivela sobre la mira; el
                // temblor sostenido es la vibracion del rayo y crece con la misma rampa. (o_o)
                // El haz nivela la punta sobre la mira: parte del porte a -20 y sube 18. (o_o)
                Track.of(Channel.BEAM, Curve.LINEAR,
                        new Offset(0.0, -0.02, -0.24, 18.0, 0.0, 0.0)),
                Track.shaking(Channel.BEAM, Curve.LINEAR, Offset.ZERO,
                        new Offset(0.0, 0.0, 0.010, 1.4, 0.7, 0.9),
                        22.0F, Curve.LINEAR),
                // La rotura del cristal: hacia atras, abajo y con vuelco, como si el estallido
                // empujara la mano. Un solo golpe de diez ticks. (o_o)
                Track.of(Channel.SHATTER, Curve.LINEAR,
                        new Offset(0.05, -0.10, 0.16, -18.0, 6.0, -14.0)),
                // La lente nueva: el arma se ladea y baja para encajar el cristal. (o_o)
                Track.of(Channel.INSTALL, Curve.SMOOTH,
                        new Offset(0.06, -0.14, 0.10, -12.0, 0.0, 16.0)));
    }

    /**
     * The maza: the heaviest motion in the game, and the only one that comes from above.
     *
     * <p><b>A smash, not a swing, and the difference is where it starts.</b> Every other chop in
     * this file lifts the weapon back and brings it down; this one lifts it <em>over the head</em>
     * -- the wind-up carries the largest upward travel of any profile, because a maza is raised and
     * dropped rather than wound and cut. The chop then carries the largest pitch of any profile
     * here, past the warhammer's, because the weapon has the most mass to bring down and the
     * slowest swing in the game to spend doing it.</p>
     *
     * <p><b>The tremble is on SMOOTH and slow.</b> The maza cannot be charged -- its charge
     * profile is NONE -- so the wind-up is short and the shake is a weight rather than a build-up.
     * A fast shake on a weapon that is about to land would read as the item vibrating rather than
     * as something heavy being held up.</p>
     *
     * <p>The recovery is long and stays low, like the warhammer's, for the same reason: a weapon
     * whose damage is the fall has to look like it is being hauled back up.</p>
     */
    private static ViewModelProfile mace() {
        return ViewModelProfile.owningSwing(
                // Raised, and further up than anything else in the file: the maza is hoisted.
                Track.of(Channel.WINDUP, Curve.LINEAR,
                        new Offset(-0.02, 0.36, -0.08, -40.0, 0.0, 0.0)),
                // A slow, heavy shake. SMOOTH so it grows through the short wind-up rather than
                // snapping on, which is what a weight under load looks like.
                Track.shaking(Channel.WINDUP, Curve.LINEAR, Offset.ZERO,
                        new Offset(0.0, 0.0, 0.011, 1.5, 0.0, 0.6),
                        8.0F, Curve.SMOOTH),
                // The smash. The largest pitch in the file, and almost no lateral: the crosshair is
                // what the player is aiming with, and a maza that lands off to the side has spent
                // its weight on decoration.
                Track.of(Channel.CHOP, Curve.LINEAR,
                        new Offset(0.0, -0.34, -0.08, -204.0, 0.0, -3.0)),
                // Hauled back up, and it stays low: the weapon is heavy and does not recover like a
                // sword.
                Track.of(Channel.RECOVER, Curve.SMOOTH,
                        new Offset(0.0, -0.30, 0.12, 96.0, 0.0, 2.0)));
    }

    /**
     * The shovel: a scoop, and the only strike in the file that finishes going UP.
     *
     * <p><b>Every other way of hitting in this table ends low or level, and that is why the shovel
     * needs its own.</b> The sword, the axe, the hammer and the maza all fall onto the crosshair;
     * the ropera, the dagger, the fist and the bayonet all drive forward. A shovel is the one tool
     * whose whole job is <em>moving material</em>, so its swing is a scoop: the head drops and the
     * shaft comes back while the charge builds, and then the load is flung forward and up off the
     * blade. That upward finish is what makes it read as a shovel instead of as a slow sword, and it
     * agrees with the direction the weapon already pushes -- its knockback is 1.365 horizontal
     * against the warhammer's 0.55, the strongest horizontal in the set after the arcabuz's shot.</p>
     *
     * <p>It charges -- 0.4 over thirty-three ticks, read from {@code WeaponTables} rather than
     * guessed here -- so the wind-up is most of what the player watches and it carries a tremble
     * weighted on EXPO: a suggestion at half and unmistakable at full, the same shape the maza and
     * the axe use.</p>
     *
     * <p><b>These numbers are written, not played.</b> What a scoop reads like on screen is a
     * playtest question, and the one part that is derived rather than chosen is the direction: the
     * push is horizontal, so the throw is forward and up.</p>
     */
    private static ViewModelProfile shovel() {
        return ViewModelProfile.owningSwing(
                // The load: the head drops and the shaft comes back toward the body, which is a
                // shovel gathering something off the ground in front of it. The roll tips the blade
                // so it faces the load rather than the player.
                Track.of(Channel.WINDUP, Curve.LINEAR,
                        new Offset(-0.03, -0.16, 0.16, -30.0, -10.0, 10.0)),
                Track.shaking(Channel.WINDUP, Curve.LINEAR, Offset.ZERO,
                        // **El temblor subio de 0,014 a 0,030 para la carga del orbe.** El playtest
                        // pidio que el arma "tiemble bastante" mientras se carga la esfera, y este
                        // temblor es el mismo canal que usa la carga del izquierdo -- la pala es una
                        // sola arma y su gesto de juntar es uno. Al doble se lee como algo que se
                        // esta por soltar en vez de un pulso.
                        new Offset(0.0, 0.0, 0.030, 1.6, 0.8, 0.8),
                        13.0F, Curve.EXPO),
                // The throw. Forward and up, which is the half of a shovel that no other profile
                // does: a scoop that ends where it started is a shovel that never emptied. EXPO so
                // it LEAVES rather than easing out -- a flung load does not decelerate on the way to
                // the target, and a motion that does reads as an arm reaching.
                Track.of(Channel.STRIKE, Curve.EXPO,
                        new Offset(0.0, 0.28, -0.60, 46.0, 0.0, -6.0)),
                // And down the same line, so the follow-through is the arm coming back to the
                // ground rather than a second motion.
                Track.of(Channel.RECOVER, Curve.SMOOTH,
                        new Offset(0.0, -0.20, 0.18, -34.0, 0.0, 5.0)));
    }

    /**
     * The hoe: two motions, because it is the only weapon that fights an area with its ordinary
     * swing <b>and</b> its right button.
     *
     * <p><b>The left click is a reap, and the width is the whole reason it has a profile.</b> The
     * hoe's own cone is the widest in the game at sixty by fifty degrees and its ordinary strike
     * reaches six things at once, so the motion has to say "this takes the whole front" rather than
     * "this takes the thing in front". Every other chop in this table falls onto the crosshair; this
     * one comes across, with a hundred and twelve degrees of yaw against the halberd's sixty-two and
     * a roll that turns the head over like a scythe. The crosshair is still the centre of the cone,
     * because the cone is centred on the gaze -- but the blade is not the only thing that moves.</p>
     *
     * <p><b>The right button is a full cleave, and it is the one motion in the game that goes past a
     * half turn.</b> The halberd throws the same {@code MULTI_HIT} special on the same {@code SWEEP}
     * channel with a third of the angle; the hoe is the weapon whose whole argument is clearing a
     * room, so its sweep is written as the blade going all the way around the grip and arriving from
     * the other side. It reads as a circle because it is one.</p>
     *
     * <p><b>No wind-up track</b>, because the hoe cannot be charged ({@code ChargeProfile.NONE}) and
     * a track on a channel that is always zero is a comment that costs a sum. No tremble for the
     * same reason: there is no charge to grow one.</p>
     */
    private static ViewModelProfile hoe() {
        return ViewModelProfile.owningSwing(
                // The reap. Nearly an entire item of lateral travel and a hundred and twelve degrees
                // of yaw, because a weapon that reaches six bodies at arm's length has to look like
                // it is sweeping a field rather than stabbing one of them.
                //
                // **Los dos signos estaban al reves, y el "arreglo" anterior volteo el eje
                // equivocado.**
                //
                // Hay dos ejes aca y los dos tienen signo: `x` mueve la mano a la derecha y `yaw`
                // la gira a la izquierda. El tajo salia por la derecha de la pantalla y el comentario
                // viejo decia haberlo mandado a la izquierda volteando el yaw de +112 a -112 -- o
                // sea, **al reves**: con `x` todavia en +0,92 (casi un item a la derecha) y el yaw
                // tambien en negativo, los dos ejes empujaban para el mismo lado y el arma se iba de
                // cuadro. El playtest es la prueba: seguia yendose a la derecha despues del
                // "arreglo", y lo que lo delataba era que el cambio de signo no habia cambiado el
                // sintoma.
                //
                // Ahora los dos van para el mismo lado de verdad: **x negativo y yaw positivo**, que
                // es la izquierda, y el tajo cruza la pantalla en vez de salirse de ella.
                //
                // **El roll NO se toca.** Es lo que hace que la hoja se de vuelta como una guadana
                // en vez de barrer recto: el roll la convierte en una cosecha, y girarlo con el yaw
                // le daria la direccion nueva perdiendo el gesto.
                Track.of(Channel.CHOP, Curve.LINEAR,
                        new Offset(-0.92, -0.12, -0.24, -30.0, 112.0, -56.0)),
                // The cleave. A hundred and ninety degrees is past a half turn, so the head starts
                // behind the player's shoulder and comes all the way around to the hand. The roll
                // turns it over on the way, which is what makes it a harvest rather than a spin.
                //
                // **El `x` cruza para la izquierda por lo mismo que el tajo.** El barrido ya giraba
                // para ese lado -- `+190` es izquierda, y se queda --, asi que lo unico que lo sacaba
                // de cuadro era la deriva lateral hacia la derecha. Un eje girado a la izquierda con
                // la mano yendose a la derecha es la misma contradiccion que tenia el tajo.
                Track.of(Channel.SWEEP, Curve.LINEAR,
                        new Offset(-0.70, -0.22, -0.16, -26.0, 190.0, -72.0)));
    }
}
