/**
 * Libreria generica de <b>animaciones por entidad</b>, hecha por codigo y sin saber de ningun
 * bicho. (o_o)
 *
 * <p><b>Que resuelve.</b> El servidor no puede mover el modelo de una entidad; el cliente si.
 * Esta libreria manda tres datos (entidad, id de clip y duracion), deja que el cliente resuelva el
 * clip en su registro y aplica la {@code AnimationDefinition} al modelo despues de la pose de
 * vanilla. Una animacion nueva es una definicion registrada, no una clase nueva. (o_o)</p>
 *
 * <p><b>Que NO asume.</b> No conoce al Warden ni a ningun otro mob: los clips se registran desde
 * afuera y el unico enganche de renderer es uno para todos los {@code LivingEntityRenderer}. Un
 * proyecto que copie el paquete cambia dos lineas (el id del payload y el emisor de paquetes) y el
 * resto sirve igual. El detalle de uso esta en {@code docs/anim-library.md}. (o_o)</p>
 *
 * <p><b>Limite conocido:</b> el modelo de la entidad tiene que ser un {@code HierarchicalModel};
 * un modelo plano se ignora sin romper nada. (o_o)</p>
 */
package com.cortes.combat.anim;
