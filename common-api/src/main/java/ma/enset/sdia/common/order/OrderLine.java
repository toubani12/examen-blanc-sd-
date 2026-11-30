package ma.enset.sdia.common.order;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Ligne de commande : produit, quantite, prix unitaire et remise (en pourcentage, 0 a 100).
 */
public record OrderLine(String id, String productId, String productName, int quantity,
                        BigDecimal unitPrice, double discount) {

    public BigDecimal amount() {
        BigDecimal gross = unitPrice.multiply(BigDecimal.valueOf(quantity));
        BigDecimal rate = BigDecimal.valueOf(100 - discount).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
        return gross.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }
}
