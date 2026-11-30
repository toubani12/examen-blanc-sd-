package ma.enset.sdia.common.order;

import java.util.Map;
import java.util.Set;

/** Cycle de vie d'une commande : Creee, Activee, Abandonnee, En preparation, Expediee, Livree. */
public enum OrderStatus {
    CREEE, ACTIVEE, ABANDONNEE, EN_PREPARATION, EXPEDIEE, LIVREE;

    private static final Map<OrderStatus, Set<OrderStatus>> TRANSITIONS = Map.of(
            CREEE, Set.of(ACTIVEE, ABANDONNEE),
            ACTIVEE, Set.of(EN_PREPARATION, ABANDONNEE),
            EN_PREPARATION, Set.of(EXPEDIEE),
            EXPEDIEE, Set.of(LIVREE),
            ABANDONNEE, Set.of(),
            LIVREE, Set.of());

    public boolean canMoveTo(OrderStatus target) {
        return TRANSITIONS.get(this).contains(target);
    }
}
