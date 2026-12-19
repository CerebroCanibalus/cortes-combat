package com.cortes.combat.warden;

/**
 * Todos los numeros del Warden reworkeado, en un record configurable. (o_o)
 *
 * <p><b>El mismo molde que {@code BowTuning} y {@code CrossbowTuning}, y por la misma razon.</b> Los
 * numeros se leen juntos, los usa el servidor para decidir y el cliente para dibujar tells, y
 * "rework apagado" tiene que devolver el Warden de vanilla en TODAS las puertas. Un record con un
 * {@code enabled} adentro es un solo lugar donde olvidarse. (^_^)</p>
 *
 * <p><b>{@link #DESIGN} es tambien el valor antes de que la config cargue</b>, con el mismo criterio
 * que {@code ServerConfig.combatRework()}: contesta "si" mientras no exista la spec. Puro a
 * proposito, para que {@link WardenRules} siga corriendo en JVM pelada. (o_o)</p>
 *
 * <p><b>Los danos de los ataques de la fase 2 estan aca y sus relojes no.</b> El dano es balance: se
 * sube y se baja sin recompilar. La telegrafia y la duracion son LECTURA: si el aviso dura menos de
 * lo que tarda una persona en reaccionar, el ataque deja de ser esquivable y no hay numero que lo
 * arregle. Por eso viven en {@link WardenAttack}, con la tabla a la vista. (o_o)</p>
 */
