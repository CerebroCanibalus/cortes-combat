package com.cortes.combat.ranged;

/**
 * El dato minimo que un perno lleva al cliente: <b>que modulo lo tiro y que nivel tenia el arma</b>.
 *
 * <p>Lo implementa el mixin de {@code AbstractArrow} en las dos patas, cada una con su forma de
 * {@code SynchedEntityData}. El cliente solo lo lee para dibujar la cuerda del Arpon; el impacto y
 * el dano corren en el servidor, donde el modulo ademas viaja en {@code persistentData}. (o_o)</p>
 */
public interface CrossbowArrowSync {

    /** El ordinal de {@link CrossbowModule}, o 0 (NONE). (o_o) */
    int ccModule();

    void ccSetModule(int module);

    /** El nivel de la plantilla con la que se disparo (0..4). (o_o) */
    int ccLevel();

    void ccSetLevel(int level);

    /** El id de entidad del tirador, para la cuerda del Arpon en el cliente. (o_o) */
    int ccOwner();

    void ccSetOwner(int ownerId);

    /** Si la cuerda del perno se dibuja ahora mismo: volando, o clavado mientras se tira. (o_o) */
    boolean ccRope();

    void ccSetRope(boolean rope);
}
