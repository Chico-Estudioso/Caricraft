package com.chicoestudioso.caricraft.network;

/**
 * Acciones que el CariPhone puede solicitar al servidor. El servidor valida cada una.
 * El orden forma parte del protocolo: añadir siempre al final e incrementar
 * {@link com.chicoestudioso.caricraft.CaricraftConstants#PROTOCOL_VERSION} si se reordena.
 */
public enum PhoneAction {
    /** Pide un snapshot actualizado. */
    REQUEST_SNAPSHOT,
    /** arg1 = id del artículo. */
    BUY_ITEM,
    /** arg1 = id de la misión. */
    ACCEPT_MISSION,
    /** arg1 = id de la misión. */
    ABANDON_MISSION,
    /** arg1 = id de la misión. */
    CLAIM_MISSION,
    /** arg1 = id de la misión. Entrega los ítems que pide. */
    DELIVER_MISSION,
    /** arg1 = nombre del jugador. */
    INVITE_PLAYER,
    /** arg1 = UUID de quien invita. */
    ACCEPT_INVITE,
    /** arg1 = UUID de quien invita. */
    DECLINE_INVITE,
    /** arg1 = UUID del invitado. */
    CANCEL_INVITE,
    /** Primera pulsación de desvincular: pide confirmación. */
    LEAVE_PARTY,
    /** Segunda pulsación: confirma la desvinculación. */
    CONFIRM_LEAVE_PARTY,
    /** arg1 = id del tema. */
    SELECT_THEME,
    /** arg1 = texto de la nota. */
    ADD_NOTE,
    /** Adelanta el Desafío Dúo a la noche actual. */
    CHALLENGE_BRING_FORWARD,
    /** arg1 = id de la oferta del Mercado. */
    MARKET_BUY,
    /** Fija el campamento en la hoguera encendida más cercana. */
    CAMP_SET,
    /** arg1 = {@code camp} o {@code partner}. */
    CAMP_TRAVEL,
    /** arg1 = id de la foto que el cliente quiere ver. */
    PHOTO_REQUEST,
    /** arg1 = id de la foto que se borra del álbum. */
    PHOTO_DELETE,
    /** Petición de viaje al compañero: arg1 = {@code go} (ir hacia él) o {@code bring} (traerlo). */
    TRAVEL_REQUEST,
    /** Acepta la petición de viaje recibida. */
    TRAVEL_ACCEPT,
    /** Rechaza la petición recibida o cancela la enviada. */
    TRAVEL_DECLINE,
    /** Abre el CariBox (cofre compartido). */
    CARIBOX_OPEN,
    /** Activa o desactiva los consejos del CariPhone en el chat (personal). */
    TOGGLE_TIPS,
    /** Abre el regalo misterioso del día (Cobbleverse). */
    CV_GIFT,
    /** Compra en la tienda Cobbleverse: arg1 = id de la oferta. */
    CV_BUY,
    /** Vende un Pokémon del equipo por CobbleDollars: arg1 = UUID del Pokémon. */
    CV_SELL,
    /** Intercambio prodigioso: arg1 = UUID del Pokémon que se envía. */
    CV_WONDER,
    /** Abre una caja del CobbleCentro: arg1 = id de la caja. */
    CV_CRATE,
    /** Tirada de la tragaperras: arg1 = posición de la apuesta. */
    CV_SPIN,
    /** Mejora de un Pokémon: arg1 = id de la mejora, arg2 = UUID del Pokémon. */
    CV_UPGRADE,
    /** Fusión de objetos: arg1 = id de la fusión. */
    CV_FUSE,
    /** Centro Pokémon de bolsillo: curar el equipo. */
    CV_HEAL,
    /** Mandar de expedición: arg1 = "destino:horas", arg2 = UUID del Pokémon. */
    CV_EXP_START,
    /** Recoger al Pokémon que ha vuelto de la expedición (con su botín). */
    CV_EXP_CLAIM,
    /** Hacer volver antes al Pokémon (sin botín). */
    CV_EXP_CANCEL,
    /** Activa o desactiva la brújula del aviso de variocolor (personal). */
    TOGGLE_SHINY_COMPASS,
    /** Meter Carins en la hucha. arg1 = cantidad o {@code all}. */
    SAVINGS_DEPOSIT,
    /** Sacar Carins de la hucha. arg1 = cantidad o {@code all}. */
    SAVINGS_WITHDRAW,
    /** Entrenador personal: un nivel para el Pokémon arg1 (UUID). */
    CV_TRAIN,
    /** Comprar en la Tienda Élite: arg1 = id del artículo. */
    ELITE_BUY,
    /** Cambio de monedas de la Tienda Élite: arg1 = dirección (BUY_EMERALD…), arg2 = cantidad (esmeraldas o paquetes). */
    ELITE_EXCHANGE,
    /** Cambia la página del álbum de CariLens: arg1 = número de página (desde 0). */
    PHOTO_PAGE,
    /** Papelera: tira el montón del hueco. arg1 = «idMenú:hueco», arg2 = «all» para todos los de ese tipo. */
    TRASH_SLOT,
    /** Papelera: tira lo que lleva el ratón. arg1 = id del menú. */
    TRASH_CURSOR,
    /** Papelera: recupera lo último tirado (y devuelve lo cobrado). */
    TRASH_UNDO,
    /** Ordena el inventario al que pertenece un hueco. arg1 = «idMenú:hueco». */
    SORT_INVENTORY,
    /** Taller, Infusor: arg1 = hueco del inventario, arg2 = «idEncantamiento|nivel». */
    WORKSHOP_INFUSE,
    /** Taller, Desencantador: arg1 = hueco del inventario, arg2 = id del encantamiento que pasa a un libro. */
    WORKSHOP_DISENCHANT,
    /** Compañía: funda la aldea donde está el jugador (o la cambia de sitio). arg1 = nombre. */
    COMPANY_FOUND,
    /** Compañía: contrata a un compañero nuevo. */
    COMPANY_HIRE,
    /** Compañía: arg1 = id del compañero, arg2 = oficio. */
    COMPANY_JOB,
    /** Compañía: que te siga o que vuelva a la aldea. arg1 = id. */
    COMPANY_FOLLOW,
    /** Compañía: hablar con él. arg1 = id. */
    COMPANY_TALK,
    /** Compañía: despedirlo. arg1 = id. */
    COMPANY_DISMISS,
    /** Compañía: interacción en persona. arg1 = id, arg2 = interacción (chat, greet, joke, compliment, hug, flirt, kiss). */
    COMPANY_INTERACT,
    /** Compañía: pedirle matrimonio (con un anillo de boda sin grabar). arg1 = id. */
    COMPANY_PROPOSE,
    /** Familia: tener un bebé. arg1 = id del compañero pareja, o vacío para pedírselo a la pareja jugador. */
    FAMILY_BABY,
    /** Familia: divorciarse. */
    FAMILY_DIVORCE,
    /** Familia: aceptar la boda o el bebé que te han pedido. */
    FAMILY_ACCEPT,
    /** Familia: rechazarlo. */
    FAMILY_DECLINE,
    /** Aldea: inaugurarla y ser su alcalde. arg1 = nombre. */
    TOWN_INAUGURATE,
    /** Aldea: impuesto en %. arg1 = número. */
    TOWN_TAX,
    /** Aldea: pasar la tesorería al monedero. */
    TOWN_COLLECT,
    /** Aldea: préstamo del banco. arg1 = Carins. */
    TOWN_LOAN,
    /** Aldea: devolver al banco. arg1 = Carins o «all». */
    TOWN_REPAY,
    /** Aldea: ceder la alcaldía al otro miembro del dúo. */
    TOWN_MAYOR,
    /** CariChat: abrir una conversación (id del compañero o «village»); vacío para cerrarla. */
    CHAT_OPEN,
    /** CariChat: enviar un mensaje. arg1 = conversación, arg2 = texto. */
    CHAT_SEND,
    /** Infusor mecánico: entregar los bloques de diamante y esmeralda para estrenarlo. */
    MECH_DELIVER,
    /** Infusor mecánico: comprar orbes. arg1 = «1» o «16». */
    MECH_BUY_ORBS,
    /** Infusor mecánico: pagar la siguiente infusión (o mecanizar por primera vez). arg1 = hueco del inventario. */
    MECH_INFUSE,
    /** Infusor mecánico: volver a tirar las 3 opciones. arg1 = hueco. */
    MECH_REROLL,
    /** Infusor mecánico: elegir una opción. arg1 = hueco, arg2 = 0, 1 o 2. */
    MECH_CHOOSE,
    /** Infusor mecánico: desmontar (devuelve la mitad de los orbes). arg1 = hueco. */
    MECH_DISASSEMBLE,
    /** Infusor mecánico: runa de color. arg1 = hueco, arg2 = color (o vacío para quitarla). */
    MECH_RUNE,
    /** Infusor mecánico: liberar el hueco de un tipo cuya herramienta se perdió (sin devolver orbes). arg1 = tipo. */
    MECH_RELEASE,
    /** Infusor mecánico: mecanizar un tótem de inmortalidad (nivel I y II). arg1 = hueco. */
    MECH_TOTEM,
    /** Acuñadoras: recoger lo acuñado (solo de noche). arg1 = «dimensión|x|y|z». */
    MINTER_COLLECT,
    /** Compañía: abrir el equipo (armadura, arma y flechas) de un compañero cercano. arg1 = id. */
    COMPANY_EQUIP,
    /** Compañía: «quédate aquí» o «vuelve a la aldea». arg1 = id, arg2 = here | village. */
    COMPANY_STAY,
    /** Aldea: curar a todos los aldeanos (Carins). */
    TOWN_HEAL,
    /** Aldea: declarar una construcción donde está el jugador. arg1 = tipo (graveyard…). */
    TOWN_BUILD,
    /** Gestión: asignar casa (cama) a un vecino. arg1 = id, arg2 = clave de la cama o vacío para quitarla. */
    COMPANY_HOME,
    /** Gestión: convocar a un vecino junto al jugador. arg1 = id. */
    COMPANY_SUMMON,
    /** Gestión: ampliar una construcción. arg1 = su clave. */
    TOWN_EXPAND,
    /** Reclutamiento: poner un anuncio en el tablón «Buscan aldea» (gente nueva por Carins). */
    RECRUIT_AD,
    /** Aldea: comprar en el puesto de un vecino. arg1 = id del vecino, arg2 = índice de la mercancía. */
    GOODS_BUY,
    /** Aldea: vender al comprador de mercancías. arg1 = id del objeto o «*» para todo, arg2 = inventory | chest. */
    BUYER_SELL,
    /** Aldea: comprar en el mercado negro. arg1 = índice. */
    BLACK_BUY,
    /** Desafío: usar un pase para saltar la próxima noche obligatoria (Carins). */
    CHALLENGE_SKIP,
    /** CobbleCari: tirar en el panel destacado. arg1 = 1 o 10. */
    CV_BANNER_PULL,
    /** Mini Liga: retar a un entrenador de la semana. arg1 = id. */
    CV_LEAGUE_CHALLENGE,
    /** Mini Liga: cobrar los premios pendientes. */
    CV_LEAGUE_CLAIM,
    /** Caritech 4: abrir el Gigaconstructor (con una mesa de crafteo cerca). */
    GIGA_OPEN,
    /** Gadget de la mano: cambiar un ajuste. arg1 = clave (mode, range, connected, fuzzy, width, height, depth, rotation, clear), arg2 = valor. */
    GADGET_SET,
    /** Gadget: deshacer la última obra. */
    GADGET_UNDO,
    /** Club del casino: apuntar a un vecino. arg1 = id del vecino. */
    CLUB_ENROLL,
    /** Club del casino: sacar a un vecino del club. arg1 = id. */
    CLUB_LEAVE,
    /** Club del casino: recomendar un Pokémon. arg1 = id, arg2 = «hueco:especie» (especie vacía para quitarlo). */
    CLUB_RECOMMEND,
    /** Club del casino: entrenar a un vecino (Carins, una vez al día). arg1 = id. */
    CLUB_TRAIN,
    /** Club del casino: jugar un combate de la cartelera. arg1 = índice, arg2 = «home:cantidad», «away:cantidad» o vacío para verlo. */
    CLUB_PLAY,
    /** Cofre comunitario abierto: sacar una cosa. arg1 = clave, arg2 = stack, half o all. */
    COMMUNAL_TAKE,
    /** Desafío: valorar la última noche. arg1 = muy_facil, facil, normal, dificil o muy_dificil. */
    CHALLENGE_RATE,
    /** Mercader extranjero: venderle. arg1 = objeto, arg2 = número de lotes o all. */
    FOREIGN_SELL,
    /** Mercader extranjero: comprarle. arg1 = objeto, arg2 = número de lotes. */
    FOREIGN_BUY,
    /** Banco XP: guardar experiencia. arg1 = niveles (1, 10…) o all. */
    XP_DEPOSIT,
    /** Banco XP: sacar experiencia. arg1 = niveles (1, 10…), to30 o all. */
    XP_WITHDRAW,
    /** Ajustes: encender o apagar el HUD de bloques (personal). */
    TOGGLE_HUD,
    /** CobbleCentro, entrenador personal: una sesión de EV. arg1 = uuid del Pokémon, arg2 = índice de la estadística (0-5). */
    CV_TRAIN_EV,
    /** Mini Liga: combate de la zona de entrenamiento (sin clasificación). arg1 = id del entrenador. */
    CV_LEAGUE_TRAIN,
    /** App Lápidas: encender o apagar las lápidas de este jugador (personal). */
    GRAVES_TOGGLE,
    /** Ajustes: encender o apagar el relleno de la mano (personal). */
    TOGGLE_REFILL,
    /** CariCamp, GPS de biomas: buscar el más cercano. arg1 = id del bioma. */
    CAMP_GPS_FIND,
    /** CariCamp, GPS de biomas: quitar el destino. */
    CAMP_GPS_CLEAR,
    /** CariCamp, GPS de biomas: que la brújula de la mano apunte al destino. */
    CAMP_GPS_COMPASS,
    /** CobbleCentro, Vender: enseña una caja del PC. arg1 = índice de la caja, o -1 para volver al equipo. */
    CV_PC_BOX,
    /** CobbleCentro, Vender: marca o desmarca un Pokémon del equipo o del PC. arg1 = UUID del Pokémon. */
    CV_SELL_MARK,
    /** CobbleCentro, Vender: quita todas las marcas. */
    CV_SELL_CLEAR,
    /** CobbleCentro, Vender: vende todos los marcados. */
    CV_SELL_MARKED,
    /**
     * Aldea, planificador de construcciones. arg1 = start (arg2 = tipo), view (arg2 = clave de una declarada), fix, follow,
     * check, declare o stop.
     */
    TOWN_PLAN,
    /**
     * CobbleCentro, ranchos vinculados con Cobbreeding. arg1 = list, link (el rancho que se mira), unlink (arg2 = clave),
     * take o trash (arg2 = «clave#hueco»). Responde con un {@code RanchEggsPayload}.
     */
    CV_RANCH;

    private static final PhoneAction[] VALUES = values();

    /** Devuelve la acción o {@code null} si el índice no es válido. */
    public static PhoneAction byIndex(int index) {
        return index >= 0 && index < VALUES.length ? VALUES[index] : null;
    }
}