public record WardenTuning(
        boolean enabled,
        float maxHealth,
        double hearingBlocks,
        int aggroPerRumor,
        int aggroPerHit,
        int aggroPerSensorBreak,
        int aggroDecay,
        double poiFarBlocks,
        double poiNearBlocks,
        int fatiguePerHit,
        int fatigueThresholdFull,
        int fatigueThresholdEmpty,
        int exposedTicks,
        int summonMinTicks,
        int summonMaxTicks,
        int sensorMinTicks,
        int sensorMaxTicks,
        double farRangeBlocks,
        int attackCooldownFullTicks,
        int attackCooldownLowTicks,
        float tendrilDamage,
        float clawLeapDamage,
        float stompDamage,
        float chargeDamage,
        float lanceDamage,
        float vomitDamage,
        double engageMinBlocks,
        double engageMaxBlocks,
        boolean infectTrail,
        boolean infectMobs,
        double infectMobsRadius,
        int infectMobsInterval,
        double aggroRange,
        int aggroCalmTicks,
        int aggroEvadeTicks,
        int aggroPerNoise,
        int mindTicks,
        int mindSlowness,
        int bossClearTicks,
        int digCooldownTicks,
        double digRadiusBlocks,
        float abilityPenetration,
        float meleePenetration,
        float meleeDamage,
        int meleeCooldownTicks,
        double fleeRadius,
        int fleeInterval,
        float hordeDamage,
        int hordeExhaustTicks,
        double speed,
        double aggroPressBlocks,
        double bossSpeed,
        double digMaxBlocks,
        double chaseDigMinBlocks,
        int chaseDigCooldownTicks) {

    /** Los numeros de partida del diseno aprobado ({@code docs/warden-rework.md} 8). (o_o) */
    public static final WardenTuning DESIGN = new WardenTuning(
            true,
            // **La vida sube a 725**: +100 pedidos sobre los 625 del rework, en las dos patas y en el
            // TOML del playtest. Un jefe de 4,8 s de requiem y nueve almas merece aguantar mas. (o_o)
            725.0F,
            // **El radio de escucha sube un 30 %**: 32 -> 41.6, con el mixin de los listeners de
            // sculk subiendo los suyos lo mismo (8 -> 11, 16 -> 21). (o_o)
            41.6D,
            2,
            6,
            12,
            1,
            28.0D,
            6.0D,
            10,
            90,
            40,
            70,
            900,
            1800,
            900,
            1500,
            8.0D,
            70,
            35,
            7.8F,
            15.6F,
            // La ola del pisoton con 8,58 y la embestida con 11,7 (+30 % de playtest): la ola es presion y el ariete es el
            // golpe caro que ahora tambien clava. (o_o)
            8.58F,
            11.7F,
            // El haz de la hipnosis ahora cobra: 3 de dano base (2 con la rabia al 50 %). Es el
            // ataque de control, y una hipnosis que no cuesta vida se come caminando. (o_o)
            3.9F,
            // **El golpe del gob, y es UNO.** El playtest lo reporto como "danos por varios ticks
            // sin cooldown": el impacto y los siete brotes que sembraba cobraban todos. Ahora los
            // brotes son el dibujo y el unico dano es este, mas alto que los 6 del zarcillo. (o_o)
            11.7F,
            0.0D,
            // El techo de enganche: con 24 los zarcillos de treinta bloques y la lanza de cuarenta
            // nunca se elegian a su alcance real, porque `fits` recorta contra este numero. A 32 la
            // pared y el haz llegan, y las demas habilidades no se mueven: cada una tiene su propio
            // techo por debajo. (o_o)
            32.0D,
            true,
            true,
            16.0D,
            20,
            50.0D,
            600,
            2400,
            2,
            100,
            3,
            200,
            360,
            4.0D,
            0.30F,
            0.80F,
            // El golpe basico: 28,44 (13,44 + 15 del playtest). El Warden ya no da golpes
            // fantasmas (la animacion de vanilla se apaga en la fase 2) y el unico cuerpo a
            // cuerpo que tiene es este. (o_o)
            28.44F,
            20,
            16.0D,
            20,
            10.4F,
            100,
            // **+30 % pedido**: 0,192 -> 0,2496 en el escondite y 0,208 -> 0,2704 en la pelea.
            0.2496D,
            12.0D,
            0.2704D,
            // **El techo de la excavacion y la persecucion.** Cuarenta bloques: mas lejos el jefe
            // suelta al jugador y la zona de pelea se puede abandonar. La persecucion arranca a 24
            // y paga un minuto, para que no sea el estado normal. (o_o)
            40.0D,
            24.0D,
            1200);

    /** Los de vanilla, para cuando el rework esta apagado. (o_o) */
    public static final WardenTuning VANILLA = new WardenTuning(
            false, 500.0F, 0.0D, 0, 0, 0, 0, 0.0D, 0.0D, 0, 0, 0, 0, 0, 0, 0, 0, 8.0D,
            0, 0, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0D, 0.0D, false, false, 1.0D, 20, 0.0D, 0, 0, 0,
            0, 0, 0, 0, 0.0D, 0.0F, 0.0F, 0.0F, 0, 0.0D, 0, 0.0F, 0, 0.30D, 0.0D, 0.30D,
            40.0D, 24.0D, 1200);

    public WardenTuning {
        // **Dos ventanas de cero dividen por cero.** El TOML ya limita, pero el record es lo que
        // usan las dos patas y el fallback, y un rango invertido haria un `nextInt` que revienta en
        // el tick. Un clamp aca cuesta nada y ahorra un crash que se reporta como bug del mod. (o_o)
        summonMaxTicks = Math.max(summonMinTicks, summonMaxTicks);
        sensorMaxTicks = Math.max(sensorMinTicks, sensorMaxTicks);
        maxHealth = Math.max(1.0F, maxHealth);
        // Y el descanso de la fase 2: el de vida baja nunca puede ser mayor que el lleno, o la
        // escalada iria al reves y el jefe atacaria MAS seguido con la vida entera. (o_o)
        attackCooldownLowTicks = Math.max(0, Math.min(attackCooldownLowTicks, attackCooldownFullTicks));
        tendrilDamage = Math.max(0.0F, tendrilDamage);
        clawLeapDamage = Math.max(0.0F, clawLeapDamage);
        stompDamage = Math.max(0.0F, stompDamage);
        chargeDamage = Math.max(0.0F, chargeDamage);
        vomitDamage = Math.max(0.0F, vomitDamage);
        // Y la ventana de enganche: un techo mas chico que el piso dejaria al Warden sin ningun
        // ataque posible, que es una pelea que no empieza. (o_o)
        engageMaxBlocks = Math.max(engageMinBlocks, engageMaxBlocks);
        // La conversion de mobs: un intervalo de cero convertiria el mundo en un escaneo por tick y
        // un radio de cero no alcanzaria ni a la propia sombra. Los dos tienen piso. (o_o)
        infectMobsInterval = Math.max(1, infectMobsInterval);
        infectMobsRadius = Math.max(1.0D, infectMobsRadius);
        // El aggro tipado: el rango de sosten con piso, y los dos relojes y la ganancia por ruido
        // sin negativos (un reloj negativo seria una gracia instantanea y un ruido negativo curaria
        // el aggro). Un rango de cero no detectaria nada. (o_o)
        aggroRange = Math.max(1.0D, aggroRange);
        aggroCalmTicks = Math.max(0, aggroCalmTicks);
        aggroEvadeTicks = Math.max(0, aggroEvadeTicks);
        aggroPerNoise = Math.max(0, aggroPerNoise);
        // El control mental y la excavacion, con el mismo criterio: un reloj negativo seria una
        // duracion infinita o instantanea y un radio de cero no encontraria ni el piso. El
        // amplificador de lentitud se limita a 0..6 (mas alla el Warden queda clavado). (o_o)
        mindTicks = Math.max(0, mindTicks);
        mindSlowness = Math.max(0, Math.min(6, mindSlowness));
        bossClearTicks = Math.max(0, bossClearTicks);
        digCooldownTicks = Math.max(0, digCooldownTicks);
        digRadiusBlocks = Math.max(1.0D, digRadiusBlocks);
        // La penetracion es una fraccion (0..1) y el golpe basico, si existe, no puede pegar mas
        // rapido que un tick ni tener un radio de huida negativo. (o_o)
        abilityPenetration = Math.max(0.0F, Math.min(1.0F, abilityPenetration));
        meleePenetration = Math.max(0.0F, Math.min(1.0F, meleePenetration));
        meleeDamage = Math.max(0.0F, meleeDamage);
        meleeCooldownTicks = Math.max(1, meleeCooldownTicks);
        fleeRadius = Math.max(0.0D, fleeRadius);
        fleeInterval = Math.max(1, fleeInterval);
        // El grito de la horda: el dano no puede ser negativo y el agotamiento de cero apagaria la
        // contra del ataque (el jefe se quedaria gritando y pegando sin pagar nada). (o_o)
        hordeDamage = Math.max(0.0F, hordeDamage);
        hordeExhaustTicks = Math.max(0, hordeExhaustTicks);
        // **La velocidad es la contra de todo el kit.** Un jefe mas rapido que el jugador convierte
        // cada esquiva en una persecucion perdida: el jugador no puede crear distancia, y las seis
        // habilidades de area dejan de tener sentido. Con el jefe mas lento, la distancia se crea
        // caminando y el que la cierra es la excavacion, que se ve venir. (o_o)
        //
        // **Dos velocidades: escondite y pelea.** El playtest del 2026-12-10 lo dejo claro: 0,16 se
        // sentia arrastrado, 0,20 alcanzaba. Despues subieron 20/30 % (0,192 / 0,208) y el pedido
        // del 2026-12-16 las sube otro 30 % mas: 0,2496 en el escondite y 0,2704 en la pelea. (o_o)
        speed = Math.max(0.02D, Math.min(0.6D, speed));
        bossSpeed = Math.max(0.02D, Math.min(0.6D, bossSpeed));
        // **El radio de PRESION es la otra mitad del aggro.** La gracia solo se refresca si el
        // jugador esta encima (o haciendo ruido): la presencia a treinta bloques ya no sostiene el
        // medidor para siempre, que era el bug de "el aggro no baja nunca". Ver
        // `WardenEngine#sampleTypedAggro`. (o_o)
        aggroPressBlocks = Math.max(0.0D, aggroPressBlocks);
        // **El techo de la excavacion y su persecucion.** Un techo de cero la apagaria entera y un
        // arranque mas alla del techo seria una puerta que nunca abre; el enfriamiento negativo
        // seria una persecucion instantanea. (o_o)
        digMaxBlocks = Math.max(1.0D, digMaxBlocks);
        chaseDigMinBlocks = Math.max(1.0D, Math.min(chaseDigMinBlocks, digMaxBlocks));
        chaseDigCooldownTicks = Math.max(0, chaseDigCooldownTicks);
    }
}
